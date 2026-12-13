# Third-party runtime notices

## Android OpenJDK runtime archives

ZqurmForge can download Android-compiled OpenJDK runtime archives on demand from the public release assets of [AngelAuraMC/angelauramc-openjdk-build](https://github.com/AngelAuraMC/angelauramc-openjdk-build). These archives are not bundled in the ZqurmForge APK. The upstream project and each archive's applicable OpenJDK licensing/copyright notices remain authoritative; users should consult the upstream repository before redistribution.

ZqurmForge validates the extracted runtime's embedded Java version and architecture metadata. ZqurmForge pins the SHA-256 digest published by the GitHub Releases API for each supported Java/ABI archive and rejects mismatches before extraction. Pins must be reviewed and updated deliberately when upstream release assets change.

## Java archive extraction dependencies

- Apache Commons Compress — Apache License 2.0.
- XZ for Java — consult the upstream XZ for Java project license and notices.

These dependencies are used to unpack the downloaded runtime archives. They do not include or redistribute the upstream launcher application or its user interface.
