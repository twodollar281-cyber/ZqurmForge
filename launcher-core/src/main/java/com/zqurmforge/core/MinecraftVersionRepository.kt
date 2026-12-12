package com.zqurmforge.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class MinecraftVersion(
    val id: String,
    val type: String,
    val url: String,
    val releaseTime: String
)

data class VersionManifest(
    val latestRelease: String,
    val latestSnapshot: String,
    val versions: List<MinecraftVersion>
)

object MinecraftVersionRepository {
    private const val MANIFEST_URL =
        "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"

    suspend fun fetchManifest(): VersionManifest = withContext(Dispatchers.IO) {
        val connection = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ZqurmForge/0.1.0")
        }

        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Mojang server returned HTTP ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(body)
            val latest = root.getJSONObject("latest")
            val items = root.getJSONArray("versions")
            val versions = buildList {
                for (index in 0 until items.length()) {
                    val item = items.getJSONObject(index)
                    add(
                        MinecraftVersion(
                            id = item.getString("id"),
                            type = item.getString("type"),
                            url = item.getString("url"),
                            releaseTime = item.optString("releaseTime")
                        )
                    )
                }
            }
            VersionManifest(
                latestRelease = latest.getString("release"),
                latestSnapshot = latest.getString("snapshot"),
                versions = versions
            )
        } finally {
            connection.disconnect()
        }
    }
}
