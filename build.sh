#!/usr/bin/env bash
set -euo pipefail

# Locate Android SDK
if [ -n "${ANDROID_HOME:-}" ]; then
  SDK="$ANDROID_HOME"
elif [ -n "${ANDROID_SDK_ROOT:-}" ]; then
  SDK="$ANDROID_SDK_ROOT"
elif [ -d "$HOME/Library/Android/sdk" ]; then
  SDK="$HOME/Library/Android/sdk"
elif [ -d "$HOME/Android/Sdk" ]; then
  SDK="$HOME/Android/Sdk"
else
  echo "Error: Android SDK not found. Set ANDROID_HOME or ANDROID_SDK_ROOT." >&2
  exit 1
fi

# Auto-detect build-tools and platform if not overridden
if [ -n "${BUILD_TOOLS:-}" ]; then
  BT="$BUILD_TOOLS"
elif [ -d "$SDK/build-tools/36.0.0" ]; then
  BT="$SDK/build-tools/36.0.0"
else
  BT="$(find "$SDK/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
fi

if [ -n "${ANDROID_JAR:-}" ]; then
  PLATFORM_JAR="$ANDROID_JAR"
elif [ -f "$SDK/platforms/android-36/android.jar" ]; then
  PLATFORM_JAR="$SDK/platforms/android-36/android.jar"
else
  PLATFORM_JAR="$(find "$SDK/platforms" -mindepth 2 -maxdepth 2 -name android.jar | sort -V | tail -n 1)"
fi

if [ ! -x "$BT/d8" ] || [ ! -x "$BT/aapt2" ] || [ ! -f "$PLATFORM_JAR" ]; then
  echo "Error: Missing build-tools ($BT) or android.jar ($PLATFORM_JAR)." >&2
  exit 1
fi

# Signing config (override via env vars for release/custom signing)
KEYSTORE="${KEYSTORE:-module.keystore}"
KEY_ALIAS="${KEY_ALIAS:-leicaeditor}"
KS_PASS="${KS_PASS:-android}"
KEY_PASS="${KEY_PASS:-$KS_PASS}"

rm -rf build
mkdir -p build/stubs_classes build/classes build/dex build/res_compiled

javac -source 11 -target 11 -cp "$PLATFORM_JAR" -d build/stubs_classes \
  stubs/de/robv/android/xposed/*.java \
  stubs/de/robv/android/xposed/callbacks/*.java

javac -source 11 -target 11 -cp "$PLATFORM_JAR:build/stubs_classes" -d build/classes \
  src/io/github/inify/mediaeditorunlock/HookEntry.java

"$BT/d8" --min-api 31 --lib "$PLATFORM_JAR" --output build/dex build/classes/io/github/inify/mediaeditorunlock/*.class

"$BT/aapt2" compile --dir res -o build/res_compiled/res.zip
"$BT/aapt2" link \
  -I "$PLATFORM_JAR" \
  --manifest AndroidManifest.xml \
  -A assets \
  -o build/unsigned.apk \
  build/res_compiled/res.zip

(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk

if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -keystore "$KEYSTORE" -alias "$KEY_ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KS_PASS" -keypass "$KEY_PASS" \
    -dname "CN=LeicaEditor, OU=Local, O=Local, L=Local, S=Local, C=US" >/dev/null 2>&1
fi

# --v4-signing-enabled false avoids incremental-fs boot issues under Vector/LSPosed
"$BT/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KS_PASS" \
  --key-pass "pass:$KEY_PASS" \
  --v4-signing-enabled false \
  --out build/leica-editor-unlock.apk \
  build/aligned.apk

"$BT/apksigner" verify build/leica-editor-unlock.apk
ls -lh build/leica-editor-unlock.apk
