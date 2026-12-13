#!/usr/bin/env bash
set -euo pipefail

AMETHYST_DIR="${1:?Usage: prepare-amethyst-zqurmforge.sh /path/to/Amethyst-Android}"
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
APP_DIR="$AMETHYST_DIR/app_pojavlauncher"

test -f "$APP_DIR/build.gradle"
test -f "$APP_DIR/src/main/AndroidManifest.xml"

# Keep the upstream runtime, JRE manager, native renderers, services and game surface intact.
# Overlay only the ZqurmForge Compose launcher and its core Kotlin sources.
mkdir -p "$APP_DIR/src/main/java/com"
cp -R "$ROOT_DIR/app/src/main/java/com/zqurmforge" "$APP_DIR/src/main/java/com/"
mkdir -p "$APP_DIR/src/main/java/com/zqurmforge"
cp -R "$ROOT_DIR/launcher-core/src/main/java/com/zqurmforge/core" "$APP_DIR/src/main/java/com/zqurmforge/"

mkdir -p "$APP_DIR/src/main/java/com/zqurmforge/launcher"
cat > "$APP_DIR/src/main/java/com/zqurmforge/launcher/BuildConfig.kt" <<'KOTLIN'
package com.zqurmforge.launcher

/** Public native OAuth client identifier; intentionally no client secret is embedded. */
object BuildConfig {
    const val MICROSOFT_CLIENT_ID = ""
}
KOTLIN

python3 - "$AMETHYST_DIR" <<'PY'
from pathlib import Path
import sys
import os

root = Path(sys.argv[1])
app = root / "app_pojavlauncher"
gradle = app / "build.gradle"
text = gradle.read_text()

text = text.replace(
    "plugins {\n    id 'com.android.application' version '9.3.1'\n}",
    "plugins {\n    id 'com.android.application' version '9.3.1'\n    id 'org.jetbrains.kotlin.plugin.compose'\n}"
)
text = text.replace('applicationId "org.angelauramc.amethyst"', 'applicationId "com.zqurmforge.launcher"')
text = text.replace('"Amethyst (Debug)"', '"ZqurmForge"').replace('"Amethyst"', '"ZqurmForge"')
text = text.replace("'org.angelauramc.amethyst.debug'", "'com.zqurmforge.launcher.debug'")
text = text.replace("'org.angelauramc.amethyst.scoped.gamefolder.debug'", "'com.zqurmforge.launcher.scoped.gamefolder.debug'")
text = text.replace("'org.angelauramc.amethyst.scoped.controlfolder.debug'", "'com.zqurmforge.launcher.scoped.controlfolder.debug'")
text = text.replace("'org.angelauramc.amethyst.scoped.gamefolder'", "'com.zqurmforge.launcher.scoped.gamefolder'")
text = text.replace("'org.angelauramc.amethyst.scoped.controlfolder'", "'com.zqurmforge.launcher.scoped.controlfolder'")
text = text.replace("        prefab true\n        buildConfig true", "        prefab true\n        buildConfig true\n        compose true")
compose_deps = """    implementation platform('androidx.compose:compose-bom:2024.10.01')
    implementation 'androidx.activity:activity-compose:1.9.3'
    implementation 'androidx.compose.ui:ui'
    implementation 'androidx.compose.ui:ui-tooling-preview'
    implementation 'androidx.compose.material3:material3'
    implementation 'androidx.compose.material:material-icons-extended'
    implementation 'androidx.lifecycle:lifecycle-runtime-ktx:2.8.7'
"""
if "androidx.compose:compose-bom" not in text:
    text = text.replace("dependencies {\n", "dependencies {\n" + compose_deps, 1)
gradle.write_text(text)

root_gradle = root / "build.gradle"
root_text = root_gradle.read_text()
if "org.jetbrains.kotlin.plugin.compose" not in root_text:
    root_text = root_text.replace(
        "    id 'com.android.library' version '9.3.1' apply false",
        "    id 'com.android.library' version '9.3.1' apply false\n    id 'org.jetbrains.kotlin.plugin.compose' version '2.3.20' apply false"
    )
root_gradle.write_text(root_text)

# AGP 9 has built-in Kotlin support; do not apply the legacy kotlin-android plugin.
properties = root / "gradle.properties"
properties_text = properties.read_text()
properties_text = properties_text.replace("android.builtInKotlin=false", "android.builtInKotlin=true")
if "android.builtInKotlin=true" not in properties_text:
    properties_text += "\nandroid.builtInKotlin=true\n"
# MioLibPatcher requires a Java 8 compiler toolchain while Gradle itself runs on JDK 21.
jdk8_home = os.environ.get("JAVA_HOME_8_X64") or os.environ.get("JAVA_HOME_8")
if jdk8_home:
    properties_text = "\n".join(
        line for line in properties_text.splitlines()
        if not line.startswith("org.gradle.java.installations.paths=")
    )
    properties_text += f"\norg.gradle.java.installations.paths={jdk8_home}\n"
properties.write_text(properties_text)

# The storage bootstrap must run first: it unpacks the bundled JREs/native components,
# initializes Amethyst paths/preferences, and only then opens the ZqurmForge UI.
bootstrap = app / "src/main/java/net/kdt/pojavlaunch/TestStorageActivity.java"
bootstrap_text = bootstrap.read_text()
old = "Intent intent =  new Intent(this, LauncherActivity.class);"
new = "Intent intent = new Intent(this, com.zqurmforge.launcher.MainActivity.class);"
if old not in bootstrap_text:
    raise SystemExit("Could not locate Amethyst storage-bootstrap handoff")
bootstrap.write_text(bootstrap_text.replace(old, new))

manifest = app / "src/main/AndroidManifest.xml"
xml = manifest.read_text()
activity = """
        <activity
            android:name="com.zqurmforge.launcher.MainActivity"
            android:exported="true"
            android:launchMode="singleTop">
            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.BROWSABLE" />
                <data android:scheme="com.zqurmforge.launcher" android:host="oauth2redirect" />
            </intent-filter>
        </activity>
"""
if "com.zqurmforge.launcher.MainActivity" not in xml:
    xml = xml.replace("    </application>", activity + "    </application>")
manifest.write_text(xml)
PY

echo "ZqurmForge UI overlay and Amethyst runtime configuration prepared."
