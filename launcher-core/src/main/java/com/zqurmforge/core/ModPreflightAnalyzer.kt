package com.zqurmforge.core

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

enum class ModIssueSeverity { INFO, WARNING, ERROR }

data class ModIssue(
    val severity: ModIssueSeverity,
    val title: String,
    val detail: String,
    val fileNames: List<String> = emptyList()
)

data class ModPreflightReport(
    val scannedFiles: Int,
    val detectedModIds: Map<String, List<String>>,
    val issues: List<ModIssue>
) {
    val hasErrors: Boolean get() = issues.any { it.severity == ModIssueSeverity.ERROR }
    val isClean: Boolean get() = issues.isEmpty()
}

/**
 * Lightweight offline checks before launch. This cannot prove that mods are
 * compatible: dependencies, Minecraft versions and runtime mixins need deeper
 * loader-aware validation once the engine is connected.
 */
object ModPreflightAnalyzer {
    private data class ModFileInfo(
        val file: File,
        val ids: Set<String>,
        val loaders: Set<String>,
        val readable: Boolean
    )

    fun scan(modsDirectory: File): ModPreflightReport {
        if (!modsDirectory.exists() || !modsDirectory.isDirectory) {
            return ModPreflightReport(
                scannedFiles = 0,
                detectedModIds = emptyMap(),
                issues = listOf(
                    ModIssue(ModIssueSeverity.INFO, "No mods folder", "This profile has no mods directory yet.")
                )
            )
        }

        val jars = modsDirectory.listFiles()
            ?.filter { it.isFile && it.extension.equals("jar", ignoreCase = true) }
            .orEmpty()
            .sortedBy { it.name.lowercase(Locale.ROOT) }

        val issues = mutableListOf<ModIssue>()
        val fileInfos = jars.map { inspectJar(it, issues) }

        val idToFiles = linkedMapOf<String, MutableList<String>>()
        fileInfos.forEach { info ->
            info.ids.forEach { id ->
                idToFiles.getOrPut(id) { mutableListOf() }.add(info.file.name)
            }
        }

        idToFiles.filterValues { it.size > 1 }.forEach { (id, files) ->
            issues += ModIssue(
                ModIssueSeverity.ERROR,
                "Duplicate mod ID: $id",
                "Multiple JARs declare the same mod ID. Keep one compatible copy.",
                files
            )
        }

        fileInfos.filter { it.loaders.size > 1 }.forEach { info ->
            issues += ModIssue(
                ModIssueSeverity.WARNING,
                "Multiple loader metadata",
                "This archive declares more than one loader format. Confirm that the selected loader supports it.",
                listOf(info.file.name)
            )
        }

        val names = jars.map { it.name.lowercase(Locale.ROOT) }
        val hasSodium = names.any { it.contains("sodium") }
        val hasOptiFine = names.any { it.contains("optifine") }
        if (hasSodium && hasOptiFine) {
            issues += ModIssue(
                ModIssueSeverity.ERROR,
                "Sodium / OptiFine conflict",
                "These rendering replacements are commonly incompatible in the same profile.",
                jars.filter { it.name.contains("sodium", true) || it.name.contains("optifine", true) }
                    .map { it.name }
            )
        }

        val unreadable = fileInfos.filterNot { it.readable }
        if (unreadable.isNotEmpty()) {
            issues += ModIssue(
                ModIssueSeverity.ERROR,
                "Unreadable mod archives",
                "One or more JAR files are corrupt or are not valid ZIP archives.",
                unreadable.map { it.file.name }
            )
        }

        if (jars.size >= 10) {
            issues += ModIssue(
                ModIssueSeverity.INFO,
                "Large mod set",
                "${jars.size} JAR files found. There is no arbitrary 10-mod limit; launch safety depends on each mod's version, dependencies and memory use."
            )
        }

        return ModPreflightReport(
            scannedFiles = jars.size,
            detectedModIds = idToFiles.mapValues { it.value.toList() },
            issues = issues
        )
    }

    private fun inspectJar(file: File, issues: MutableList<ModIssue>): ModFileInfo {
        return try {
            ZipFile(file).use { zip ->
                val ids = linkedSetOf<String>()
                val loaders = linkedSetOf<String>()

                zip.getEntry("fabric.mod.json")?.let { entry ->
                    zip.getInputStream(entry).bufferedReader().use { reader ->
                        val metadata = JSONObject(reader.readText())
                        metadata.optString("id").takeIf { it.isNotBlank() }?.let(ids::add)
                    }
                    loaders += "fabric"
                }

                zip.getEntry("META-INF/mods.toml")?.let { entry ->
                    val text = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                    Regex("""modId\\s*=\\s*["']([^"']+)["']""")
                        .findAll(text)
                        .map { it.groupValues[1] }
                        .filter { it.isNotBlank() }
                        .forEach(ids::add)
                    loaders += "forge"
                }

                zip.getEntry("mcmod.info")?.let { entry ->
                    val text = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                    val json = text.trim()
                    val candidates = when {
                        json.startsWith("[") -> JSONArray(json)
                        json.startsWith("{") -> JSONArray().put(JSONObject(json))
                        else -> JSONArray()
                    }
                    for (index in 0 until candidates.length()) {
                        candidates.optJSONObject(index)?.optString("modid")
                            ?.takeIf { it.isNotBlank() }
                            ?.let(ids::add)
                    }
                    loaders += "forge-legacy"
                }

                if (ids.isEmpty()) {
                    issues += ModIssue(
                        ModIssueSeverity.WARNING,
                        "Unknown mod metadata",
                        "No supported mod ID was found. This may be a library JAR or a mod using another metadata format.",
                        listOf(file.name)
                    )
                }
                ModFileInfo(file, ids, loaders, readable = true)
            }
        } catch (exception: Exception) {
            ModFileInfo(file, emptySet(), emptySet(), readable = false)
        }
    }
}
