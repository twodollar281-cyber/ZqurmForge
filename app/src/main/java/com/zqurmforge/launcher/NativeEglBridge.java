package com.zqurmforge.launcher;

import android.view.Surface;

/**
 * Minimal EGL ES 3 context lifecycle owned by ZqurmForge.
 * The LWJGL/Mesa translation layer will bind this context on its render thread.
 */
public final class NativeEglBridge {
    static {
        System.loadLibrary("zqurm_egl");
    }

    private NativeEglBridge() {}

    /** Returns zero on success, otherwise a negative setup stage code. */
    public static native int nativeCreate(Surface surface);
    /** Returns zero on success, otherwise the EGL error code. */
    public static native int nativeMakeCurrent();
    public static native int nativeSwapBuffers();
    public static native String nativeGetRendererInfo();
    public static native void nativeClear(float red, float green, float blue, float alpha);
    public static native void nativeDestroy();
}
