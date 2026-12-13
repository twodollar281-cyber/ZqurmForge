package com.zqurmforge.launcher

import android.view.Surface
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.LockSupport

/**
 * Owns the EGL context on a dedicated render thread. The frame callback is the
 * insertion point for the Android LWJGL/GLFW renderer; no EGL calls are made
 * from the Android UI thread.
 */
class EglRenderLoop(
    private val surface: Surface,
    private val onReady: (Result<String>) -> Unit = {},
    private val onFrame: (deltaNanos: Long) -> Unit = {}
) {
    private val running = AtomicBoolean(false)
    @Volatile private var renderThread: Thread? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return
        renderThread = Thread(::runLoop, "ZqurmForge-Render").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        val thread = renderThread ?: return
        if (Thread.currentThread() !== thread) {
            thread.join(STOP_TIMEOUT_MS)
        }
        renderThread = null
    }

    private fun runLoop() {
        try {
            val result = NativeEglBridge.nativeCreate(surface)
            if (result != 0) {
                onReady(Result.failure(IllegalStateException("EGL context creation failed at stage $result")))
                return
            }
            val initialCurrent = NativeEglBridge.nativeMakeCurrent()
            if (initialCurrent != 0) {
                onReady(Result.failure(IllegalStateException("EGL make-current failed: 0x${initialCurrent.toString(16)}")))
                return
            }
            val renderer = NativeEglBridge.nativeGetRendererInfo()
            onReady(Result.success(renderer))
            var previousFrame = System.nanoTime()
            while (running.get()) {
                val currentFrame = System.nanoTime()
                val delta = (currentFrame - previousFrame).coerceAtLeast(0L)
                previousFrame = currentFrame

                val currentResult = NativeEglBridge.nativeMakeCurrent()
                if (currentResult != 0) {
                    onReady(Result.failure(IllegalStateException("EGL make-current failed: 0x${currentResult.toString(16)}")))
                    break
                }
                NativeEglBridge.nativeClear(0.025f, 0.035f, 0.05f, 1.0f)
                onFrame(delta)
                val swapResult = NativeEglBridge.nativeSwapBuffers()
                if (swapResult != 0) {
                    onReady(Result.failure(IllegalStateException("EGL buffer swap failed: 0x${swapResult.toString(16)}")))
                    break
                }

                val remaining = FRAME_INTERVAL_NANOS - (System.nanoTime() - currentFrame)
                if (remaining > 0) LockSupport.parkNanos(remaining)
            }
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (exception: Exception) {
            onReady(Result.failure(exception))
        } finally {
            NativeEglBridge.nativeDestroy()
            running.set(false)
        }
    }

    companion object {
        private const val FRAME_INTERVAL_NANOS = 16_666_667L
        private const val STOP_TIMEOUT_MS = 2_000L
    }
}
