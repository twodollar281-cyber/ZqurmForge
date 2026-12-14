# Patched LWJGL runtime integration

ZqurmForge builds the patched LWJGL Java module from the pinned
AngelAuraMC/Amethyst-Android source revision
`9423d6054115767b56de7ed0b83ed18fc1eba3c2`. Only the `jre_lwjgl3glfw`
module's generated Java JARs are copied into ZqurmForge's own app assets.
The upstream launcher Activity, app module, screens, version browser,
account flow and bootstrap are not used.

## Build and staging

`scripts/build-patched-lwjgl.sh` checks out the exact source revision,
builds `:jre_lwjgl3glfw:build`, verifies that JARs were produced, and stages
the 3.3.3 artifacts under `app/src/main/assets/runtime/lwjgl3/3.3.3`.
The Android CI runs this script before assembling the APK.

At runtime, `PatchedLwjglRuntimeProvisioner` copies the patched JARs into
ZqurmForge's private files directory and returns the JAR paths for the
ZqurmForge-owned JLI classpath builder.

## Deliberate integration boundary

The patched Java JARs are not a complete Android game runtime. They do not,
by themselves, supply the Android ABI-specific native library set, GL4ES /
Zink / MobileGlues desktop-OpenGL compatibility, OpenAL Soft, or a complete
GLFW-to-ZqurmForge surface and input binding. The current ZqurmForge EGL
surface is GLES3 and cannot be represented as desktop OpenGL merely by adding
LWJGL classes.

The runtime must remain marked unavailable until those native components are
built and loaded for the device ABI, GLFW window/context ownership is connected
to the ZqurmForge surface, audio is initialized, and a vanilla world has been
verified on physical ARM64 Android hardware.
