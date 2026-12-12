# Amethyst engine integration notes

## Current state

The Amethyst compatibility workflow builds the upstream Android application as a separate APK. That confirms the upstream source can be built in CI; it does **not** mean its runtime is packaged inside ZqurmForge.

The upstream `v3_openjdk` project is a complete Android application, not a plain launcher library. Its `app_pojavlauncher` module owns the `PojavApplication`, launcher and game activities, storage setup, Java runtime unpacking, foreground game service, JNI/native libraries, and renderer integration. It also depends on the `jre_lwjgl3glfw`, `forge_installer`, `arc_dns_injector`, `MioLibPatcher`, and `androidnsbypass` modules.

## Toolchain differences

| ZqurmForge starter | Amethyst upstream |
|---|---|
| AGP 8.7.3 | AGP 9.3.1 |
| Gradle 8.9 | Gradle wrapper 9.6.1 |
| compileSdk 35 | compileSdk 37 |
| Java target 17 | Java 8 source target in launcher module, JDK 8 and 17 build toolchains |
| Compose launcher app | Native Android launcher + SDL/LWJGL game surface |

## Integration sequence

1. Keep ZqurmForge's Compose UI as the product-facing launcher.
2. Bring in the Amethyst runtime modules and their native/AAR assets as source modules; do not treat the upstream APK as a Gradle library.
3. Reconcile AGP/Gradle/SDK/NDK versions and resolve manifest, resource, package, and application-class ownership.
4. Preserve Amethyst's application initialization and Java runtime unpacking, while moving its launcher/game activities and services behind a ZqurmForge runtime adapter.
5. Map ZqurmForge's installed version directory and authenticated Minecraft account into Amethyst's expected profile/storage model.
6. Test on an ARM64 Android device, including native extraction, renderer selection, foreground service behavior, and a real game launch.

The existing `LauncherEngine` deliberately reports `NOT_CONNECTED` until those steps are completed. The separate Amethyst compatibility APK must not be presented as a ZqurmForge build.
