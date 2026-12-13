#!/usr/bin/env bash
set -euo pipefail

# Build only the patched LWJGL Java runtime module from a pinned upstream
# source revision. The Amethyst Android application and its UI are never built
# or copied into ZqurmForge.
UPSTREAM_URL="https://github.com/AngelAuraMC/Amethyst-Android.git"
UPSTREAM_COMMIT="9423d6054115767b56de7ed0b83ed18fc1eba3c2"
WORK_DIR="${RUNNER_TEMP:-/tmp}/zqurmforge-patched-lwjgl"
DEST_DIR="$GITHUB_WORKSPACE/app/src/main/assets/runtime/lwjgl3/3.3.3"

rm -rf "$WORK_DIR"
git init "$WORK_DIR"
git -C "$WORK_DIR" remote add origin "$UPSTREAM_URL"
git -C "$WORK_DIR" fetch --depth 1 origin "$UPSTREAM_COMMIT"
git -C "$WORK_DIR" checkout --detach FETCH_HEAD

ACTUAL_COMMIT="$(git -C "$WORK_DIR" rev-parse HEAD)"
if [[ "$ACTUAL_COMMIT" != "$UPSTREAM_COMMIT" ]]; then
  echo "Pinned LWJGL source revision mismatch: $ACTUAL_COMMIT" >&2
  exit 1
fi

# This task builds the patched LWJGL/GLFW Java modules only. It does not build,
# package, or launch the upstream Android application.
(
  cd "$WORK_DIR"
  chmod +x ./gradlew
  ./gradlew --no-daemon :jre_lwjgl3glfw:build
)

SOURCE_DIR="$WORK_DIR/app_pojavlauncher/src/main/assets/components/lwjgl3/3.3.3"
if [[ ! -d "$SOURCE_DIR" ]]; then
  echo "Patched LWJGL 3.3.3 output directory was not created." >&2
  exit 1
fi
if ! find "$SOURCE_DIR" -maxdepth 1 -type f -name '*.jar' -print -quit | grep -q .; then
  echo "Patched LWJGL build produced no JAR files." >&2
  exit 1
fi

rm -rf "$DEST_DIR"
mkdir -p "$DEST_DIR"
cp "$SOURCE_DIR"/*.jar "$DEST_DIR"/
if [[ -f "$SOURCE_DIR/version" ]]; then
  cp "$SOURCE_DIR/version" "$DEST_DIR/version"
fi
printf 'Patched LWJGL assets staged: %s\n' "$DEST_DIR"
