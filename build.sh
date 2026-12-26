#!/bin/bash
# Builds a real, installable APK without Gradle: aapt2, javac, d8, zipalign, apksigner.
# Point these at your own Android SDK / JDK if they live somewhere else:
#   ANDROID_SDK_ROOT=/path/to/sdk JAVA_HOME=/path/to/jdk ./build.sh
set -e
SDK=${ANDROID_SDK_ROOT:-/workspace/toolchain/sdk}
BT=$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)
AJ=$(ls "$SDK"/platforms/*/android.jar | sort -V | tail -1)
if [ -z "$JAVA_HOME" ]; then
  JAVA_HOME=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
fi
export JAVA_HOME
export PATH=$JAVA_HOME/bin:$PATH
cd "$(dirname "$0")"
rm -rf build && mkdir -p build/gen build/classes build/dex

# the manifest in the repo has no package attribute (Gradle supplies the namespace);
# the aapt2 path needs it spelled out, so inject it into the copy only
sed 's|<manifest xmlns:android="http://schemas.android.com/apk/res/android">|<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.ozzo.pixelcat">|' \
    app/src/main/AndroidManifest.xml > build/AndroidManifest.xml

"$BT"/aapt2 compile --dir app/src/main/res -o build/res.zip
"$BT"/aapt2 link -o build/base.apk -I "$AJ" --manifest build/AndroidManifest.xml -R build/res.zip \
    --java build/gen --min-sdk-version 24 --target-sdk-version 36 \
    --version-code 7 --version-name 1.6 --auto-add-overlay
javac -encoding UTF-8 --release 17 -classpath "$AJ" -nowarn \
    -d build/classes build/gen/com/ozzo/pixelcat/R.java app/src/main/java/com/ozzo/pixelcat/*.java
"$BT"/d8 --min-api 24 --lib "$AJ" --output build/dex $(find build/classes -name '*.class')
cd build && cp base.apk unaligned.apk && zip -q -j unaligned.apk dex/classes.dex && cd ..
"$BT"/zipalign -f -p 4 build/unaligned.apk build/aligned.apk
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -alias androiddebugkey -storepass android \
    -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi
"$BT"/apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
    --ks-key-alias androiddebugkey --out build/batata-1.6.apk build/aligned.apk
"$BT"/apksigner verify --print-certs build/batata-1.6.apk | head -4
"$BT"/aapt2 dump badging build/batata-1.6.apk | head -6
ls -la build/batata-1.6.apk
