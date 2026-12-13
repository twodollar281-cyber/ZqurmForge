package com.zqurmforge.core

import android.content.Context
import android.os.Build
import android.system.Os
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files

data class JavaRuntimeInstallProgress(
    val stage: String,
    val downloadedBytes: Long = 0,
    val totalBytes: Long = -1
)

data class InstalledJavaRuntime(
    val majorVersion: Int,
    val architecture: String,
    val home: File,
    val javaExecutable: File
)

/**
 * Downloads and provisions an Android-compiled OpenJDK runtime into ZqurmForge's
 * private files directory. This does not by itself provide the Minecraft renderer
 * or native GLFW bridge; those are separate runtime components.
 */
object JavaRuntimeProvisioner {
    private val supportedMajors = setOf(8, 17, 21, 25)

    fun findInstalled(context: Context, majorVersion: Int): InstalledJavaRuntime? {
        if (majorVersion !in supportedMajors) return null
        val arch = androidRuntimeArch() ?: return null
        val home = File(context.filesDir, "runtimes/java-$majorVersion-$arch")
        val release = File(home, "release")
        val java = File(home, "bin/java")
        if (!release.isFile || !java.isFile) return null
        val releaseText = runCatching { release.readText() }.getOrNull() ?: return null
        val version = Regex("""JAVA_VERSION="([^"]+)""").find(releaseText)?.groupValues?.get(1) ?: return null
        val detectedMajor = if (version.startsWith("1.8")) 8 else version.substringBefore('.').toIntOrNull()
        if (detectedMajor != majorVersion) return null
        val osArch = Regex("""OS_ARCH="([^"]+)""").find(releaseText)?.groupValues?.get(1).orEmpty()
        val expectedArch = if (arch == "arm64") "aarch64" else arch
        if (!osArch.equals(expectedArch, ignoreCase = true)) return null
        return InstalledJavaRuntime(majorVersion, arch, home, java)
    }

    suspend fun install(
        context: Context,
        majorVersion: Int,
        onProgress: (JavaRuntimeInstallProgress) -> Unit = {}
    ): InstalledJavaRuntime = withContext(Dispatchers.IO) {
        require(majorVersion in supportedMajors) { "Java $majorVersion runtime is not supported by ZqurmForge." }
        val arch = androidRuntimeArch()
            ?: throw IllegalStateException("This device ABI is not supported by the Java runtime packages.")
        findInstalled(context, majorVersion)?.let { return@withContext it }

        val releaseTag = "download_jre$majorVersion"
        val archiveName = "jre$majorVersion-android-$arch.tar.xz"
        val downloadUrl = "https://github.com/AngelAuraMC/angelauramc-openjdk-build/releases/download/$releaseTag/$archiveName"
        val archive = File(context.cacheDir, archiveName)
        val extraction = File(context.filesDir, "runtimes/.extract-java-$majorVersion-$arch")
        val destination = File(context.filesDir, "runtimes/java-$majorVersion-$arch")
        extraction.deleteRecursively()
        extraction.mkdirs()
        try {
            download(downloadUrl, archive, onProgress)
            onProgress(JavaRuntimeInstallProgress("Extracting Java $majorVersion"))
            extractTarXz(archive, extraction)
            val home = extraction.walkTopDown().firstOrNull { candidate ->
                candidate.isDirectory &&
                    File(candidate, "release").isFile &&
                    File(candidate, "bin/java").isFile
            } ?: throw IllegalStateException("The downloaded Java archive has no usable runtime home.")

            val releaseText = File(home, "release").readText()
            val version = Regex("""JAVA_VERSION="([^"]+)""").find(releaseText)?.groupValues?.get(1)
                ?: throw IllegalStateException("Java runtime release metadata is invalid.")
            val osArch = Regex("""OS_ARCH="([^"]+)""").find(releaseText)?.groupValues?.get(1).orEmpty()
            val expectedArch = if (arch == "arm64") "aarch64" else arch
            require(osArch.equals(expectedArch, ignoreCase = true)) {
                "Downloaded Java runtime architecture mismatch: expected $expectedArch, received $osArch."
            }
            require(version.substringBefore('.').toIntOrNull() == majorVersion ||
                (majorVersion == 8 && version.startsWith("1.8"))) {
                "Downloaded Java runtime version mismatch: expected Java $majorVersion, received $version."
            }

            destination.deleteRecursively()
            destination.parentFile?.mkdirs()
            check(home.renameTo(destination)) { "Could not move Java runtime into ZqurmForge storage." }
            extraction.deleteRecursively()
            val java = File(destination, "bin/java")
            runCatching { Os.chmod(java.absolutePath, 493) }
            check(java.isFile) { "Java runtime executable is missing after installation." }
            onProgress(JavaRuntimeInstallProgress("Java $majorVersion installed"))
            InstalledJavaRuntime(majorVersion, arch, destination, java)
        } catch (error: Throwable) {
            extraction.deleteRecursively()
            throw error
        } finally {
            archive.delete()
        }
    }

    private fun androidRuntimeArch(): String? = Build.SUPPORTED_ABIS.firstNotNullOfOrNull { abi ->
        when (abi) {
            "arm64-v8a" -> "arm64"
            "armeabi-v7a" -> "arm"
            "x86" -> "x86"
            "x86_64" -> "x86_64"
            else -> null
        }
    }

    private fun download(
        url: String,
        destination: File,
        onProgress: (JavaRuntimeInstallProgress) -> Unit
    ) {
        destination.parentFile?.mkdirs()
        val temp = File(destination.parentFile, destination.name + ".part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "ZqurmForge/0.1.0")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Java runtime download failed (HTTP ${connection.responseCode}).")
            }
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                FileOutputStream(temp).buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        downloaded += count
                        require(downloaded <= 128L * 1024L * 1024L) { "Java runtime archive exceeds the safety limit." }
                        output.write(buffer, 0, count)
                        if (downloaded == total || downloaded % (1024L * 1024L) < buffer.size) {
                            onProgress(JavaRuntimeInstallProgress("Downloading Java runtime", downloaded, total))
                        }
                    }
                }
            }
            if (destination.exists()) destination.delete()
            check(temp.renameTo(destination)) { "Could not save Java runtime archive." }
        } finally {
            temp.delete()
            connection.disconnect()
        }
    }

    private fun extractTarXz(archive: File, destination: File) {
        val rootPath = destination.canonicalFile.path
        var extractedBytes = 0L
        BufferedInputStream(FileInputStream(archive)).use { fileInput ->
            XZCompressorInputStream(fileInput).use { xz ->
                TarArchiveInputStream(xz).use { tar ->
                    while (true) {
                        val entry: TarArchiveEntry = tar.nextTarEntry ?: break
                        val relative = safeEntryName(entry.name)
                        if (relative.isEmpty()) continue
                        val output = File(destination, relative)
                        require(output.canonicalPath == rootPath ||
                            output.canonicalPath.startsWith(rootPath + File.separator)) {
                            "Unsafe path in Java runtime archive."
                        }
                        if (entry.size > 0) {
                            extractedBytes += entry.size
                            require(extractedBytes <= 512L * 1024L * 1024L) {
                                "Extracted Java runtime exceeds the safety limit."
                            }
                        }
                        output.parentFile?.mkdirs()
                        when {
                            entry.isSymbolicLink -> {
                                val target = File(output.parentFile, entry.linkName)
                                require(target.canonicalPath == rootPath ||
                                    target.canonicalPath.startsWith(rootPath + File.separator)) {
                                    "Unsafe symbolic link in Java runtime archive."
                                }
                                if (output.exists() || Files.isSymbolicLink(output.toPath())) output.delete()
                                Os.symlink(entry.linkName, output.absolutePath)
                            }
                            entry.isLink -> {
                                val targetName = safeEntryName(entry.linkName)
                                val target = File(destination, targetName)
                                require(target.isFile) { "Java runtime archive contains an invalid hard link." }
                                if (output.exists()) output.delete()
                                Files.createLink(output.toPath(), target.toPath())
                            }
                            entry.isDirectory -> output.mkdirs()
                            entry.isFile -> {
                                FileOutputStream(output).buffered().use { stream -> tar.copyTo(stream) }
                                val mode = entry.mode and 0x1FF
                                if (mode != 0) runCatching { Os.chmod(output.absolutePath, mode) }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun safeEntryName(raw: String): String {
        val normalized = raw.replace('\\', '/')
        require(!normalized.startsWith("/")) { "Absolute path in Java runtime archive." }
        val parts = normalized.split('/').filter { it.isNotEmpty() && it != "." }
        require(parts.none { it == ".." }) { "Path traversal in Java runtime archive." }
        return parts.joinToString("/")
    }
}
