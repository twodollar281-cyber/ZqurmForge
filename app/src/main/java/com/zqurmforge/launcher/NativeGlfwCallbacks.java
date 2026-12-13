package com.zqurmforge.launcher;

/**
 * Native callback dispatch boundary for the ZqurmForge-patched LWJGL GLFW
 * platform layer. Callback addresses are registered by the GLFW adapter after
 * GLFW creates its window; input is dispatched on the game/render thread.
 */
public final class NativeGlfwCallbacks {
    static {
        System.loadLibrary("zqurm_glfw_input");
    }

    private NativeGlfwCallbacks() {}

    public static native void nativeRegisterCallbacks(
        long glfwWindow, long keyCallback, long charCallback,
        long cursorCallback, long mouseButtonCallback
    );
    public static native void nativeClearCallbacks();
    public static native void nativeDispatchKey(int key, int scancode, int action, int modifiers);
    public static native void nativeDispatchChar(int codePoint);
    public static native void nativeDispatchCursor(double x, double y);
    public static native void nativeDispatchMouseButton(int button, int action, int modifiers);
}
