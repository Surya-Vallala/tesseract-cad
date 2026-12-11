#!/bin/bash
# GOOGLE PLAY BUNDLE. Same toolchain as build.sh (aapt2, javac, d8), then bundletool packs the Android App Bundle.
# Run inside a staged folder that holds android/ (Play sources + generated manifest), assets/www/ and version.txt
# (build-android-flavors.sh prepares it). Output: out/tesseract-cad-play.aab, UNSIGNED. Sign it with your upload key afterwards.
# Needs: ANDROID_HOME (build-tools 36.0.0, platforms/android-36) and bundletool: BUNDLETOOL_JAR=/path/bundletool-all.jar
# or BUNDLETOOL_CP='/path/to/bundletool/lib/*' (the jar plus its dependencies).
set -euo pipefail
SDK=${ANDROID_HOME:-/usr/local/lib/android/sdk}
BT=$SDK/build-tools/36.0.0
JAR=$SDK/platforms/android-36/android.jar
VNAME=$(sed -n 1p version.txt); VCODE=$(sed -n 2p version.txt)
bundletool() {
  if [ -n "${BUNDLETOOL_JAR:-}" ]; then java -jar "$BUNDLETOOL_JAR" "$@"
  elif [ -n "${BUNDLETOOL_CP:-}" ]; then java -cp "$BUNDLETOOL_CP" com.android.tools.build.bundletool.BundleToolMain "$@"
  else echo "set BUNDLETOOL_JAR or BUNDLETOOL_CP" >&2; exit 2; fi
}
rm -rf build out && mkdir -p build/classes build/dex build/module out
"$BT/aapt2" compile --dir android/res -o build/res.zip
# resources and manifest in the protobuf format that bundles need; assets/www goes in as the module's assets
"$BT/aapt2" link --proto-format -o build/base-proto.apk -I "$JAR" --manifest android/AndroidManifest.xml -A assets build/res.zip \
  --min-sdk-version 26 --target-sdk-version 36 --version-code "$VCODE" --version-name "$VNAME"
javac -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d build/classes $(find android/src -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
# base module layout: manifest/AndroidManifest.xml, dex/classes.dex, resources.pb, res/, assets/
(cd build/module && unzip -q ../base-proto.apk && mkdir manifest dex && mv AndroidManifest.xml manifest/ && cp ../dex/classes.dex dex/ && zip -q -r -X ../base.zip .)
cat > build/BundleConfig.json <<'JSON'
{ "optimizations": { "splitsConfig": { "splitDimension": [ { "value": "LANGUAGE", "negate": true } ] } } }
JSON
# A debuggable APK of the same Play sources (same manifest, assets and code; only android:debuggable differs), signed with a
# throwaway key, so ci/play-emutest.sh can drive the Play build in an emulator over DevTools. It is NOT for distribution.
"$BT/aapt2" link -o build/test-base.apk -I "$JAR" --manifest android/AndroidManifest.xml -A assets build/res.zip \
  --min-sdk-version 26 --target-sdk-version 36 --version-code "$VCODE" --version-name "$VNAME" --debug-mode
cp build/test-base.apk build/test-unaligned.apk && (cd build/dex && zip -q -j ../test-unaligned.apk classes.dex)
"$BT/zipalign" -p -f 4 build/test-unaligned.apk build/test-unsigned.apk
keytool -genkeypair -keystore build/ci-test.p12 -storetype PKCS12 -storepass citest -keypass citest -alias t -keyalg RSA -keysize 2048 -validity 2 -dname CN=ci-test >/dev/null 2>&1
"$BT/apksigner" sign --ks build/ci-test.p12 --ks-pass pass:citest --out out/test-play.apk build/test-unsigned.apk
rm -f out/*.idsig
bundletool build-bundle --modules=build/base.zip --config=build/BundleConfig.json --output=out/tesseract-cad-play.aab
bundletool validate --bundle=out/tesseract-cad-play.aab
unzip -v out/tesseract-cad-play.aab > out/aab-contents.txt
ls -la out
