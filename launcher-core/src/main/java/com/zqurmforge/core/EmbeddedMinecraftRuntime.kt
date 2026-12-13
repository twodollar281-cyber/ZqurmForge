package com.zqurmforge.core

import java.io.File


/**
 * ZqurmForge-owned boundary for the embedded Android Java/Minecraft runtime.
 * Implementations must host the JVM and game surface inside this app. They must
 * never launch another launcher's Activity or hand off to an external package.
 */
enum class RuntimeAvailability { NOT_INSTALLED, UNSUPPORTED_ABI, MISSING_RENDERER, READY, RUNNING, FAILED }

data class RuntimeCheck(
    val availability: RuntimeAvailability,
    val javaMajorVersion: Int,
    val deviceAbi: String,
    val message: String
)

data class RuntimeLaunchResult(
    val started: Boolean,
    val exitCode: Int?,
    val crashLog: File?,
    val message: String
)

interface EmbeddedMinecraftRuntime {
    fun check(javaMajorVersion: Int): RuntimeCheck
    suspend fun launch(plan: MinecraftLaunchPlan, profile: LocalLaunchProfile): RuntimeLaunchResult
}

/** Safe default until the Android JVM + native graphics/input stack is integrated. */
class RuntimeNotIntegrated : EmbeddedMinecraftRuntime {
    override fun check(javaMajorVersion: Int) = RuntimeCheck(
        availability = RuntimeAvailability.MISSING_RENDERER,
        javaMajorVersion = javaMajorVersion,
        deviceAbi = android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
        message = "The in-app JLI bridge is implemented, but the Android LWJGL/GLFW renderer, ABI-correct native libraries, game surface, input/audio integration and end-to-end launch lifecycle are not integrated yet."
    )

    override suspend fun launch(plan: MinecraftLaunchPlan, profile: LocalLaunchProfile) =
        RuntimeLaunchResult(
            started = false,
            exitCode = null,
            crashLog = null,
            message = check(plan.javaMajorVersion).message
        )
}
