#!/bin/bash
# Build MUSE MULTY APK with JDK 17 + Android SDK build-tools 34 / platform 34.
set -euo pipefail
APP="$(cd "$(dirname "$0")" && pwd)"
: "${JAVA_HOME:?Set JAVA_HOME to a JDK 17 installation}"
: "${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK}"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJAR="$ANDROID_HOME/platforms/android-34/android.jar"
B="$APP/build"
OUT="$APP/dist"
KEYSTORE="${KEYSTORE:-$APP/debug.keystore}"
rm -rf "$B"; mkdir -p "$B/compiled" "$B/classes" "$B/dex" "$B/gen" "$OUT"
"$BT/aapt2" compile --dir "$APP/res" -o "$B/compiled/res.zip"
"$BT/aapt2" link -o "$B/base.apk" -I "$AJAR" --manifest "$APP/AndroidManifest.xml" \
  --java "$B/gen" --min-sdk-version 24 --target-sdk-version 34 "$B/compiled/res.zip"
"$JAVA_HOME/bin/javac" -source 8 -target 8 -classpath "$AJAR" -encoding UTF-8 \
  -d "$B/classes" $(find "$APP/src" -name '*.java')
"$BT/d8" --lib "$AJAR" --min-api 24 --output "$B/dex" $(find "$B/classes" -name '*.class')
cp "$B/base.apk" "$B/unsigned.apk"
(cd "$B/dex" && zip -q "$B/unsigned.apk" classes.dex)
"$BT/zipalign" -f 4 "$B/unsigned.apk" "$B/aligned.apk"
if [ ! -f "$KEYSTORE" ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEYSTORE" -storepass android \
    -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=MUSE MULTY,C=ID" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --out "$OUT/muse-multy.apk" "$B/aligned.apk"
echo "BUILD OK: $OUT/muse-multy.apk"
