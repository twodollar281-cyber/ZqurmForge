# ZqurmForge

An Android launcher project for Minecraft: Java Edition.

## Current stage
This repository contains the ZqurmForge Android shell, a dark Compose UI, settings scaffolding, a launcher-engine boundary, and GitHub Actions APK builds.

**Important:** The current APK is still a UI/build foundation, not a playable launcher. The Amethyst/Pojav-derived runtime, Microsoft/Xbox authentication, Minecraft downloads, Java runtimes, native libraries and game launch pipeline are not yet integrated. See [the integration plan](docs/ENGINE_INTEGRATION.md) for the verified status and implementation milestones.

## Engine direction
The selected engine candidate is [Amethyst-Android](https://github.com/AngelAuraMC/Amethyst-Android), a maintained Pojav-derived Android/iOS Java launcher. Its upstream source documents Microsoft/Xbox/Minecraft account authentication and game runtime capabilities. ZqurmForge will keep its own UI and branding while integrating a pinned upstream runtime, subject to LGPL-3.0 and dependency license obligations.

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
