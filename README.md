# ZqurmForge

An Android launcher project for Minecraft: Java Edition.

## Current stage
This repository contains the ZqurmForge Android shell, a dark Compose UI, settings scaffolding, a launcher-engine boundary, and GitHub Actions APK builds.

**Important:** The current starter APK is a UI/build foundation. It does not yet contain the Pojav/Amethyst game runtime, Microsoft sign-in, or Minecraft downloading. Those require integrating the upstream engine and its native/JRE assets in a later stage.

## Engine direction
The original PojavLauncher repository is archived. ZqurmForge is designed to integrate the maintained Pojav-derived successor, [Amethyst-Android](https://github.com/AngelAuraMC/Amethyst-Android), subject to its license and upstream build requirements.

## Build
GitHub Actions builds a debug APK on pushes and manual runs:
- Actions → Android CI → Run workflow
- Download the `ZqurmForge-debug-apk` artifact

## Local build
Requires JDK 17 and Android SDK 35:
```bash
gradle :app:assembleDebug
```

## Project layout
- `app/` — Android app and Compose UI
- `launcher-core/` — engine boundary and launcher models
- `.github/workflows/` — CI build
- `docs/ENGINE_INTEGRATION.md` — planned engine integration steps

## Legal
Minecraft is a trademark of Mojang Studios/Microsoft. ZqurmForge is an independent, unofficial project and is not affiliated with Mojang or Microsoft. Do not distribute Minecraft game files. Users must provide legitimate game access and authenticate through supported official methods.

Review all upstream licenses and preserve required notices before incorporating third-party source or binaries.
