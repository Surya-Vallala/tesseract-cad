#!/bin/bash
# Builds the Android flavours of Tesseract CAD Tools from this repository checkout (no /home/claude paths):
#   sideload  the APK Tesseract Studio publishes itself: has Check for updates, INTERNET, REQUEST_INSTALL_PACKAGES
#             -> build-android/sideload/out/release-unsigned.apk  (sign with the release key as before; test.apk = throwaway key)
#   play      the Google Play build: no updater, no INTERNET, no REQUEST_INSTALL_PACKAGES
#             -> build-android/play/out/tesseract-cad-play.aab    (UNSIGNED; sign with your Play upload key)
# Usage: ANDROID_HOME=... BUNDLETOOL_JAR=... ./build-android-flavors.sh [sideload|play|all]
# The web app bundled in both is built from src/ here; the DWG engine (cad-worker.js, libredwg-web.wasm), logos and fonts are
# the committed build outputs in the repository root (the same files the website serves).
set -euo pipefail
WHAT=${1:-all}
SRC=$(cd "$(dirname "$0")" && pwd); REPO=$(dirname "$SRC")
OUT=${OUT:-$REPO/build-android}
export ANDROID_HOME=${ANDROID_HOME:-/usr/local/lib/android/sdk}
rm -rf "$OUT/web" && mkdir -p "$OUT/web/out"
# 1. the web app, both flavours (build.sh reads aci.txt, app-version.json and src/ from TC_SRC and writes out/)
for f in aci.txt app-version.json src; do ln -s "$SRC/$f" "$OUT/web/$f"; done
TC_SRC="$OUT/web" "$SRC/build.sh" >/dev/null
VNAME=$(python3 -c "import json;print(json.load(open('$SRC/app-version.json'))['name'])")
VCODE=$(python3 -c "import json;print(json.load(open('$SRC/app-version.json'))['code'])")

stage() { # stage <flavor> <web html>
  local D="$OUT/$1/stage" W="$OUT/$1/stage/assets/www"
  rm -rf "$OUT/$1" && mkdir -p "$W/fonts"
  cp -r "$SRC/android" "$D/android"; rm -rf "$D/android/play"
  {
    cat <<'HEAD'
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="theme-color" content="#161618">
<style>body{margin:0}[hidden]{display:none!important}</style>
</head>
<body>
HEAD
    cat "$2"; echo '</body>'; echo '</html>'
  } > "$W/index.html"
  cp "$REPO/cad-worker.js" "$REPO/libredwg-web.wasm" "$REPO/logo-ink-dark.png" "$REPO/logo-ink-light.png" "$REPO/tc-mark.webp" "$W/"
  cp "$REPO"/fonts/*.woff2 "$REPO"/fonts/fonts.css "$REPO"/fonts/LICENSE-* "$W/fonts/"
  printf '%s\n%s\n' "$VNAME" "$VCODE" > "$D/version.txt"
  mkdir -p "$D/ci" && cp "$SRC"/android-ci/ci/*.sh "$D/ci/"
}

if [ "$WHAT" = sideload ] || [ "$WHAT" = all ]; then
  stage sideload "$OUT/web/out/tesseract-cad-tools.html"
  # the sideload manifest is the committed one, with only the @SIDELOAD marker comments dropped
  (cd "$OUT/sideload/stage" && sed -i '/@SIDELOAD-\(BEGIN\|END\)/d' android/AndroidManifest.xml && bash ci/build.sh >../build.log 2>&1 && mkdir -p ../out && cp out/release-unsigned.apk out/test.apk ../out/)
  echo "sideload: $OUT/sideload/out/release-unsigned.apk"
fi
if [ "$WHAT" = play ] || [ "$WHAT" = all ]; then
  stage play "$OUT/web/out/tesseract-cad-tools-play.html"
  P="$OUT/play/stage"
  # GPL-3.0 text and third-party notices travel inside the Play package (the sideload APK's assets are left as published)
  mkdir -p "$P/assets/www/licenses" && cp "$REPO/LICENSE" "$P/assets/www/licenses/LICENSE-GPL-3.0.txt" && cp "$SRC/legal/THIRD-PARTY-NOTICES.txt" "$P/assets/www/licenses/NOTICES.txt"
  cp "$SRC/legal/libredwg-0.13.3/COPYING" "$P/assets/www/licenses/LibreDWG-COPYING.txt" && cp "$SRC/legal/libredwg-0.13.3/AUTHORS" "$P/assets/www/licenses/LibreDWG-AUTHORS.txt"
  rm -f "$P/android/src/co/tesseractstudio/cad/Updater.java" "$P/android/src/co/tesseractstudio/cad/UpdateBridge.java"
  cp "$SRC/android/play/src/co/tesseractstudio/cad/Flavor.java" "$P/android/src/co/tesseractstudio/cad/Flavor.java"
  # Play manifest: everything between @SIDELOAD-BEGIN and @SIDELOAD-END (INTERNET, REQUEST_INSTALL_PACKAGES) is removed
  sed -i '/@SIDELOAD-BEGIN/,/@SIDELOAD-END/d' "$P/android/AndroidManifest.xml"
  (cd "$P" && bash ci/build-aab.sh >../build.log 2>&1 && mkdir -p ../out && cp out/tesseract-cad-play.aab out/aab-contents.txt out/test-play.apk ../out/)
  echo "play: $OUT/play/out/tesseract-cad-play.aab (unsigned)"
fi
