# ZqurmForge

An independent Android launcher for Minecraft: Java Edition.

## Product direction

ZqurmForge is a standalone launcher. Its own UI, version catalogue, downloads, profile store, mods directory, game directory and launch controls belong to this app. Pressing PLAY must not open PojavLauncher, Amethyst, or any other launcher UI.

Pojav/Amethyst may be referenced as upstream technical research or selectively adapted runtime components under their applicable licenses. ZqurmForge does not embed or rebrand the upstream launcher application as its product.

## Current stage

The standalone Android shell, Compose UI, Mojang version manifest browser, Minecraft file installer, local profile, mod preflight scanner and device capability advisor are present. The Android-compatible Java VM, native libraries, renderer/input/audio bridge and direct game launch adapter are still under development. A successful APK build is not evidence that Minecraft can launch yet.

See [the runtime architecture and verified status](docs/ENGINE_INTEGRATION.md).

## Build

GitHub Actions builds the standalone debug APK:
- Actions → **ZqurmForge Standalone Android APK**
- Download the `ZqurmForge-Standalone-Debug` artifact

Local build requires JDK 17, Android SDK 35 and Gradle 8.9:
```bash
gradle :app:assembleDebug
```

## Project layout

- `app/` — standalone Android app and Compose UI
- `launcher-core/` — version metadata, installer and runtime boundary
- `.github/workflows/` — CI builds
- `docs/ENGINE_INTEGRATION.md` — runtime architecture and milestones

## Legal

Minecraft is a trademark of Mojang Studios/Microsoft. ZqurmForge is an independent, unofficial project and is not affiliated with Mojang or Microsoft. Do not distribute Minecraft game files. Users must provide legitimate game access and authenticate through supported official methods. Preserve all third-party license notices and comply with the licenses of any code or binaries that may later be adapted.


## Third-party notices

See [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md) for runtime archive sources and dependency licensing notes.
