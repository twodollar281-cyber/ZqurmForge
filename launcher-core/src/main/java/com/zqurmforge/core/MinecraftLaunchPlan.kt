package com.zqurmforge.core

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * A deterministic, shell-free launch description built from Mojang version metadata.
 * This is deliberately separate from the Android runtime process: the runtime adapter
 * must supply Android-compatible natives, a JVM and a graphics/input surface.
 */
data class MinecraftLaunchPlan(
    val versionId: String,
    val gameDirectory: File,
    val clientJar: File,
    val mainClass: String,
    val javaMajorVersion: Int,
    val classPath: List<File>,
    val gameArguments: List<String>,
    val jvmArguments: List<String>,
    val assetIndexId: String?,
    val nativeLibraries: List<File>,
    val missingLibraries: List<String>,
    val unresolvedPlaceholders: Set<String>
)

data class LocalLaunchProfile(
    val playerName: String,
    val playerUuid: String = UUID.nameUUIDFromBytes(("OfflinePlayer:$playerName").toByteArray()).toString().replace("-", ""),
    val accessToken: String = "0"
)

object MinecraftLaunchPlanBuilder {
    fun build(
        gameRoot: File,
        versionId: String,
        profile: LocalLaunchProfile,
        width: Int = 1280,
        height: Int = 720
    ): MinecraftLaunchPlan {
        require(profile.playerName.matches(Regex("[A-Za-z0-9_]{1,16}"))) {
            "Local Minecraft names must be 1–16 letters, digits or underscores."
        }
        val versionDir = File(gameRoot, "versions/$versionId")
        val resolvedFile = File(versionDir, "$versionId.zqurm.json")
        val metadataFile = if (resolvedFile.isFile) resolvedFile else File(versionDir, "$versionId.json")
        require(metadataFile.isFile) { "Version $versionId is not installed." }
        val metadata = JSONObject(metadataFile.readText(Charsets.UTF_8))
        val clientJarId = metadata.optString("zqurmClientJarId", versionId)
        val clientJar = File(gameRoot, "versions/$clientJarId/$clientJarId.jar")
        require(clientJar.isFile) { "The client JAR for $clientJarId is missing." }

        val libraries = metadata.optJSONArray("libraries") ?: JSONArray()
        val classPath = mutableListOf<File>()
        val nativeLibraries = mutableListOf<File>()
        val missingLibraries = mutableListOf<String>()
        for (index in 0 until libraries.length()) {
            val library = libraries.getJSONObject(index)
            if (!MojangRules.isAllowed(library.optJSONArray("rules"), "linux", hostArch())) continue
            val downloads = library.optJSONObject("downloads") ?: continue
            val artifact = downloads.optJSONObject("artifact")
            if (artifact != null) {
                val path = safeRelativePath(artifact.optString("path"))
                if (path != null) {
                    val file = File(gameRoot, "libraries/$path")
                    if (file.isFile) classPath += file else missingLibraries += file.absolutePath
                }
            }
            val natives = library.optJSONObject("natives")
            val classifiers = downloads.optJSONObject("classifiers")
            val nativeKey = natives?.optString("linux")?.replace("${'$'}{arch}", if (hostArch().contains("64")) "64" else "32")
            if (!nativeKey.isNullOrBlank() && classifiers != null) {
                val nativeArtifact = classifiers.optJSONObject(nativeKey)
                val path = nativeArtifact?.let { safeRelativePath(it.optString("path")) }
                if (path != null) {
                    val file = File(gameRoot, "libraries/$path")
                    if (file.isFile) nativeLibraries += file else missingLibraries += file.absolutePath
                }
            }
        }
        classPath.add(clientJar)

        val javaMajor = metadata.optJSONObject("javaVersion")?.optInt("majorVersion", 8) ?: 8
        val substitutions = mapOf(
            "auth_player_name" to profile.playerName,
            "version_name" to versionId,
            "game_directory" to gameRoot.absolutePath,
            "assets_root" to File(gameRoot, "assets").absolutePath,
            "assets_index_name" to metadata.optJSONObject("assetIndex")?.optString("id").orEmpty(),
            "auth_uuid" to profile.playerUuid,
            "auth_access_token" to profile.accessToken,
            "auth_session" to profile.accessToken,
            "user_type" to "legacy",
            "version_type" to metadata.optString("type", "release"),
            "user_properties" to "{}",
            "launcher_name" to "ZqurmForge",
            "launcher_version" to "0.1.0",
            "classpath_separator" to File.pathSeparator,
            "library_directory" to File(gameRoot, "libraries").absolutePath,
            "clientid" to "",
            "auth_xuid" to "",
            "resolution_width" to width.toString(),
            "resolution_height" to height.toString()
        )
        val unresolved = linkedSetOf<String>()
        val launchFeatures = mapOf(
            "has_custom_resolution" to true,
            "is_demo_user" to false,
            "is_quick_play_singleplayer" to false,
            "is_quick_play_multiplayer" to false,
            "is_quick_play_realms" to false
        )
        val modernGameArgs = metadata.optJSONObject("arguments")?.optJSONArray("game")?.let {
            flattenArguments(it, substitutions, unresolved, launchFeatures)
        }
        val gameArgs = modernGameArgs
            ?: legacyArguments(metadata.optString("minecraftArguments"), substitutions, unresolved)
        val jvmArgs = metadata.optJSONObject("arguments")?.optJSONArray("jvm")?.let {
            flattenArguments(it, substitutions + mapOf(
                "classpath" to classPath.joinToString(File.pathSeparator) { file -> file.absolutePath },
                "natives_directory" to File(gameRoot, "natives/$versionId").absolutePath,
            "classpath_separator" to File.pathSeparator,
            "library_directory" to File(gameRoot, "libraries").absolutePath
            ), unresolved, launchFeatures)
        } ?: emptyList()

        return MinecraftLaunchPlan(
            versionId = versionId,
            gameDirectory = gameRoot,
            clientJar = clientJar,
            mainClass = metadata.optString("mainClass").also { require(it.isNotBlank()) { "Version metadata has no mainClass." } },
            javaMajorVersion = javaMajor,
            classPath = classPath.distinct(),
            gameArguments = gameArgs,
            jvmArguments = jvmArgs,
            assetIndexId = metadata.optJSONObject("assetIndex")?.optString("id"),
            nativeLibraries = nativeLibraries.distinct(),
            missingLibraries = missingLibraries.distinct(),
            unresolvedPlaceholders = unresolved
        )
    }

    private fun flattenArguments(
        source: JSONArray,
        values: Map<String, String>,
        unresolved: MutableSet<String>,
        features: Map<String, Boolean> = emptyMap()
    ): List<String> = buildList {
        for (index in 0 until source.length()) {
            when (val entry = source.get(index)) {
                is String -> add(substitute(entry, values, unresolved))
                is JSONObject -> {
                    if (MojangRules.isAllowed(entry.optJSONArray("rules"), "linux", hostArch(), features)) {
                        when (val value = entry.opt("value")) {
                            is String -> add(substitute(value, values, unresolved))
                            is JSONArray -> for (i in 0 until value.length()) {
                                val item = value.optString(i)
                                if (item.isNotBlank()) add(substitute(item, values, unresolved))
                            }
                        }
                    }
                }
            }
        }
    }

    private fun legacyArguments(raw: String, values: Map<String, String>, unresolved: MutableSet<String>): List<String> {
        if (raw.isBlank()) return emptyList()
        val tokens = Regex("""[^\"\s]+|"(?:\\.|[^"])*"|'(?:\\.|[^'])*'""")
            .findAll(raw).map { it.value.trim('"', '\'') }
        return tokens.map { substitute(it, values, unresolved) }.toList()
    }

    private fun substitute(value: String, values: Map<String, String>, unresolved: MutableSet<String>): String {
        val pattern = Regex("""\$\{([^}]+)}""")
        return pattern.replace(value) { match ->
            values[match.groupValues[1]] ?: run {
                unresolved += match.groupValues[1]
                match.value
            }
        }
    }

    private fun safeRelativePath(path: String): String? {
        if (path.isBlank() || path.startsWith("/") || path.split('/').any { it == ".." }) return null
        return path
    }

    private fun hostArch(): String = System.getProperty("os.arch").orEmpty().lowercase()
}

object MojangRules {
    fun isAllowed(rules: JSONArray?, osName: String, architecture: String, features: Map<String, Boolean> = emptyMap()): Boolean {
        if (rules == null || rules.length() == 0) return true
        var allowed = false
        for (index in 0 until rules.length()) {
            val rule = rules.optJSONObject(index) ?: continue
            val os = rule.optJSONObject("os")
            val osMatches = os == null ||
                (os.optString("name").let { it.isBlank() || it == osName }) &&
                (os.optString("arch").let { it.isBlank() || runCatching { Regex(it).containsMatchIn(architecture) }.getOrDefault(false) }) &&
                (os.optString("version").let { it.isBlank() || runCatching { Regex(it).containsMatchIn(System.getProperty("os.version").orEmpty()) }.getOrDefault(false) })
            val requiredFeatures = rule.optJSONObject("features")
            val featuresMatch = requiredFeatures == null || requiredFeatures.keys().asSequence().all { key ->
                (features[key] ?: false) == requiredFeatures.optBoolean(key)
            }
            if (osMatches && featuresMatch) allowed = rule.optString("action") == "allow"
        }
        return allowed
    }
}
