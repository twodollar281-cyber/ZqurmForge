# Engine integration plan

## Why an adapter boundary?
ZqurmForge owns its branding, UI, settings experience and navigation. The Pojav-derived engine owns Java runtime provisioning, native libraries, LWJGL/GLFW, game launch orchestration and renderer-specific behavior.

## Upstream
The original `TeamPojavLauncher/PojavLauncher` repository is archived. Its README points to Amethyst-Android as successor. Evaluate the current Amethyst source, release/build workflow, submodules, native artifacts and license before selecting a pinned commit.

## Integration milestones
1. Pin a reviewed Amethyst-Android commit or release; do not track an unpinned branch in production.
2. Read all upstream and dependency licenses. Preserve notices and comply with source-distribution obligations.
3. Build upstream independently in GitHub Actions using its documented recursive checkout and Gradle task.
4. Identify the supported embedding/customization seam. Do not assume the upstream app module can be imported as a normal Android library.
5. Integrate engine launch APIs, JRE assets, native libraries and storage permissions.
6. Implement official Microsoft account authentication using an approved OAuth flow; never collect Microsoft passwords directly.
7. Connect version manifests, asset downloads, libraries, game profiles and launch options.
8. Add device tests across arm64 and other supported ABIs; validate renderer compatibility.
9. Only enable the Play button after a real runtime availability check succeeds.

## Current limitation
`LauncherEngine` is a placeholder interface. The starter UI APK does not launch Minecraft yet.
