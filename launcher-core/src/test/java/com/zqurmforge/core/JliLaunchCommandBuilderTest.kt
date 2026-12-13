package com.zqurmforge.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class JliLaunchCommandBuilderTest {
    @Test
    fun buildsShellFreeJvmArgumentVectorAndPreservesPathsWithSpaces() {
        val root = createTempDir(prefix = "zqurm jli ")
        try {
            val javaHome = File(root, "runtime with spaces")
            val java = File(javaHome, "bin/java")
            java.parentFile.mkdirs()
            java.writeBytes(byteArrayOf(1))
            val client = File(root, "client.jar").apply { writeBytes(byteArrayOf(1)) }
            val library = File(root, "libraries/example.jar").apply {
                parentFile.mkdirs()
                writeBytes(byteArrayOf(1))
            }
            val nativeDir = File(root, "natives")
            val plan = MinecraftLaunchPlan(
                versionId = "test",
                gameDirectory = root,
                clientJar = client,
                mainClass = "net.minecraft.client.main.Main",
                javaMajorVersion = 17,
                classPath = listOf(library, client),
                gameArguments = listOf("--username", "Player One"),
                jvmArguments = listOf("-Xmx2G"),
                assetIndexId = "test",
                nativeLibraries = emptyList(),
                missingLibraries = emptyList(),
                unresolvedPlaceholders = emptySet()
            )
            val runtime = InstalledJavaRuntime(17, "arm64", javaHome, java)
            val args = JliLaunchCommandBuilder.build(plan, runtime, nativeDir)

            assertEquals("-Xmx2G", args[0])
            assertTrue(args.contains("-Djava.home=${javaHome.absolutePath}"))
            assertTrue(args.contains("-Djava.library.path=${nativeDir.absolutePath}"))
            val classpathIndex = args.indexOf("-cp")
            assertEquals(listOf(library.absolutePath, client.absolutePath).joinToString(File.pathSeparator), args[classpathIndex + 1])
            assertEquals("net.minecraft.client.main.Main", args[classpathIndex + 2])
            assertEquals(listOf("--username", "Player One"), args.takeLast(2))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnresolvedMojangPlaceholders() {
        val root = createTempDir(prefix = "zqurm-jli-invalid-")
        val java = File(root, "bin/java")
        java.parentFile.mkdirs()
        java.writeBytes(byteArrayOf(1))
        val plan = MinecraftLaunchPlan(
            "test", root, java, "example.Main", 17, listOf(java),
            listOf("${'$'}{unresolved}"), emptyList(), null,
            emptyList(), emptyList(), setOf("unresolved")
        )
        JliLaunchCommandBuilder.build(plan, InstalledJavaRuntime(17, "arm64", root, java), File(root, "natives"))
    }
}
