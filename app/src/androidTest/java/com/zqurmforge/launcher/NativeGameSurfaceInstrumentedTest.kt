package com.zqurmforge.launcher

import android.graphics.SurfaceTexture
import android.view.Surface
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeGameSurfaceInstrumentedTest {
    @Test
    fun attachesAndReleasesAndroidNativeWindow() {
        val texture = SurfaceTexture(0)
        val surface = Surface(texture)
        try {
            texture.setDefaultBufferSize(800, 600)
            NativeGameSurface.nativeSetSurface(surface)
            NativeGameSurface.nativeSurfaceChanged(800, 600)

            assertNotEquals(0L, NativeGameSurface.nativeGetSurfacePointer())
            assertArrayEquals(intArrayOf(800, 600), NativeGameSurface.nativeGetSurfaceSize())
        } finally {
            NativeGameSurface.nativeSetSurface(null)
            surface.release()
            texture.release()
        }
        assertEqualsZeroSurface()
    }

    private fun assertEqualsZeroSurface() {
        assertArrayEquals(intArrayOf(0, 0), NativeGameSurface.nativeGetSurfaceSize())
        org.junit.Assert.assertEquals(0L, NativeGameSurface.nativeGetSurfacePointer())
    }
}
