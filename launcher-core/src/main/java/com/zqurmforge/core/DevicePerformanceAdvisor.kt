package com.zqurmforge.core

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import kotlin.math.roundToInt

/**
 * Collects device facts and produces conservative starting recommendations.
 *
 * These are launch-profile defaults, not FPS promises. The selected renderer and
 * final heap size must be validated by the integrated Amethyst runtime on-device.
 */
enum class PerformanceTier {
    CONSERVATIVE,
    BALANCED,
    HIGH_CAPABILITY
}

data class DevicePerformanceProfile(
    val primaryAbi: String,
    val is64Bit: Boolean,
    val processorCores: Int,
    val totalRamMb: Int,
    val availableRamMb: Int,
    val androidMemoryClassMb: Int,
    val tier: PerformanceTier,
    val suggestedJavaHeapMb: Int,
    val suggestedRenderDistance: Int,
    val suggestedSimulationDistance: Int,
    val suggestedResolutionScale: Float
)

object DevicePerformanceAdvisor {
    fun inspect(context: Context): DevicePerformanceProfile {
        val activityManager =
            context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
        val mib = 1024L * 1024L
        val totalRamMb = (memoryInfo.totalMem / mib).toInt().coerceAtLeast(512)
        val availableRamMb = (memoryInfo.availMem / mib).toInt().coerceAtLeast(256)
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        val is64Bit = abi.contains("64") || Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()
        val memoryClassMb = activityManager.memoryClass.coerceAtLeast(128)

        val tier = when {
            !is64Bit || totalRamMb < 4_096 || cores < 6 -> PerformanceTier.CONSERVATIVE
            totalRamMb >= 8_192 && cores >= 8 -> PerformanceTier.HIGH_CAPABILITY
            else -> PerformanceTier.BALANCED
        }

        // Leave headroom for Android, native renderer allocations, textures and audio.
        // The runtime adapter must apply its own measured cap; this is not a JVM -Xmx yet.
        val heapEstimate = minOf(
            (memoryClassMb * 0.60f).roundToInt(),
            (availableRamMb * 0.25f).roundToInt(),
            3_072
        ).coerceAtLeast(256)

        val (renderDistance, simulationDistance, resolutionScale) = when (tier) {
            PerformanceTier.CONSERVATIVE -> Triple(6, 4, 0.75f)
            PerformanceTier.BALANCED -> Triple(8, 6, 0.85f)
            PerformanceTier.HIGH_CAPABILITY -> Triple(12, 8, 1.0f)
        }

        return DevicePerformanceProfile(
            primaryAbi = abi,
            is64Bit = is64Bit,
            processorCores = cores,
            totalRamMb = totalRamMb,
            availableRamMb = availableRamMb,
            androidMemoryClassMb = memoryClassMb,
            tier = tier,
            suggestedJavaHeapMb = heapEstimate,
            suggestedRenderDistance = renderDistance,
            suggestedSimulationDistance = simulationDistance,
            suggestedResolutionScale = resolutionScale
        )
    }
}
