package com.zqurmforge.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class JliJvmLaunchResult(
    val exitCode: Int,
    val argumentCount: Int,
    val javaHome: File,
    val nativeDirectory: File
)

/**
 * Executes a Java main class in the current ZqurmForge process through Android
 * OpenJDK JLI. Minecraft launch additionally requires Android native graphics,
 * GLFW and audio components; staging the patched Java JARs alone is insufficient.
 */
object JliJvmRunner {
    suspend fun launch(
        context: Context,
        plan: MinecraftLaunchPlan,
        patchedLwjglJars: List<File> = emptyList()
    ): JliJvmLaunchResult = withContext(Dispatchers.IO) {
        require(plan.missingLibraries.isEmpty()) {
            "Minecraft installation is incomplete: ${plan.missingLibraries.size} libraries are missing."
        }
        require(plan.unresolvedPlaceholders.isEmpty()) {
            "Minecraft launch metadata contains unresolved placeholders: ${plan.unresolvedPlaceholders.joinToString()}"
        }
        val runtime = JavaRuntimeProvisioner.findInstalled(context, plan.javaMajorVersion)
            ?: throw IllegalStateException("Java ${plan.javaMajorVersion} is not installed for this Android ABI.")
        val nativeDirectory = File(plan.gameDirectory, "natives/${plan.versionId}")
        val lwjglJars = patchedLwjglJars.ifEmpty {
            PatchedLwjglRuntimeProvisioner.install(context)
        }
        val arguments = JliLaunchCommandBuilder.build(
            plan, runtime, nativeDirectory, lwjglJars
        )
        val exitCode = NativeJvmBridge.launch(
            runtime.home.absolutePath,
            plan.gameDirectory.absolutePath,
            nativeDirectory.absolutePath,
            arguments.toTypedArray()
        )
        JliJvmLaunchResult(exitCode, arguments.size, runtime.home, nativeDirectory)
    }
}
