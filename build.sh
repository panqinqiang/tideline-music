#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
python3 sample.py
sdk="${ANDROID_HOME:?Install Android SDK first}"
bt="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
mkdir -p "$out/classes" "$out/dex" dist
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$jar" -d "$out/classes" src/org/tideline/player/*.java
(cd "$out/classes" && jar cf "$out/classes.jar" .)
"$bt/d8" --min-api 26 --lib "$jar" --output "$out/dex" "$out/classes.jar"
"$bt/aapt2" link -o "$out/base.apk" --manifest AndroidManifest.xml -I "$jar" -A assets
(cd "$out/dex" && zip -q "$out/base.apk" classes.dex)
"$bt/zipalign" -f 4 "$out/base.apk" "$out/aligned.apk"
: "${KEYSTORE:=$HOME/.tideline-player.jks}"
: "${KS_PASS:=tideline-local}"
export KS_PASS
if [[ ! -f "$KEYSTORE" ]]; then
  keytool -genkeypair -alias tideline -keystore "$KEYSTORE" -storepass:env KS_PASS -keypass:env KS_PASS -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=Tideline Music'
fi
"$bt/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --out dist/TidelineMusic.apk "$out/aligned.apk"
"$bt/apksigner" verify --verbose dist/TidelineMusic.apk
