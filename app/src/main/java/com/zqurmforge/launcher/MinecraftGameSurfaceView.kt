package com.zqurmforge.launcher

import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

/**
 * Owns the Android game surface and forwards raw touch events to ZqurmForge's
 * native input queue. The future GLFW/EGL adapter consumes the same ANativeWindow.
 */
class MinecraftGameSurfaceView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {
    @Volatile
    var onSurfaceReady: ((Boolean, Int, Int) -> Unit)? = null

    @Volatile
    var onRendererReady: ((Result<String>) -> Unit)? = null

    @Volatile
    var onRenderFrame: ((Long) -> Unit)? = null

    @Volatile
    private var glfwInputAdapter: GlfwInputAdapter? = null
    private var glfwInputSink: GlfwInputSink? = null
    private var eglRenderLoop: EglRenderLoop? = null

    /** Attach after the patched GLFW layer has created its window and registered callback addresses. */
    fun attachGlfwInput(sink: GlfwInputSink) {
        glfwInputSink = sink
        glfwInputAdapter = GlfwInputAdapter(sink)
    }

    fun detachGlfwInput() {
        (glfwInputSink as? NativeGlfwCallbackSink)?.clear()
        glfwInputAdapter = null
        glfwInputSink = null
    }

    init {
        holder.addCallback(this)
        isFocusable = true
        isFocusableInTouchMode = true
        keepScreenOn = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        NativeGameSurface.nativeSetSurface(holder.surface)
        val width = width.coerceAtLeast(1)
        val height = height.coerceAtLeast(1)
        NativeGameSurface.nativeSurfaceChanged(width, height)
        eglRenderLoop?.stop()
        requestFocus()
        eglRenderLoop = EglRenderLoop(
            holder.surface,
            onReady = { result -> post { onRendererReady?.invoke(result) } },
            onFrame = { delta ->
                glfwInputAdapter?.drain()
                onRenderFrame?.invoke(delta)
            }
        ).also { it.start() }
        onSurfaceReady?.invoke(true, width, height)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        NativeGameSurface.nativeSurfaceChanged(width, height)
        onSurfaceReady?.invoke(true, width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        eglRenderLoop?.stop()
        eglRenderLoop = null
        detachGlfwInput()
        NativeGameSurface.nativeSetSurface(null)
        onSurfaceReady?.invoke(false, 0, 0)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val action = if (event.repeatCount > 0) 2 else 1
        NativeGameSurface.nativeQueueKey(action, keyCode, event.unicodeChar, event.metaState, event.eventTime)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        NativeGameSurface.nativeQueueKey(0, keyCode, 0, event.metaState, event.eventTime)
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (event.pointerCount == 0) {
            if (action == MotionEvent.ACTION_CANCEL) {
                NativeGameSurface.nativeQueueTouch(action, -1, 0f, 0f, event.eventTime)
            }
            return true
        }

        val index = event.actionIndex.coerceIn(0, event.pointerCount - 1)
        when (action) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN,
            MotionEvent.ACTION_MOVE -> {
                val first = if (action == MotionEvent.ACTION_MOVE) 0 else index
                val last = if (action == MotionEvent.ACTION_MOVE) event.pointerCount else index + 1
                for (pointer in first until last) {
                    NativeGameSurface.nativeQueueTouch(
                        action,
                        event.getPointerId(pointer),
                        event.getX(pointer),
                        event.getY(pointer),
                        event.eventTime
                    )
                }
                return true
            }
            MotionEvent.ACTION_POINTER_UP,
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                NativeGameSurface.nativeQueueTouch(
                    action,
                    event.getPointerId(index),
                    event.getX(index),
                    event.getY(index),
                    event.eventTime
                )
                return true
            }
        }
        return true
    }
}
