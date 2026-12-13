# ZqurmForge engine integration plan

## Product direction

ZqurmForge owns the product identity, Compose UI, navigation, profile presentation and user-facing settings. The Amethyst/Pojav-derived runtime owns Minecraft Java execution: JRE provisioning, native libraries, LWJGL/GLFW, renderers, controls, game launch orchestration and mod-loader integration.

Do not recreate a Minecraft runtime from scratch. Integrate a pinned, reviewed upstream engine and build ZqurmForge's experience around its supported extension points.

## Selected upstream

- Repository: https://github.com/AngelAuraMC/Amethyst-Android
- Android module: `:app_pojavlauncher`
- Upstream build task: `:app_pojavlauncher:assembleDebug`
- Clone requirement: recursive checkout, because upstream uses submodules.
- The upstream README documents Android Java launcher support, Java 8/17/21 mobile runtimes, Minecraft version support, and Forge/Fabric support.
- Upstream license: LGPL-3.0. Preserve notices, comply with source redistribution and relinking requirements, and review every bundled dependency license before shipping.

The current ZqurmForge `:app` is a small Compose shell, not an engine library. Do not assume Amethyst's Android application module can be added as a normal Gradle library. First build upstream independently, map its application/activity and launch seams, then decide whether to adapt the upstream app module or extract a maintainable engine module. Keep this decision documented and pin an exact upstream commit.

## Microsoft account authentication

Microsoft sign-in is supported by the upstream Pojav-derived codebase; it is not inherently unavailable in Android launchers. The upstream implementation uses a browser-based Microsoft authorization step and then exchanges credentials through the Xbox Live, XSTS and Minecraft Services authentication chain before checking the Minecraft Java profile/entitlement.

ZqurmForge requirements:
1. Use the supported upstream authentication implementation or a reviewed compatible implementation; do not collect or ask users to type their Microsoft password into ZqurmForge.
2. Use the system browser / secure authorization flow and validate the redirect/state as required by the chosen upstream implementation.
3. Exchange the Microsoft result for Xbox Live and XSTS credentials, then obtain a Minecraft Services token.
4. Verify the Java profile and game entitlement before enabling online play.
5. Store refresh credentials using Android Keystore-backed encrypted storage; never log access tokens, refresh tokens, authorization codes or passwords.
6. Support sign-out and account removal, token refresh, expired sessions, missing Xbox profile, missing Java entitlement, network errors and revoked consent.
7. Do not bypass Microsoft/Xbox authentication or Minecraft ownership checks. Local/offline profiles, if ever offered for permitted testing, must be clearly separated from authenticated online play and must not impersonate entitlement.

## Integration milestones

### A. Upstream feasibility and legal review
- [ ] Pin an exact Amethyst commit/tag.
- [ ] Clone recursively and build upstream in CI with its documented Gradle task.
- [ ] Inventory modules, submodules, native binaries, JRE assets, ABIs and licenses.
- [ ] Identify app/activity customization and engine launch APIs.
- [ ] Decide whether ZqurmForge becomes a branded upstream app fork or consumes a separated engine module.

### B. Engine integration
- [ ] Integrate JRE provisioning for supported Android ABIs.
- [ ] Integrate native libraries, LWJGL/GLFW and renderer selection.
- [ ] Connect storage paths and Android scoped-storage handling.
- [ ] Implement engine availability checks and real launch callbacks.
- [ ] Keep the Play button disabled until a real compatible runtime and profile are ready.

### C. Accounts
- [ ] Implement Microsoft browser sign-in using the selected upstream flow.
- [ ] Validate Xbox Live and XSTS results.
- [ ] Validate Minecraft Java profile and entitlement.
- [ ] Add encrypted token persistence, refresh and sign-out.
- [ ] Add account/error UI and tests without exposing secrets.

### D. Game content and profiles
- [ ] Load official version manifests.
- [ ] Download version metadata, libraries, assets and client files with integrity checks.
- [ ] Support per-version game directories and launch arguments.
- [ ] Add Forge/Fabric/NeoForge support only through compatible upstream installer paths.
- [ ] Add mod/profile management and safe import/export.

### E. Quality and release
- [ ] Add unit and instrumentation tests for auth, downloads and profile state.
- [ ] Test on physical arm64 devices and other explicitly supported ABIs.
- [ ] Verify graphics/renderers, touch controls, keyboard/mouse and gamepad.
- [ ] Add crash reporting that scrubs credentials and personal tokens.
- [ ] Produce signed release builds; do not publish an unsigned debug APK as a production release.

## Current repository status (verified 2026-12-13)

The repository currently contains:
- Kotlin / Jetpack Compose launcher UI with local player profiles.
- A Microsoft OAuth/Xbox/Minecraft authentication prototype. A real Microsoft app-registration approval error was observed during testing; successful Java entitlement sign-in has not been verified end-to-end.
- Official Mojang version manifest retrieval.
- An installer for version metadata, client JAR, permitted library artifacts, asset index and asset objects with SHA-1 checks.
- A placeholder `LauncherEngine`; `launch()` still fails intentionally because no game runtime is connected.
- A separately built Amethyst upstream compatibility APK workflow. This is not the ZqurmForge app runtime.

Still missing from ZqurmForge:
- Amethyst runtime source/modules and their required native/JRE assets.
- Java runtime provisioning and version-aware runtime selection.
- Native library extraction, LWJGL/GLFW bridge, renderer/surface lifecycle and game process orchestration.
- Version-specific launch argument construction and a real game launch.
- Loader-aware Forge/Fabric/NeoForge installation and full mod dependency/version checks.
- Physical-device FPS, frame-time, thermal and multi-mod stability benchmarks.

The performance advisor and initial mod preflight scanner are advisory foundations only. They do not launch Minecraft, select a renderer, set the embedded JVM heap, or guarantee mod compatibility.
