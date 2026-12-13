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
    /** action: 0=release, 1=press, 2=repeat; keyCode is an Android KeyEvent code. */
    public static native void nativeQueueKey(int action, int androidKeyCode, int unicodeCodePoint, int metaState, long eventTimeMs);
    public static native boolean nativePollKeyEvent(long[] output);
    public static native boolean nativePollTouchEvent(double[] output);
    public static native boolean nativeHasSurface();
    public static native int[] nativeGetSurfaceSize();
}
