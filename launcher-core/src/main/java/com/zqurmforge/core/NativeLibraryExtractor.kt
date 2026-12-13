package com.zqurmforge.core

import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

data class NativeExtractionResult(
    val extractedFiles: Int,
    val extractedBytes: Long,
    val destination: File
)

/**
 * Extracts Mojang native classifier archives into a version-scoped private directory.
 * ZIP entry names are normalized and constrained to the destination; META-INF is omitted.
 */
object NativeLibraryExtractor {
    private const val MAX_ARCHIVE_BYTES = 256L * 1024L * 1024L
    private const val MAX_TOTAL_EXTRACTED_BYTES = 512L * 1024L * 1024L
    private const val MAX_ENTRY_BYTES = 128L * 1024L * 1024L

    fun extract(archives: List<File>, destination: File): NativeExtractionResult {
        require(archives.all { it.isFile }) { "One or more Minecraft native archives are missing." }
        val root = destination.canonicalFile
        destination.mkdirs()
        var fileCount = 0
        var totalBytes = 0L
        val buffer = ByteArray(64 * 1024)

        for (archive in archives) {
            require(archive.length() <= MAX_ARCHIVE_BYTES) { "Native archive exceeds the 256 MiB safety limit." }
            ZipInputStream(archive.inputStream().buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val relative = safeEntry(entry.name)
                    if (relative == null) {
                        zip.closeEntry()
                        continue
                    }
                    if (relative.startsWith("META-INF/", ignoreCase = true) ||
                        relative.equals("META-INF", ignoreCase = true)) {
                        zip.closeEntry()
                        continue
                    }
                    val output = File(root, relative)
                    val canonical = output.canonicalFile
                    require(canonical.path == root.path ||
                        canonical.path.startsWith(root.path + File.separator)) {
                        "Unsafe path in Minecraft native archive."
                    }
                    if (entry.isDirectory) {
                        canonical.mkdirs()
                        zip.closeEntry()
                        continue
                    }
                    canonical.parentFile?.mkdirs()
                    val temporary = File(canonical.parentFile, canonical.name + ".zqurm-part")
                    var entryBytes = 0L
                    try {
                        FileOutputStream(temporary).buffered().use { stream ->
                            while (true) {
                                val count = zip.read(buffer)
                                if (count < 0) break
                                entryBytes += count
                                totalBytes += count
                                require(entryBytes <= MAX_ENTRY_BYTES) { "Native archive entry exceeds the safety limit." }
                                require(totalBytes <= MAX_TOTAL_EXTRACTED_BYTES) { "Extracted native libraries exceed the safety limit." }
                                stream.write(buffer, 0, count)
                            }
                        }
                        if (canonical.exists()) canonical.delete()
                        check(temporary.renameTo(canonical)) { "Could not install native library file: ${entry.name}" }
                        fileCount++
                    } finally {
                        temporary.delete()
                    }
                    zip.closeEntry()
                }
            }
        }
        return NativeExtractionResult(fileCount, totalBytes, destination)
    }

    private fun safeEntry(raw: String): String? {
        if (raw.isBlank()) return null
        require(!raw.startsWith("/") && !raw.startsWith("\\")) {
            "Unsafe path in Minecraft native archive."
        }
        require(!Regex("^[A-Za-z]:").containsMatchIn(raw)) {
            "Unsafe path in Minecraft native archive."
        }
        require(!raw.contains(92.toChar())) { "Unsafe path in Minecraft native archive." }
        val parts = raw.split('/')
        require(parts.none { it == ".." }) {
            "Unsafe path in Minecraft native archive."
        }
        val normalized = parts.filter { it.isNotBlank() && it != "." }.joinToString("/")
        return normalized.takeIf { it.isNotBlank() }
    }
}
