package com.zqurmforge.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class NativeLibraryExtractorTest {
    @Test
    fun extractsNativeFilesAndSkipsMetaInf() {
        val root = createTempDir(prefix = "zqurm-native-")
        try {
            val archive = File(root, "natives.jar")
            ZipOutputStream(archive.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("liblwjgl.so"))
                zip.write(byteArrayOf(1, 2, 3))
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("META-INF/MANIFEST.MF"))
                zip.write("manifest".toByteArray())
                zip.closeEntry()
            }
            val destination = File(root, "out")
            val result = NativeLibraryExtractor.extract(listOf(archive), destination)
            assertEquals(1, result.extractedFiles)
            assertEquals(3L, result.extractedBytes)
            assertTrue(File(destination, "liblwjgl.so").isFile)
            assertFalse(File(destination, "META-INF/MANIFEST.MF").exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsZipSlipEntries() {
        val root = createTempDir(prefix = "zqurm-native-slip-")
        try {
            val archive = File(root, "evil.jar")
            ZipOutputStream(archive.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("../escaped.txt"))
                zip.write("bad".toByteArray())
                zip.closeEntry()
            }
            try {
                NativeLibraryExtractor.extract(listOf(archive), File(root, "out"))
                throw AssertionError("Expected unsafe archive entry to be rejected")
            } catch (expected: IllegalArgumentException) {
                assertTrue(expected.message.orEmpty().contains("Unsafe path"))
            }
            assertFalse(File(root, "escaped.txt").exists())
        } finally {
            root.deleteRecursively()
        }
    }
}
