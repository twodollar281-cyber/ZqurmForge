package com.zqurmforge.core

import android.content.Context
import java.io.File

/**
 * Stages the pinned, patched LWJGL Java modules built by scripts/build-patched-lwjgl.sh.
 *
 * These JARs provide the patched Java API classes only. The caller must still
 * supply the matching Android native libraries, OpenGL translation layer and
 * a live game surface; this class deliberately does not claim those exist.
 */
object PatchedLwjglRuntimeProvisioner {
    private const val ASSET_DIRECTORY = "runtime/lwjgl3/3.3.3"

    fun install(context: Context): List<File> {
        val assetNames = context.assets.list(ASSET_DIRECTORY)
            ?.filter { it.endsWith(".jar") }
            ?.sorted()
            .orEmpty()
        require(assetNames.isNotEmpty()) {
            "Patched LWJGL assets are missing. Build them with scripts/build-patched-lwjgl.sh."
        }
        require(assetNames.any { it == "lwjgl-3.3.3-merged-modules.jar" }) {
            "Patched LWJGL merged module JAR is missing."
        }

        val destination = File(context.filesDir, "runtime/lwjgl3/3.3.3")
        val marker = File(destination, ".zqurmforge-ready")
        val assetVersion = runCatching {
            context.assets.open("$ASSET_DIRECTORY/version").bufferedReader().use { it.readText().trim() }
        }.getOrDefault("unversioned")
        if (marker.isFile && marker.readText() == assetVersion &&
            assetNames.all { File(destination, it).isFile && File(destination, it).length() > 0L }) {
            return assetNames.map { File(destination, it) }
        }

        val staging = File(destination.parentFile, "3.3.3-staging")
        staging.deleteRecursively()
        check(staging.mkdirs() || staging.isDirectory) { "Cannot create patched LWJGL staging directory." }
        try {
            assetNames.forEach { name ->
                context.assets.open("$ASSET_DIRECTORY/$name").use { input ->
                    File(staging, name).outputStream().use(input::copyTo)
                }
            }
            File(staging, ".zqurmforge-ready").writeText(assetVersion)
            destination.deleteRecursively()
            check(staging.renameTo(destination)) { "Cannot activate patched LWJGL runtime." }
        } catch (failure: Throwable) {
            staging.deleteRecursively()
            throw failure
        }
        return assetNames.map { File(destination, it) }
    }
}
