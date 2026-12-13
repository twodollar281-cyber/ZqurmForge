package com.zqurmforge.launcher

import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View

/**
 * Owns the Android game surface and forwards raw touch events to ZqurmForge's
 * native input queue. The future GLFW/EGL adapter consumes the same ANativeWindow.
 */
class MinecraftGameSurfaceView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {
    @Volatile
    var onSurfaceReady: ((Boolean, Int, Int) -> Unit)? = null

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
        onSurfaceReady?.invoke(true, width, height)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        NativeGameSurface.nativeSurfaceChanged(width, height)
        onSurfaceReady?.invoke(true, width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        NativeGameSurface.nativeSetSurface(null)
        onSurfaceReady?.invoke(false, 0, 0)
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
        val pointerId = event.getPointerId(index)
        when (action) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN,
            MotionEvent.ACTION_MOVE,
            MotionEvent.ACTION_MOVE -> {
                for (pointer in 0 until event.pointerCount) {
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
                    pointerId,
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
