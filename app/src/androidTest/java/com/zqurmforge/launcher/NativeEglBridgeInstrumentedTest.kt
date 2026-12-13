package com.zqurmforge.launcher

import android.graphics.SurfaceTexture
import android.view.Surface
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeEglBridgeInstrumentedTest {
    @Test
    fun createsMakesCurrentRendersAndDestroysEs3Context() {
        val texture = SurfaceTexture(0)
        val surface = Surface(texture)
        try {
            texture.setDefaultBufferSize(640, 480)
            val createResult = NativeEglBridge.nativeCreate(surface)
            assertEquals("EGL ES3 context creation failed with stage code $createResult", 0, createResult)
            assertEquals(0, NativeEglBridge.nativeMakeCurrent())
            val rendererInfo = NativeEglBridge.nativeGetRendererInfo()
            org.junit.Assert.assertTrue(rendererInfo, rendererInfo.contains("OpenGL ES"))
            NativeEglBridge.nativeClear(0.08f, 0.12f, 0.18f, 1.0f)
            assertEquals(0, NativeEglBridge.nativeSwapBuffers())
        } finally {
            NativeEglBridge.nativeDestroy()
            surface.release()
            texture.release()
        }
    }
}
