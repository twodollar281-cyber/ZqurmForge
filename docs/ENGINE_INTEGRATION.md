# ZqurmForge runtime architecture

## Product boundary

ZqurmForge is an independent Android Minecraft Java launcher. Its own application ID, MainActivity, Compose UI, version catalogue, installer, local profile, mods directory, game directory and launch controls remain authoritative. PLAY must never open PojavLauncher, Amethyst or another launcher's Activity/UI.

Upstream Pojav/Amethyst code is a technical reference only unless specific components are deliberately adapted with license notices and source obligations preserved. Amethyst itself is an Android application with application-scoped initialization, storage, preferences, JNI, renderer, input and activity dependencies; it is not a drop-in runtime library.

## Implemented foundations

- [x] Standalone Android app and Compose UI.
- [x] Mojang version manifest browser.
- [x] ZqurmForge-private game directory under `files/minecraft`.
- [x] Downloads of client JAR, standard library artifacts, asset index/assets, logging config and native classifier archives when present.
- [x] SHA-1 validation where Mojang metadata supplies a hash.
- [x] Persisted selected version and installed-version detection.
- [x] Version Vault installed markers and selected-version persistence.
- [x] Metadata-driven launch-plan builder for classpath entries, main class, Java major version, modern/legacy game arguments, JVM arguments, missing-library diagnostics and native archive discovery.
- [x] Recursive Mojang `inheritsFrom` metadata resolution, inherited library/argument merging and base client-JAR selection for derived versions.
- [x] Mojang OS/architecture/feature rule evaluator.
- [x] Shell-free JVM command builder with classpath, game arguments, runtime paths and unresolved-placeholder guards.
- [x] ZqurmForge-owned `EmbeddedMinecraftRuntime` interface. The default implementation explicitly reports the missing renderer and never launches an external app.
- [x] On-demand Android OpenJDK provisioning for Java 8/17/21/25 on supported ARM and x86 ABIs, with private storage, archive path checks, runtime release/architecture validation and install progress.
- [x] ZqurmForge-owned Android NDK shared library exposing an in-process JNI bridge to the provisioned OpenJDK JLI_Launch entrypoint; ABI builds are part of CI.
- [x] JLI runner wrapper that validates the resolved plan and invokes the native bridge without shell execution or external launcher Activities.
- [x] ZIP-safe native archive staging utility with path-traversal rejection and extraction-size limits; it is not wired to Mojang's desktop-native classifiers.
- [x] PLAY validates the selected installation and prepares a launch plan, then reports the precise missing runtime status.
- [x] Standalone CI build; no Amethyst application overlay.

## Not yet implemented — required before Minecraft can launch

- [ ] Complete modern/legacy launch metadata normalization and compatibility tests across the supported version range.
- [ ] Verify Java runtime download/extraction on physical ARM64 and x86 Android devices.
- [ ] ABI-correct native library set. Mojang's standard Linux native classifiers are not Android ARM64 binaries; they must not be loaded as if they were.
- [ ] Android ABI-correct native library set and relocation/patching, including JNI dependencies. The ZIP staging helper must only receive Android-built binaries; Mojang Linux classifier archives are not Android natives.
- [x] ZqurmForge-owned Android Surface/ANativeWindow lifecycle, EGL ES 3 context creation, render-thread ownership and frame presentation host (graphics infrastructure only; not yet a Minecraft renderer).
- [x] Android keyboard and multi-pointer touch event queues with reusable JNI polling buffers.
- [x] Android-to-GLFW key/character/cursor/mouse translation and a native callback-address dispatch boundary for a patched LWJGL GLFW backend.
- [ ] Integrate the patched LWJGL GLFW Java/native implementation so it registers its callback addresses, creates a GLFW window on the owned EGL context, and polls events from the game render thread.
- [ ] Integrate an Android-compatible OpenGL compatibility layer for Minecraft's desktop OpenGL expectations; EGL ES 3 alone does not provide desktop OpenGL.
- [ ] Integrate OpenAL/audio output, clipboard, gamepad support and on-screen touch controls.
- [ ] Wire the JLI runner to the completed LWJGL/GLFW renderer and Android game surface lifecycle; validate runtime library loading on physical ARM64 hardware.
- [ ] Complete runtime stdout/stderr capture, crash reporting, lifecycle cancellation and exit-code presentation in the UI.
- [ ] Run app unit tests and emulator instrumentation tests for EGL, Surface and native input queues; test code is present but not yet verified by a completed CI run.
- [ ] First vanilla world launch verified on a physical ARM64 Android device.
- [ ] Fabric/Forge/NeoForge loader installation and regression tests.
- [ ] Device-specific FPS, 1% lows, frame-time, thermal and memory benchmarks.

## Runtime binary source

Java runtime archives are downloaded on demand from the AngelAuraMC Android OpenJDK build releases: https://github.com/AngelAuraMC/angelauramc-openjdk-build/releases. ZqurmForge does not bundle another launcher's APK or UI. Runtime archives are checked against their embedded Java version and architecture, then verified against a pinned SHA-256 digest before extraction.

## Launch contract

The adapter accepts a launch plan and player profile, initializes the correct embedded Java runtime, resolves Android-native libraries and renderer, creates the game surface, launches the selected Minecraft main class, and reports progress, process state, exit code and crash-log path back to ZqurmForge. It must not start another launcher's Activity or depend on its user-facing UI.

## Performance and compatibility

No universal FPS superiority or zero-crash guarantee is claimed. Performance depends on the device SoC/GPU/driver, renderer, thermals, Minecraft version and mods. Mod preflight is advisory, not proof of compatibility. A runtime must not be labelled launch-ready until a vanilla world has been launched and tested on physical Android hardware.
