package com.zqurmforge.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class InstallProgress(
    val stage: String,
    val completed: Int,
    val total: Int
) {
    val fraction: Float get() = if (total == 0) 0f else completed.toFloat() / total
}

data class InstalledMinecraft(
    val versionId: String,
    val directory: File,
    val clientJar: File,
    val metadataFile: File,
    val assetIndexId: String
)

object MinecraftInstaller {
    suspend fun install(
        context: Context,
        version: MinecraftVersion,
        onProgress: (InstallProgress) -> Unit = {}
    ): InstalledMinecraft = withContext(Dispatchers.IO) {
        val root = File(context.filesDir, "minecraft").apply { mkdirs() }
        val versionDir = File(root, "versions/${version.id}").apply { mkdirs() }
        val metadata = MinecraftVersionMetadataResolver.resolve(root, version)
        val metadataFile = File(versionDir, "${version.id}.zqurm.json")
        metadataFile.writeText(metadata.toString(2), Charsets.UTF_8)

        val downloads = metadata.getJSONObject("downloads")
        val client = downloads.getJSONObject("client")
        val clientJarId = metadata.optString("zqurmClientJarId", version.id)
        val clientJar = File(root, "versions/$clientJarId/$clientJarId.jar")

        val libraries = metadata.optJSONArray("libraries")
        val assetIndex = metadata.optJSONObject("assetIndex")
        val assetObjects = if (assetIndex != null) {
            val indexId = assetIndex.optString("id", version.id)
            val indexFile = File(root, "assets/indexes/$indexId.json")
            download(assetIndex.getString("url"), indexFile, assetIndex.optString("sha1").ifBlank { null })
            val objects = JSONObject(indexFile.readText(Charsets.UTF_8)).optJSONObject("objects")
            objects ?: JSONObject()
        } else JSONObject()

        val tasks = mutableListOf<Triple<String, File, String?>>()
        tasks += Triple(client.getString("url"), clientJar, client.optString("sha1").ifBlank { null })

        if (libraries != null) {
            for (i in 0 until libraries.length()) {
                val library = libraries.getJSONObject(i)
                if (!isAllowed(library.optJSONArray("rules"))) continue
                val downloads = library.optJSONObject("downloads") ?: continue
                downloads.optJSONObject("artifact")?.let { artifact ->
                    val relativePath = artifact.optString("path")
                    if (relativePath.isNotBlank() && relativePath.split('/').none { it == ".." }) {
                        val destination = File(root, "libraries/$relativePath")
                        tasks += Triple(artifact.getString("url"), destination, artifact.optString("sha1").ifBlank { null })
                    }
                }
                // Native classifier archives are downloaded separately from the Java classpath.
                // Android ARM devices still need ABI-specific patching before these can be loaded.
                val nativeKey = library.optJSONObject("natives")?.optString("linux")
                    ?.replace("\${arch}", if (System.getProperty("os.arch").orEmpty().contains("64")) "64" else "32")
                if (!nativeKey.isNullOrBlank()) {
                    downloads.optJSONObject("classifiers")?.optJSONObject(nativeKey)?.let { native ->
                        val relativePath = native.optString("path")
                        if (relativePath.isNotBlank() && relativePath.split('/').none { it == ".." }) {
                            val destination = File(root, "libraries/$relativePath")
                            tasks += Triple(native.getString("url"), destination, native.optString("sha1").ifBlank { null })
                        }
                    }
                }
            }
        }

        metadata.optJSONObject("logging")?.optJSONObject("client")?.let { logging ->
            val logFile = logging.getJSONObject("file")
            tasks += Triple(logFile.getString("url"), File(root, "assets/log_configs/${logFile.getString("id")}"), logFile.optString("sha1").ifBlank { null })
        }

        val assetBase = "https://resources.download.minecraft.net"
        val assetIterator = assetObjects.keys()
        while (assetIterator.hasNext()) {
            val asset = assetObjects.getJSONObject(assetIterator.next())
            val hash = asset.getString("hash")
            if (hash.length < 2) continue
            tasks += Triple("$assetBase/${hash.substring(0, 2)}/$hash", File(root, "assets/objects/${hash.substring(0, 2)}/$hash"), hash)
        }

        val total = tasks.size
        val completed = java.util.concurrent.atomic.AtomicInteger(0)
        withContext(Dispatchers.Main) {
            onProgress(InstallProgress("Downloading Minecraft files", 0, total))
        }
        for (batch in tasks.chunked(8)) {
            coroutineScope {
                batch.map { (url, destination, sha1) ->
                    async(Dispatchers.IO) {
                        download(url, destination, sha1)
                        val done = completed.incrementAndGet()
                        withContext(Dispatchers.Main) {
                            onProgress(InstallProgress("Downloading Minecraft files", done, total))
                        }
                    }
                }.awaitAll()
            }
        }

        val indexId = assetIndex?.optString("id")?.takeIf { it.isNotBlank() } ?: ""
        InstalledMinecraft(version.id, root, clientJar, metadataFile, indexId)
    }

    private fun isAllowed(rules: org.json.JSONArray?): Boolean =
        MojangRules.isAllowed(rules, "linux", System.getProperty("os.arch").orEmpty().lowercase())

    private fun download(url: String, destination: File, expectedSha1: String? = null) {
        destination.parentFile?.mkdirs()
        if (destination.isFile && (expectedSha1 == null || sha1(destination) == expectedSha1)) return
        val temporary = File(destination.parentFile, destination.name + ".part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "ZqurmForge/0.1.0")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Download failed (HTTP ${connection.responseCode}): $url")
            }
            connection.inputStream.use { input ->
                temporary.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            if (expectedSha1 != null && sha1(temporary) != expectedSha1) {
                temporary.delete()
                throw IllegalStateException("SHA-1 verification failed: ${destination.name}")
            }
            if (destination.exists()) destination.delete()
            if (!temporary.renameTo(destination)) {
                temporary.copyTo(destination, overwrite = true)
                temporary.delete()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun sha1(file: File): String {
        val digest = MessageDigest.getInstance("SHA-1")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
