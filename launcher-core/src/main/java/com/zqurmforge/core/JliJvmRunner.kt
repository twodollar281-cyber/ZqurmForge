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
 * Executes a resolved Java main class in the current ZqurmForge process through
 * Android OpenJDK's JLI entrypoint. The caller must provide an Android-compatible
 * LWJGL/GLFW native stack and a live game surface before using this for Minecraft.
 */
object JliJvmRunner {
    suspend fun launch(context: Context, plan: MinecraftLaunchPlan): JliJvmLaunchResult =
        withContext(Dispatchers.IO) {
            require(plan.missingLibraries.isEmpty()) {
                "Minecraft installation is incomplete: ${plan.missingLibraries.size} libraries are missing."
            }
            require(plan.unresolvedPlaceholders.isEmpty()) {
                "Minecraft launch metadata contains unresolved placeholders: ${plan.unresolvedPlaceholders.joinToString()}"
            }
            val runtime = JavaRuntimeProvisioner.findInstalled(context, plan.javaMajorVersion)
                ?: throw IllegalStateException("Java ${plan.javaMajorVersion} is not installed for this Android ABI.")
            val nativeDirectory = File(plan.gameDirectory, "natives/${plan.versionId}")
            NativeLibraryExtractor.extract(plan.nativeLibraries, nativeDirectory)
            val arguments = JliLaunchCommandBuilder.build(plan, runtime, nativeDirectory)
            val exitCode = NativeJvmBridge.launch(
                runtime.home.absolutePath,
                plan.gameDirectory.absolutePath,
                nativeDirectory.absolutePath,
                arguments.toTypedArray()
            )
            JliJvmLaunchResult(exitCode, arguments.size, runtime.home, nativeDirectory)
        }
}
