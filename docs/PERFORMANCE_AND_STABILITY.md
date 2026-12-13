# ZqurmForge performance and stability strategy

## Non-negotiable principle

Do not promise a universal FPS lead over ZalithLauncher, MJLauncher or MojoLauncher. Android GPU drivers, SoCs, thermals, Minecraft versions, renderers, shader packs and mod combinations vary too much. The engineering goal is to minimize launcher overhead, select a suitable renderer per device, preserve thermal stability and publish reproducible benchmark results.

A device with ten mods must not be rejected just because it has ten mods. It must be preflighted for known conflicts and version/dependency issues. No launcher can guarantee that arbitrary third-party mods will never crash.

## Runtime foundation

ZqurmForge keeps its Compose UI and account/profile layer. Amethyst owns the game process/runtime responsibilities:
- Java 8 / 17 / 21 runtime selection by Minecraft version.
- LWJGL/GLFW, native extraction and Android surface lifecycle.
- OpenGL/Vulkan bridge and input/audio.
- Forge/Fabric/NeoForge installation paths supported by the pinned upstream revision.

The upstream repository is pinned to commit `9423d6054115767b56de7ed0b83ed18fc1eba3c2` from `AngelAuraMC/Amethyst-Android` branch `v3_openjdk`. Update this pin only through a reviewed change that rebuilds upstream and records the new commit.

## Performance workstreams

1. **Renderer selection:** do not hardcode one renderer for all devices. Collect GPU vendor/renderer from a real GL context, ABI and driver details; use a tested compatibility matrix. Keep a safe fallback.
2. **Frame pacing:** expose VSync, refresh-rate and frame-cap controls. Avoid forcing maximum refresh rate where it increases heat and throttling.
3. **Thermal stability:** measure sustained FPS over 10–20 minutes, not only a short peak. Sustained performance mode is a device-specific policy, not a universal on-switch.
4. **Memory:** reserve memory for Android, native graphics allocations, textures, audio and the launcher. Never equate Android's ART memory class with the embedded Java VM's safe maximum heap; the runtime adapter must apply a separately validated heap cap.
5. **Resolution:** offer resolution scaling and sensible render-distance defaults. Let users override them.
6. **Overhead:** avoid background polling, unnecessary Compose recompositions and duplicate downloads. Keep game rendering off the launcher UI thread.

## Mod preflight and crash prevention

Before launching a profile:
- Verify each JAR is a readable ZIP archive.
- Read Fabric, Forge and legacy Forge metadata when present.
- Detect duplicate mod IDs.
- Detect obvious known conflicts (initially Sodium + OptiFine).
- Check the selected loader and Minecraft version against mod metadata when a loader-aware dependency parser is available.
- Report missing dependencies and incompatible version ranges once a proper loader metadata resolver is integrated.
- Keep each profile's mods isolated; never mix Fabric and Forge mods by copying into a shared global folder.
- Preserve the game log and crash report, with tokens and private account data scrubbed.

Preflight warnings are not proof of compatibility. Some mods use custom metadata or runtime mixins that cannot be statically validated.

## Benchmark gate before performance claims

For each supported physical device, record:
- Exact device/SoC/GPU/driver, Android build and thermal state.
- Minecraft version, Java runtime, renderer and resolution.
- World seed/location, render/simulation distance and graphics settings.
- Mod list and versions.
- Average FPS, 1% low, frame-time variance, memory peak, temperature and crash-free session duration.

Compare against the same Minecraft version, world, settings, renderer-equivalent and mod set on other launchers. Publish raw logs and repeat runs. Do not claim a performance lead from a single device or short test.

## Current implementation status

- [x] Device capability snapshot and conservative starter profile model.
- [x] Initial offline mod JAR preflight: corrupt archives, duplicate IDs, multiple loader metadata and Sodium/OptiFine conflict.
- [x] Pin the upstream engine source revision in CI.
- [ ] Integrate Amethyst runtime modules and native assets into the branded app.
- [ ] Connect device profile to real runtime heap/renderer/surface settings.
- [ ] Add loader-aware dependency and Minecraft-version compatibility resolution.
- [ ] Add automated unit tests and physical-device benchmark matrix.
- [ ] Validate 10+ mod profiles across different loader families and device tiers.

The initial capability profile is advisory only. It does not yet change game JVM arguments or renderer selection.
