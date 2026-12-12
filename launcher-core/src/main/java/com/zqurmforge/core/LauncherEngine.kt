package com.zqurmforge.core

/**
 * Boundary between the ZqurmForge UI and the Pojav-derived runtime.
 * The actual upstream runtime adapter is intentionally not faked here.
 */
enum class EngineStatus { NOT_CONNECTED, READY, RUNNING, ERROR }

class LauncherEngine {
    val status: EngineStatus = EngineStatus.NOT_CONNECTED

    fun checkAvailability(): EngineStatus = status

    fun launch(profileId: String): Result<Unit> =
        Result.failure(IllegalStateException("Minecraft runtime is not integrated yet."))
}
