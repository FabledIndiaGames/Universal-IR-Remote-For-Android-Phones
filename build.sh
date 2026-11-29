#!/bin/bash
# Minimal APK build: javac -> d8 -> aapt2 -> zipalign -> apksigner.
# No Android Studio, no Gradle, no Kotlin compiler.
# Usage: ./build.sh [project-dir]   (default: the folder this script lives in)
set -e
PROJ="${1:-$(cd "$(dirname "$0")" && pwd)}"
cd "$PROJ"

SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT="$(ls -d "$SDK"/build-tools/*/ 2>/dev/null | sort -V | tail -n1)"
AJAR="$(ls "$SDK"/platforms/android-*/android.jar 2>/dev/null | sort -V | tail -n1)"
[ -n "$BT" ] && [ -x "${BT}d8" ] || { echo "ERROR: no build-tools found under $SDK"; exit 1; }
[ -n "$AJAR" ] || { echo "ERROR: no android.jar platform found under $SDK"; exit 1; }
echo "SDK: $SDK"
echo "build-tools: $BT"
echo "android.jar: $AJAR"
[ -f AndroidManifest.xml ] || { echo "ERROR: no AndroidManifest.xml in $PROJ"; exit 1; }

rm -rf obj dex app-unsigned.apk app-aligned.apk
mkdir -p obj dex

javac --release 8 -classpath "$AJAR" -d obj $(find . -name '*.java' -not -path './obj/*')
"$BT/d8" --lib "$AJAR" --min-api 21 --output dex/ $(find obj -name '*.class')
"$BT/aapt2" link -o app-unsigned.apk -I "$AJAR" \
  --manifest AndroidManifest.xml \
  --min-sdk-version 21 --target-sdk-version 34 \
  --version-code 3 --version-name 1.2
(cd dex && zip -0 ../app-unsigned.apk classes.dex)
"$BT/zipalign" -f 4 app-unsigned.apk app-aligned.apk
if [ ! -f key.jks ]; then
  keytool -genkeypair -keystore key.jks -alias key -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass android -keypass android -dname "CN=Universal Remote"
fi
"$BT/apksigner" sign --ks key.jks --ks-pass pass:android --key-pass pass:android \
  --out vetted-ir.apk app-aligned.apk
"$BT/apksigner" verify --print-certs vetted-ir.apk
ls -la "$PROJ/vetted-ir.apk"
