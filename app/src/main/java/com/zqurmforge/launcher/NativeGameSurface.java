package com.zqurmforge.launcher;

/**
 * Android Surface and touch-event boundary consumed by ZqurmForge's native
 * renderer/GLFW adapter. It does not depend on or launch another launcher.
 */
public final class NativeGameSurface {
    static {
        System.loadLibrary("zqurm_surface");
    }

    private NativeGameSurface() {}

    public static native void nativeSetSurface(android.view.Surface surface);
    public static native void nativeSurfaceChanged(int width, int height);
    public static native void nativeQueueTouch(int action, int pointerId, float x, float y, long eventTimeMs);
    public static native long nativeGetSurfacePointer();
    public static native int[] nativeGetSurfaceSize();
}
