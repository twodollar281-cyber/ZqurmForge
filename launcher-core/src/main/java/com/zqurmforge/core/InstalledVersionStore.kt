package com.zqurmforge.core

import android.content.Context
import org.json.JSONObject
import java.io.File

object InstalledVersionStore {
    private const val PREFS = "zqurmforge_launcher"
    private const val KEY_SELECTED_VERSION = "selected_version"

    fun selected(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SELECTED_VERSION, "").orEmpty()

    fun select(context: Context, versionId: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SELECTED_VERSION, versionId).apply()
    }

    fun clientJar(context: Context, versionId: String): File? {
        if (versionId.isBlank()) return null
        val root = File(context.filesDir, "minecraft")
        val versionDir = File(root, "versions/$versionId")
        val resolved = File(versionDir, "$versionId.zqurm.json")
        val raw = File(versionDir, "$versionId.json")
        val metadataFile = if (resolved.isFile) resolved else raw
        if (!metadataFile.isFile) return null
        val clientId = runCatching {
            JSONObject(metadataFile.readText(Charsets.UTF_8)).optString("zqurmClientJarId", versionId)
        }.getOrDefault(versionId)
        return File(root, "versions/$clientId/$clientId.jar").takeIf { it.isFile }
    }

    fun isInstalled(context: Context, versionId: String): Boolean =
        clientJar(context, versionId) != null &&
            (File(context.filesDir, "minecraft/versions/$versionId/$versionId.zqurm.json").isFile ||
             File(context.filesDir, "minecraft/versions/$versionId/$versionId.json").isFile)

    fun installed(context: Context): List<String> {
        val versions = File(context.filesDir, "minecraft/versions")
        return versions.listFiles()?.filter { dir ->
            dir.isDirectory && isInstalled(context, dir.name)
        }?.map { it.name }?.sortedDescending().orEmpty()
    }
}
