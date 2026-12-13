package com.zqurmforge.launcher

import android.view.KeyEvent
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeGameSurfaceInputInstrumentedTest {
    @Test
    fun queuesAndPollsTouchAndKeyboardEvents() {
        NativeGameSurface.nativeQueueTouch(MotionEvent.ACTION_DOWN, 4, 120.5f, 240.25f, 1234L)
        val touch = NativeGameSurface.nativePollTouchEvent()
        assertNotNull(touch)
        assertArrayEquals(doubleArrayOf(MotionEvent.ACTION_DOWN.toDouble(), 4.0, 120.5, 240.25, 1234.0), touch!!, 0.001)

        NativeGameSurface.nativeQueueKey(1, KeyEvent.KEYCODE_W, 'w'.code, 0, 2345L)
        val key = NativeGameSurface.nativePollKeyEvent()
        assertNotNull(key)
        assertArrayEquals(longArrayOf(1L, KeyEvent.KEYCODE_W.toLong(), 'w'.code.toLong(), 0L, 2345L), key)
    }
}
