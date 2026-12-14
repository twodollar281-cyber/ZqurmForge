# Third-party runtime notices

## Android OpenJDK runtime archives

ZqurmForge downloads Android-compiled OpenJDK runtime archives on demand from [AngelAuraMC/angelauramc-openjdk-build](https://github.com/AngelAuraMC/angelauramc-openjdk-build). Applicable OpenJDK licensing and notices remain authoritative. Runtime archives are checked against embedded Java version/architecture metadata and pinned SHA-256 digests.

## Patched LWJGL Java runtime

The patched LWJGL Java classes are built from [AngelAuraMC/Amethyst-Android](https://github.com/AngelAuraMC/Amethyst-Android), pinned at commit `9423d6054115767b56de7ed0b83ed18fc1eba3c2`, from the `jre_lwjgl3glfw` module only. The upstream Amethyst app, UI, account flow, bootstrap and launcher Activity are not included. Amethyst is LGPL-3.0; LWJGL is BSD-3-Clause. Any redistribution of adapted/generated components must preserve the applicable license texts, notices and source-offer obligations. The upstream pinned source and license files are the authoritative notices.

## Java archive extraction dependencies

- Apache Commons Compress — Apache License 2.0.
- XZ for Java — consult the upstream XZ for Java project license and notices.
