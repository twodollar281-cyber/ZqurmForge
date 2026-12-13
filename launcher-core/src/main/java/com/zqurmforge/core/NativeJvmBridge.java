package com.zqurmforge.core;

/** JNI boundary for starting an Android OpenJDK runtime through its JLI entrypoint. */
public final class NativeJvmBridge {
    static {
        System.loadLibrary("zqurm_jvm");
    }

    private NativeJvmBridge() {}

    public static native int launch(String javaHome, String gameDirectory, String nativeDirectory, String[] arguments);
}
