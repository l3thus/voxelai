#!/usr/bin/env bash
set -euo pipefail
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK required}}"
tools="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
mkdir -p build/classes build/dex
javac -encoding UTF-8 -source 17 -target 17 -cp "$jar" -d build/classes android/Main.java
"$tools/d8" --min-api 28 --lib "$jar" --output build/dex build/classes/tr/voxel/mobile/*.class
"$tools/aapt2" compile --dir android/res -o build/res.zip
"$tools/aapt2" link build/res.zip -I "$jar" --manifest android/AndroidManifest.xml -A web -o build/app.zip
(cd build/dex && zip -q -u ../app.zip classes.dex)
"$tools/zipalign" -f 4 build/app.zip build/aligned.apk
if [ ! -e build/test.jks ]; then
  keytool -genkeypair -keystore build/test.jks -alias voxel -keyalg RSA -keysize 3072 -validity 3650 -dname 'CN=Voxel Test' -storepass android -keypass android
fi
"$tools/apksigner" sign --ks build/test.jks --ks-pass pass:android --out build/Voxel.apk build/aligned.apk
"$tools/apksigner" verify --verbose build/Voxel.apk
