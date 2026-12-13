package com.zqurmforge.core

import android.content.Context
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

    fun isInstalled(context: Context, versionId: String): Boolean {
        if (versionId.isBlank()) return false
        val root = File(context.filesDir, "minecraft")
        return File(root, "versions/$versionId/$versionId.json").isFile &&
            File(root, "versions/$versionId/$versionId.jar").isFile
    }

    fun installed(context: Context): List<String> {
        val versions = File(context.filesDir, "minecraft/versions")
        return versions.listFiles()?.filter { dir ->
            dir.isDirectory && File(dir, "${'$'}{dir.name}.json").isFile &&
                File(dir, "${'$'}{dir.name}.jar").isFile
        }?.map { it.name }?.sortedDescending().orEmpty()
    }
}
