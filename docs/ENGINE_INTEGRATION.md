# ZqurmForge engine integration

## Architecture

ZqurmForge owns the branded Compose home/profile UI. The pinned Amethyst Android application supplies the real Minecraft Java runtime: storage bootstrap, Java runtimes, native libraries, LWJGL/GLFW, renderers, input/audio, game service, version installation and launch orchestration.

Amethyst is an Android application, not a drop-in library. The runtime APK workflow therefore builds the pinned upstream application and overlays ZqurmForge's Kotlin UI/core sources into that same application. It does not package a second launcher APK.

## Runtime flow

1. Android starts Amethyst's `TestStorageActivity`.
2. Amethyst initializes its game storage, preferences and bundled runtime/native components.
3. The bootstrap hands off to ZqurmForge's Compose `MainActivity`.
4. The ZqurmForge Play button opens Amethyst's real `LauncherActivity`.
5. Amethyst's launcher handles version selection/installation, local or Microsoft account selection, and the actual Minecraft launch.

The ZqurmForge local profile bridge writes the selected player name into Amethyst's offline account store. This is an offline identity only; it does not grant Minecraft ownership or online-server authentication.

The `LauncherEngine` abstraction in `:launcher-core` remains disconnected. The current Play action deliberately hands off to Amethyst's supported launcher activity rather than pretending that a new direct engine API exists.

## Selected upstream and licensing

- Repository: https://github.com/AngelAuraMC/Amethyst-Android
- Branch: `v3_openjdk`
- Pinned commit: `9423d6054115767b56de7ed0b83ed18fc1eba3c2`
- Upstream Android module: `:app_pojavlauncher`
- Build task: `:app_pojavlauncher:assembleDebug`
- Recursive submodule checkout is required.
- Upstream license: LGPL-3.0. Preserve notices, provide corresponding source and comply with relinking/redistribution obligations. Review all bundled dependency and native-library licenses before distribution.

The CI integration script `scripts/prepare-amethyst-zqurmforge.sh` overlays the ZqurmForge sources, configures Compose/Kotlin compilation, rebrands the application/package authorities, and changes the upstream storage-bootstrap handoff to the ZqurmForge UI.

## Accounts

- The ZqurmForge UI currently exposes a local player name and syncs it into Amethyst's local/offline account store in the merged runtime build.
- Local/offline identity does not authenticate to online-mode multiplayer servers and is not proof of Minecraft Java entitlement.
- The Microsoft OAuth prototype is not enabled in the merged APK because the current app registration previously returned an invalid-app-registration error. Amethyst's own supported Microsoft login remains available from its launcher UI, subject to valid app registration and account entitlement.
- Never collect Microsoft passwords in ZqurmForge or bypass Xbox/XSTS/Minecraft entitlement checks.

## Current status (verified 2026-12-13)

- [x] ZqurmForge Compose UI and local profile presentation.
- [x] Pinned Amethyst source builds independently in CI.
- [x] Runtime APK workflow overlays ZqurmForge UI/core sources into the Amethyst application.
- [x] Amethyst storage bootstrap remains the app entry point and runs before the Compose UI.
- [x] ZqurmForge Play button hands off to Amethyst's real launcher activity.
- [x] Local player name bridge to Amethyst offline account storage.
- [ ] Successful merged APK build on the latest PR revision (CI pending).
- [ ] Install and launch a Minecraft world on a physical Android device.
- [ ] Verify local-account creation/selection and a first vanilla launch end-to-end.
- [ ] Connect ZqurmForge Version Vault and Mod Workshop to Amethyst's actual game directory/profile APIs.
- [ ] Route renderer/heap recommendations into validated runtime settings.
- [ ] Add loader-aware dependency and Minecraft-version checks plus 10+ mod regression profiles.
- [ ] Run sustained FPS/frame-time/thermal benchmarks on physical devices.

## Important boundaries

A successful CI build proves compilation and APK packaging, not that a world has launched on a physical phone. First-run storage permissions, device GPU drivers, ABI-specific native libraries, Java runtime selection and Minecraft version compatibility still require device testing. Do not claim FPS superiority or universal mod-crash immunity without reproducible benchmarks.
