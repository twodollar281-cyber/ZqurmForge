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
import java.security.MessageDigest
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
    private val archiveSha256 = mapOf(
        "jre8-android-arm.tar.xz" to "9dbee3b09af5f170e2ed9dd596bc81d0e573c88f8bf760c59c8fadbb9073d1e7",
        "jre8-android-arm64.tar.xz" to "9a59124d9791957d55c68be664ab76831f336cf2e1e1cd4414220c6fdbf0e06d",
        "jre8-android-x86.tar.xz" to "b96ce49fab52b28688dccc1a7d85dfc6d0f4048636aac826e1967524b28f75af",
        "jre8-android-x86_64.tar.xz" to "b1fbcef4965c17925894febe8216d089c6dd47b37950b5f945a89616443c1d0e",
        "jre17-android-arm.tar.xz" to "4a9134f1ebf6340dd855805d351712462cddab6f3c2684da7e7da10ccf06648d",
        "jre17-android-arm64.tar.xz" to "e162c860fe05ee4a4e4af7606437419879f6c748386a7b09fa77d10db6a64091",
        "jre17-android-x86.tar.xz" to "223a2d54606a9eb853c8451cf1d6bda1a8f09cb357f40b790140e57d45731ed7",
        "jre17-android-x86_64.tar.xz" to "893e27d2aed8b40407f29fe939e2a0f193e5d55f72892a303db634b0808a2b61",
        "jre21-android-arm.tar.xz" to "96c297487def64666e379a9a363d9955c05b1a0b091b0cf24af88359a66f394a",
        "jre21-android-arm64.tar.xz" to "8d41ec401ee59f7722df60ed991f81ad146e130452804bfdd8a05d3436f7bbfe",
        "jre21-android-x86.tar.xz" to "9b8c7d10c5f751acb3b33506593da44ece52a0fd03e0b3c283ba08a7f285a40f",
        "jre21-android-x86_64.tar.xz" to "cb88723961f5f9ad63afa1f212eb199816c27cabfd7dc66567bde1d8fb69713b",
        "jre25-android-arm.tar.xz" to "9ae13aee9cba7b2d2d8f40965061667e876d7380d866f37a992db3eff296ffb5",
        "jre25-android-arm64.tar.xz" to "d3eb7afe2240c26728a1bb440502c5f18ac3883e932d202dd7f0c9bcbbce4c37",
        "jre25-android-x86_64.tar.xz" to "7fca862ee1b2d5fe23cd9c9c3d9b7ad3c241947ad1a6cc9464ef2e674867105d"
    )

    fun findInstalled(context: Context, majorVersion: Int): InstalledJavaRuntime? {
        if (majorVersion !in supportedMajors) return null
        val arch = androidRuntimeArch() ?: return null
        if (archiveSha256["jre$majorVersion-android-$arch.tar.xz"] == null) return null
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
        val expectedSha256 = archiveSha256[archiveName]
            ?: throw IllegalStateException("Java $majorVersion is not published for the $arch ABI.")
        val downloadUrl = "https://github.com/AngelAuraMC/angelauramc-openjdk-build/releases/download/$releaseTag/$archiveName"
        val archive = File(context.cacheDir, archiveName)
        val extraction = File(context.filesDir, "runtimes/.extract-java-$majorVersion-$arch")
        val destination = File(context.filesDir, "runtimes/java-$majorVersion-$arch")
        extraction.deleteRecursively()
        extraction.mkdirs()
        try {
            download(downloadUrl, archive, expectedSha256, onProgress)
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
            destination.deleteRecursively()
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
        expectedSha256: String,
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
            val actualSha256 = sha256(temp)
            check(actualSha256.equals(expectedSha256, ignoreCase = true)) {
                "Java runtime SHA-256 verification failed. The archive was not installed."
            }
            if (destination.exists()) destination.delete()
            check(temp.renameTo(destination)) { "Could not save Java runtime archive." }
        } finally {
            temp.delete()
            connection.disconnect()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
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
