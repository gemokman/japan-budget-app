#!/usr/bin/env bash
# Builds AmmarJapanBudget.apk from ../app using the Android SDK + JDK already on this PC.
# Run from anywhere:  bash android/build-apk.sh
set -euo pipefail
cd "$(dirname "$0")"
SDK="$LOCALAPPDATA/Android/Sdk"; BT="$SDK/build-tools/34.0.0"; JAR="$SDK/platforms/android-34/android.jar"
export JAVA_HOME="$USERPROFILE/.jdks/corretto-19.0.2"; JDK="$JAVA_HOME/bin"; export PATH="$(cygpath -u "$JDK"):$PATH"
OUT=../AmmarJapanBudget.apk

rm -rf build && mkdir -p build/res-c build/gen build/classes build/assets build/res-all/mipmap-xxxhdpi
cp ../app/index.html ../app/manifest.webmanifest ../app/sw.js ../app/icon-192.png ../app/icon-512.png build/assets/
cp -r res/. build/res-all/
cp ../app/icon-192.png build/res-all/mipmap-xxxhdpi/ic_launcher.png
cp icon-fg.png build/res-all/mipmap-xxxhdpi/ic_fg.png

"$BT/aapt2" compile --dir build/res-all -o build/res-c/res.zip
"$BT/aapt2" link -o build/unsigned.apk -I "$JAR" --manifest AndroidManifest.xml -A build/assets \
  --java build/gen build/res-c/res.zip
"$JDK/javac" -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath "$JAR;$BT/core-lambda-stubs.jar" -d build/classes $(find src build/gen -name '*.java')
"$BT/d8.bat" --release --min-api 24 --lib "$JAR" --output build $(find build/classes -name '*.class')
python -I -c "import zipfile,sys;z=zipfile.ZipFile(sys.argv[1],'a');z.write(sys.argv[2],'classes.dex');z.close()" build/unsigned.apk build/classes.dex
"$BT/zipalign.exe" -f -p 4 build/unsigned.apk build/aligned.apk

# Signing key: made once, then reused. KEEP release.keystore + keystore-password.txt — updates must use the same key.
if [ ! -f release.keystore ]; then
  python -I -c "import secrets;print(secrets.token_urlsafe(18))" > keystore-password.txt
  "$JDK/keytool" -genkeypair -keystore release.keystore -alias ammar -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$(cat keystore-password.txt)" -keypass "$(cat keystore-password.txt)" -dname "CN=Ammar Japan Budget"
fi
PATH="$JDK:$PATH" "$BT/apksigner.bat" sign --ks release.keystore --ks-key-alias ammar \
  --ks-pass file:keystore-password.txt --out "$OUT" build/aligned.apk
PATH="$JDK:$PATH" "$BT/apksigner.bat" verify "$OUT" && echo "Built $(cd ..; pwd)/AmmarJapanBudget.apk"
