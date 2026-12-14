# ZqurmForge runtime architecture

## Product boundary

ZqurmForge is an independent Android Minecraft Java launcher. Its own application ID, MainActivity, Compose UI, version catalogue, installer, local profile, mods directory, game directory and launch controls remain authoritative. PLAY must never open PojavLauncher, Amethyst or another launcher's Activity/UI.

Upstream Pojav/Amethyst code is a technical reference only unless specific components are deliberately adapted with license notices and source obligations preserved. Amethyst itself is an Android application with application-scoped initialization, storage, preferences, JNI, renderer, input and activity dependencies; it is not a drop-in runtime library.

## Implemented foundations

- [x] Standalone Android app and Compose UI.
- [x] Mojang version manifest browser and private game directory.
- [x] Metadata, client JAR, library and asset installation with supplied hash validation.
- [x] Version inheritance resolution and launch-plan generation.
- [x] Shell-free JLI command builder and in-process JNI/JLI bridge.
- [x] On-demand Android OpenJDK provisioning for supported Java/ABI combinations.
- [x] ZqurmForge-owned EGL GLES3 surface host, render-thread ownership and input queues.
- [x] Android-to-GLFW input translation and callback-dispatch boundary.
- [x] Pinned upstream patched LWJGL 3.3.3 Java module build in CI.
- [x] Private staging of patched LWJGL JARs and optional JLI classpath injection.
- [x] CI unit tests and Android instrumentation-test workflow definition.

## Still required before Minecraft can launch

- [ ] Connect the patched LWJGL GLFW implementation to ZqurmForge's actual native callback bridge and EGL surface.
- [ ] Build/package Android ABI-specific LWJGL native dependencies; upstream Java JARs alone are not enough.
- [ ] Integrate a desktop OpenGL compatibility renderer (GL4ES for its supported GL feature level, with an appropriate higher-level backend for versions/mods that require more).
- [ ] Integrate Android OpenAL Soft native output and the LWJGL OpenAL Java/native binding.
- [ ] Connect renderer context creation, swap, input polling, clipboard, gamepad and touch controls to the patched GLFW methods.
- [ ] Wire the JLI runner to the complete renderer/audio lifecycle, output capture, crash reporting and exit status.
- [ ] Verify Java, renderer and audio libraries on physical ARM64 hardware.
- [ ] Launch a vanilla world on a physical device; only then begin loader/mod regression and performance benchmarks.

Mojang's Linux native classifier archives are not Android ABI binaries and must not be loaded as Android libraries. The existing safe ZIP extractor is only for Android-built native artifacts.

## Patched LWJGL build

See [PATCHED_LWJGL_INTEGRATION.md](PATCHED_LWJGL_INTEGRATION.md). CI checks out a pinned upstream revision and builds only the `jre_lwjgl3glfw` Java module. It does not build or package the upstream launcher application, UI, bootstrap, account screens or version browser.

## Launch contract

The ZqurmForge-owned adapter accepts the selected installed version, profile, Java requirement, JVM/game arguments, classpath, native directory, renderer and audio configuration. It launches the selected Minecraft main class in-process and reports lifecycle, exit code and crash log to ZqurmForge. No external launcher Activity may be started.

## Performance and compatibility

No universal FPS superiority or zero-crash guarantee is claimed. Performance depends on SoC/GPU/driver, renderer, thermals, Minecraft version and mods. Mod preflight is advisory. Runtime readiness requires a successful physical-device vanilla world launch.
