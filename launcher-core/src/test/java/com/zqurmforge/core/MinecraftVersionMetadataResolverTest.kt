package com.zqurmforge.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MinecraftVersionMetadataResolverTest {
    @Test
    fun derivedVersionInheritsBaseClientAndMergesLibrariesAndArguments() {
        val base = JSONObject(
            """
            {
              "id":"1.20.1",
              "mainClass":"net.minecraft.client.main.Main",
              "downloads":{"client":{"url":"https://example.invalid/base.jar"}},
              "libraries":[{"name":"org.example:base:1.0"}],
              "arguments":{"game":["--demo"],"jvm":["-Xmx2G"]},
              "assetIndex":{"id":"1.20"}
            }
            """.trimIndent()
        )
        val derived = JSONObject(
            """
            {
              "id":"1.20.1-forge",
              "inheritsFrom":"1.20.1",
              "mainClass":"cpw.mods.bootstraplauncher.BootstrapLauncher",
              "libraries":[{"name":"org.example:forge:1.0"}],
              "arguments":{"game":["--forge"],"jvm":["-Dforge=true"]}
            }
            """.trimIndent()
        )

        val result = MinecraftVersionMetadataResolver.merge(
            listOf("1.20.1-forge" to derived, "1.20.1" to base)
        )

        assertEquals("1.20.1-forge", result.getString("id"))
        assertEquals("1.20.1", result.getString("zqurmClientJarId"))
        assertEquals("cpw.mods.bootstraplauncher.BootstrapLauncher", result.getString("mainClass"))
        assertEquals("1.20", result.getJSONObject("assetIndex").getString("id"))
        assertEquals(2, result.getJSONArray("libraries").length())
        assertEquals(2, result.getJSONObject("arguments").getJSONArray("game").length())
        assertEquals(2, result.getJSONObject("arguments").getJSONArray("jvm").length())
        assertTrue(result.getBoolean("zqurmResolved"))
    }

    @Test
    fun childClientJarOverridesInheritedBaseJar() {
        val base = JSONObject("""{"id":"base","downloads":{"client":{"url":"base.jar"}}}""")
        val child = JSONObject("""{"id":"child","downloads":{"client":{"url":"child.jar"}}}""")

        val result = MinecraftVersionMetadataResolver.merge(
            listOf("child" to child, "base" to base)
        )

        assertEquals("child", result.getString("zqurmClientJarId"))
        assertEquals("child.jar", result.getJSONObject("downloads").getJSONObject("client").getString("url"))
    }
}
