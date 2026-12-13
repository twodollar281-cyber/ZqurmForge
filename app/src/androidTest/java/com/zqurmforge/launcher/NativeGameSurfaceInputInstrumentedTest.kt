package com.zqurmforge.launcher

import android.view.KeyEvent
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeGameSurfaceInputInstrumentedTest {
    @Test
    fun queuesAndPollsTouchAndKeyboardEventsWithoutAllocatingPerEvent() {
        NativeGameSurface.nativeQueueTouch(MotionEvent.ACTION_DOWN, 4, 120.5f, 240.25f, 1234L)
        val touch = DoubleArray(5)
        assertTrue(NativeGameSurface.nativePollTouchEvent(touch))
        assertArrayEquals(doubleArrayOf(MotionEvent.ACTION_DOWN.toDouble(), 4.0, 120.5, 240.25, 1234.0), touch, 0.001)

        NativeGameSurface.nativeQueueKey(1, KeyEvent.KEYCODE_W, 'w'.code, 0, 2345L)
        val key = LongArray(5)
        assertTrue(NativeGameSurface.nativePollKeyEvent(key))
        assertArrayEquals(longArrayOf(1L, KeyEvent.KEYCODE_W.toLong(), 'w'.code.toLong(), 0L, 2345L), key)
    }
}
