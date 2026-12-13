package com.zqurmforge.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Resolves Mojang's inheritsFrom chain into one deterministic metadata document.
 * The raw metadata for every version remains in its own versions/<id> directory.
 */
object MinecraftVersionMetadataResolver {
    suspend fun resolve(gameRoot: File, requested: MinecraftVersion): JSONObject = withContext(Dispatchers.IO) {
        val manifest = MinecraftVersionRepository.fetchManifest()
        val byId = manifest.versions.associateBy { it.id }
        val chain = mutableListOf<Pair<String, JSONObject>>()
        val visited = mutableSetOf<String>()
        var currentId = requested.id
        var currentUrl: String? = requested.url

        repeat(16) {
            require(visited.add(currentId)) { "Circular Minecraft version inheritance at $currentId." }
            val file = File(gameRoot, "versions/$currentId/$currentId.json")
            val raw = if (currentId == requested.id || !file.isFile) {
                val url = currentUrl ?: byId[currentId]?.url
                    ?: throw IllegalStateException("Cannot find Mojang metadata for inherited version $currentId.")
                download(url, file)
                JSONObject(file.readText(Charsets.UTF_8))
            } else {
                JSONObject(file.readText(Charsets.UTF_8))
            }
            chain += currentId to raw
            val parentId = raw.optString("inheritsFrom").takeIf { it.isNotBlank() } ?: return@withContext merge(chain)
            currentId = parentId
            currentUrl = byId[parentId]?.url
        }
        throw IllegalStateException("Minecraft version inheritance exceeds 16 levels.")
    }

    private fun merge(chain: List<Pair<String, JSONObject>>): JSONObject {
        require(chain.isNotEmpty()) { "No Minecraft version metadata was resolved." }
        var merged = JSONObject(chain.last().second.toString())
        var clientJarId = chain.last().first
        val childFirst = chain.asReversed()
        // The chain is requested -> parent -> base. Merge from base toward requested.
        merged = JSONObject(chain.last().second.toString())
        for ((id, child) in chain.dropLast(1).asReversed()) {
            val next = JSONObject(merged.toString())
            val keys = child.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                when (key) {
                    "libraries" -> next.put(key, mergeLibraries(merged.optJSONArray(key), child.optJSONArray(key)))
                    "arguments" -> next.put(key, mergeArguments(merged.optJSONObject(key), child.optJSONObject(key)))
                    "downloads" -> {
                        val downloads = JSONObject(merged.optJSONObject(key)?.toString() ?: "{}")
                        val childDownloads = child.optJSONObject(key)
                        if (childDownloads != null) {
                            val childKeys = childDownloads.keys()
                            while (childKeys.hasNext()) {
                                val childKey = childKeys.next()
                                downloads.put(childKey, childDownloads.get(childKey))
                            }
                            if (childDownloads.has("client")) clientJarId = id
                        }
                        next.put(key, downloads)
                    }
                    else -> next.put(key, child.get(key))
                }
            }
            merged = next
        }
        merged.put("id", chain.first().first)
        if (chain.size == 1 && merged.optJSONObject("downloads")?.has("client") == true) {
            clientJarId = chain.first().first
        }
        merged.put("zqurmClientJarId", clientJarId)
        merged.put("zqurmResolved", true)
        return merged
    }

    private fun mergeLibraries(parent: JSONArray?, child: JSONArray?): JSONArray {
        val ordered = linkedMapOf<String, JSONObject>()
        fun append(source: JSONArray?) {
            if (source == null) return
            for (i in 0 until source.length()) {
                val item = source.optJSONObject(i) ?: continue
                val key = item.optString("name").ifBlank { item.toString() }
                ordered[key] = item
            }
        }
        append(parent)
        append(child)
        return JSONArray().also { result -> ordered.values.forEach(result::put) }
    }

    private fun mergeArguments(parent: JSONObject?, child: JSONObject?): JSONObject {
        if (parent == null && child == null) return JSONObject()
        val result = JSONObject(parent?.toString() ?: "{}")
        if (child == null) return result
        val keys = child.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val childValue = child.get(key)
            val parentValue = result.optJSONArray(key)
            if (childValue is JSONArray && parentValue != null) {
                val combined = JSONArray()
                for (i in 0 until parentValue.length()) combined.put(parentValue.get(i))
                for (i in 0 until childValue.length()) combined.put(childValue.get(i))
                result.put(key, combined)
            } else {
                result.put(key, childValue)
            }
        }
        return result
    }

    private fun download(url: String, destination: File) {
        destination.parentFile?.mkdirs()
        val temp = File(destination.parentFile, destination.name + ".part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("User-Agent", "ZqurmForge/0.1.0")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Metadata download failed (HTTP ${connection.responseCode}).")
            }
            connection.inputStream.use { input ->
                temp.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            if (destination.exists()) destination.delete()
            check(temp.renameTo(destination)) { "Could not save metadata for ${destination.parentFile?.name}." }
        } finally {
            connection.disconnect()
        }
    }
}
