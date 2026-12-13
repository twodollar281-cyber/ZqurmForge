# ZqurmForge runtime architecture

## Product boundary

ZqurmForge is a standalone Android Minecraft Java launcher. Its own Android application ID, MainActivity, Compose UI, version catalogue, installer, account store, mods directory, settings, and game directory remain authoritative. Pressing PLAY must never open another launcher's Activity or require the user to operate a second launcher.

## Runtime integration boundary

Minecraft Java on Android needs more than downloading the Mojang client JAR. A compatible embedded runtime must provide an Android-compatible Java VM, ABI-specific native libraries, a window/input/audio bridge, an OpenGL renderer, and a launch orchestrator. Those components must be hosted behind a ZqurmForge-owned adapter API and receive the selected version/profile/game directory directly.

Pojav/Amethyst source may be studied or selectively adapted as an implementation reference under its applicable licenses. The upstream launcher application, its launcher Activity, version browser, account UI, and storage bootstrap are not the ZqurmForge product and must not be overlaid or launched as a second UI.

## Current implementation status

- [x] Standalone ZqurmForge Android application and Compose UI.
- [x] Mojang version manifest catalogue in ZqurmForge.
- [x] ZqurmForge-owned version download directory: `files/minecraft`.
- [x] Download of version metadata, client JAR, allowed library artifacts, asset index and asset objects with SHA-1 checks where provided.
- [x] ZqurmForge-owned local display profile and mods directory.
- [x] Device capability advisor and offline mod archive preflight scanner.
- [x] CI builds the standalone `:app:assembleDebug` application; it does not check out or overlay an upstream launcher app.
- [x] PLAY no longer opens Amethyst/Pojav or any external launcher.
- [ ] Android-compatible Java runtime provisioning inside the standalone app.
- [ ] ABI-specific native library extraction and linking.
- [ ] Renderer/window/input/audio integration hosted by ZqurmForge.
- [ ] Version metadata normalization and game-directory layout compatible with the embedded runtime.
- [ ] Direct launch adapter from selected ZqurmForge version/profile to the embedded runtime.
- [ ] First vanilla world launch verified on a physical Android device.
- [ ] Fabric/Forge/NeoForge installation and compatibility regression testing.
- [ ] Device-specific FPS, frame-time, thermal and memory benchmarks.

## Launch contract

The future runtime adapter must accept an explicit launch request containing the selected installed version, game directory, player identity/authentication result, Java runtime requirement, JVM/game arguments, classpath, native library directory, and renderer configuration. It must return structured progress, process state, exit code and crash-log location to ZqurmForge. It must not hand control to another launcher Activity.

## Honest performance and compatibility policy

No universal FPS superiority or zero-crash guarantee is made. Performance and mod stability require device-specific tests. The preflight scanner is advisory and does not prove arbitrary mod compatibility. Do not label a runtime launch-ready until a vanilla world has launched on physical Android hardware.
