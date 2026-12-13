package com.zqurmforge.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MinecraftLaunchPlanBuilderTest {
    @Test
    fun prefersModernArgumentsAndSubstitutesLaunchValues() {
        val root = createTempDir(prefix = "zqurm-plan-")
        try {
            val version = File(root, "versions/test")
            version.mkdirs()
            File(version, "test.jar").writeBytes(byteArrayOf(1, 2, 3))
            File(version, "test.json").writeText(
                """
                {
                  "id":"test",
                  "mainClass":"net.minecraft.client.main.Main",
                  "javaVersion":{"majorVersion":17},
                  "minecraftArguments":"--legacy ${'$'}{auth_player_name}",
                  "arguments":{
                    "game":[
                      "--username","${'$'}{auth_player_name}",
                      {"rules":[{"action":"allow","features":{"has_custom_resolution":true}}],"value":["--width","${'$'}{resolution_width}"]},
                      {"rules":[{"action":"allow","features":{"is_demo_user":true}}],"value":"--demo-only"}
                    ],
                    "jvm":["-Duser.home=${'$'}{game_directory}","-cp","${'$'}{classpath}"]
                  }
                }
                """.trimIndent()
            )

            val plan = MinecraftLaunchPlanBuilder.build(root, "test", LocalLaunchProfile("Player_1"), 1920, 1080)

            assertEquals(17, plan.javaMajorVersion)
            assertEquals(listOf("--username", "Player_1", "--width", "1920"), plan.gameArguments)
            assertFalse(plan.gameArguments.contains("--legacy"))
            assertTrue(plan.jvmArguments.contains("-Duser.home=${root.absolutePath}"))
            assertTrue(plan.jvmArguments.last().contains("test.jar"))
            assertTrue(plan.unresolvedPlaceholders.isEmpty())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun legacyArgumentsAreUsedWhenModernArgumentsAreAbsent() {
        val root = createTempDir(prefix = "zqurm-legacy-")
        try {
            val version = File(root, "versions/old")
            version.mkdirs()
            File(version, "old.jar").writeBytes(byteArrayOf(1))
            File(version, "old.json").writeText(
                JSONObject()
                    .put("id", "old")
                    .put("mainClass", "net.minecraft.client.main.Main")
                    .put("minecraftArguments", "--username ${'$'}{auth_player_name} --gameDir ${'$'}{game_directory}")
                    .toString()
            )

            val plan = MinecraftLaunchPlanBuilder.build(root, "old", LocalLaunchProfile("LegacyUser"))

            assertEquals(listOf("--username", "LegacyUser", "--gameDir", root.absolutePath), plan.gameArguments)
            assertEquals(8, plan.javaMajorVersion)
        } finally {
            root.deleteRecursively()
        }
    }
}
