#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export LANG=C.UTF-8
export LC_ALL=C.UTF-8

ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/lib/android-sdk}}"
ANDROID_JAR="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-23/android.jar}"
DX="${DX:-$ANDROID_HOME/build-tools/debian/dx}"
OUT_DIR="$(cd ../.. && pwd)/release-assets"
OUT_APK="$OUT_DIR/未発表原稿小説読書ビューワー_Android版_v1.4.1_20261224.apk"

for required in "$ANDROID_JAR" "$DX" assets/index.html assets/lib/xlsx.full.min.js assets/lib/mammoth.browser.min.js assets/lib/pdf.min.mjs assets/lib/pdf.worker.min.mjs signing/novelviewer-release.jks signing/keystore-password.txt; do
  if [ ! -f "$required" ]; then echo "Missing required file: $required" >&2; exit 1; fi
done

rm -rf build/classes build/unsigned.apk build/aligned.apk
mkdir -p build/classes "$OUT_DIR"

aapt package -f -M AndroidManifest.xml -S res -A assets -I "$ANDROID_JAR" -F build/unsigned.apk
javac --release 8 -encoding UTF-8 -classpath "$ANDROID_JAR" -d build/classes src/jp/nyanzou/novelviewer/MainActivity.java
"$DX" --dex --output=build/classes.dex build/classes
(cd build && aapt add unsigned.apk classes.dex >/dev/null)
zipalign -f -p 4 build/unsigned.apk build/aligned.apk
apksigner sign --v4-signing-enabled false --ks signing/novelviewer-release.jks --ks-key-alias novelviewer --ks-pass file:signing/keystore-password.txt --key-pass file:signing/keystore-password.txt --out "$OUT_APK" build/aligned.apk
apksigner verify --verbose --print-certs "$OUT_APK"
zipalign -c -p 4 "$OUT_APK"
aapt dump badging "$OUT_APK"
ls -l "$OUT_APK"
md5sum "$OUT_APK"
sha256sum "$OUT_APK"
