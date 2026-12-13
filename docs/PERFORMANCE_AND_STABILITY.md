# ZqurmForge performance and stability strategy

## Non-negotiable principle

Do not promise a universal FPS lead over ZalithLauncher, MJLauncher or MojoLauncher. Android GPU drivers, SoCs, thermals, Minecraft versions, renderers, shaders and mod combinations vary too much. The engineering goal is to minimize launcher overhead, select a suitable renderer per device, preserve thermal stability and publish reproducible benchmark results.

A device with ten mods must not be rejected just because it has ten mods. Preflight known conflicts and dependency/version issues; never promise that arbitrary third-party mods cannot crash.

## Runtime foundation

The branded runtime APK is built from pinned Amethyst commit `9423d6054115767b56de7ed0b83ed18fc1eba3c2`. Amethyst owns Java runtime selection, native extraction, LWJGL/GLFW, renderer/surface lifecycle, input/audio, game process and supported mod-loader workflows. ZqurmForge overlays the Compose UI and a local-account bridge.

The current Play action opens Amethyst's launcher activity. The lower-level `LauncherEngine` abstraction, Version Vault install path, Mod Workshop profile path, and runtime tuning controls are not yet connected to Amethyst internals.

## Performance workstreams

1. **Renderer selection:** never hardcode one renderer for all devices. Collect GPU vendor/renderer from a real GL context, ABI and driver details; use a tested compatibility matrix and safe fallback.
2. **Frame pacing:** expose VSync, refresh-rate and frame-cap controls. Avoid forcing maximum refresh rate where it increases heat and throttling.
3. **Thermal stability:** measure sustained FPS over 10–20 minutes, not only a short peak. Sustained-performance mode is device-specific.
4. **Memory:** reserve memory for Android, native graphics allocations, textures, audio and launcher. Android ART memory class is not the embedded Java VM's safe maximum heap.
5. **Resolution:** offer resolution scaling and sensible render-distance defaults with user overrides.
6. **Overhead:** avoid background polling, unnecessary Compose recompositions and duplicate downloads. Keep game rendering off the launcher UI thread.

## Mod preflight and crash prevention

Before launching a profile:
- Verify each JAR is a readable ZIP archive.
- Read Fabric, Forge and legacy Forge metadata.
- Detect duplicate mod IDs and obvious known conflicts.
- Check selected loader and Minecraft version against mod metadata.
- Resolve missing dependencies and incompatible version ranges through loader-aware metadata.
- Keep profile mods isolated; never mix Fabric and Forge mods in one shared folder.
- Preserve game logs/crash reports while scrubbing tokens and private account data.

Static preflight cannot prove runtime compatibility. Custom metadata, mixins, native dependencies and mod interactions may still crash.

## Benchmark gate

For each supported physical device, record exact device/SoC/GPU/driver, Android build, thermal state, Minecraft version, Java runtime, renderer, resolution, world/seed/location, render/simulation distance, graphics settings, mod list, average FPS, 1% low, frame-time variance, peak memory, temperature and crash-free duration.

Compare the same game version/world/settings and equivalent renderer/mod set across launchers. Repeat runs and publish raw logs. Never claim a performance lead from a single short test.

## Current implementation status

- [x] Device capability snapshot and conservative starter profile model.
- [x] Initial offline JAR preflight for corrupt archives, duplicate IDs, mixed loader metadata and Sodium/OptiFine conflict.
- [x] Pin upstream engine source and build it in CI.
- [x] Runtime APK workflow overlays ZqurmForge UI onto the Amethyst app.
- [x] Play action hands off to Amethyst's launcher UI.
- [ ] Complete merged runtime APK build on latest revision.
- [ ] Physical-device vanilla launch, storage/runtime and renderer validation.
- [ ] Connect device profile to real Java heap/renderer/surface settings.
- [ ] Connect Version Vault and Mod Workshop to the runtime's actual profiles/game directory.
- [ ] Add loader-aware dependency/version resolution and 10+ mod regression matrix.
- [ ] Publish sustained FPS, frame-time, memory and thermal benchmarks.

No FPS gain or universal mod compatibility is claimed until the above device tests exist.
