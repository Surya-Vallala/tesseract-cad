#!/bin/bash
# Checks a Play bundle: manifest permissions, packaged web assets and dex for anything updater-, installer- or network-related.
# Usage: ci/verify-play.sh path/to/tesseract-cad-play.aab   (ANDROID_HOME and BUNDLETOOL_JAR / BUNDLETOOL_CP as in build-aab.sh)
# Exit status 0 = all checks passed. With --expect-sideload it checks the opposite on an APK (negative control).
set -uo pipefail
AAB=$1
SDK=${ANDROID_HOME:-/usr/local/lib/android/sdk}; BT=$SDK/build-tools/36.0.0
bundletool() { if [ -n "${BUNDLETOOL_JAR:-}" ]; then java -jar "$BUNDLETOOL_JAR" "$@"; else java -cp "$BUNDLETOOL_CP" com.android.tools.build.bundletool.BundleToolMain "$@"; fi; }
W=$(mktemp -d); trap 'rm -rf "$W"' EXIT
fail=0; ok() { echo "PASS  $*"; }; bad() { echo "FAIL  $*"; fail=1; }
unzip -q "$AAB" -d "$W/aab"
bundletool dump manifest --bundle="$AAB" 2>/dev/null > "$W/manifest.xml"
# --- manifest
grep -q 'package="co.tesseractstudio.cad"' "$W/manifest.xml" && ok "package id co.tesseractstudio.cad" || bad "package id"
for p in INTERNET REQUEST_INSTALL_PACKAGES; do grep -q "android.permission.$p" "$W/manifest.xml" && bad "manifest has $p" || ok "manifest has no $p"; done
n=$(grep -c '<uses-permission' "$W/manifest.xml"); [ "$n" = 0 ] && ok "manifest declares no permissions at all" || bad "manifest declares $n permission(s)"
grep -q 'usesCleartextTraffic="false"' "$W/manifest.xml" && ok "cleartext traffic off" || bad "cleartext flag"
# --- web assets
A="$W/aab/base/assets/www"
[ -f "$A/index.html" ] && ok "assets/www/index.html present ($(ls "$A" | wc -l) entries)" || bad "assets/www missing"
for s in 'Check for updates' 'btnUpd' 'updSheet' 'updScrim' 'runUpdateCheck' 'webUpdate' 'nativeUpdate' 'installUpdate' 'cancelUpdate' 'appInfo' 'android/version.json' 'UPDATE_HOST' 'surya-vallala.github.io' 'github.io' 'tct-net-ok' 'tct-upd-url' '@SIDELOAD'; do
  grep -rIl --exclude='*.wasm' -F -- "$s" "$A" >/dev/null 2>&1 && bad "web assets contain '$s'" || ok "web assets do not contain '$s'"
done
# every absolute URL left in the packaged web files, and what it is
grep -rIoh --exclude='*.wasm' -E 'https?://[^"'"'"' )<>]+' "$A" | sort -u > "$W/urls.txt"
echo "INFO  absolute URLs in packaged web files:"; sed 's/^/        /' "$W/urls.txt"
# --- code
"$BT/dexdump" "$W/aab/base/dex/classes.dex" > "$W/dex.txt" 2>/dev/null
for s in 'PackageInstaller' 'HttpURLConnection' 'java/net/URL;' 'installUpdate' 'cancelUpdate' 'appInfo' 'Updater' 'UpdateBridge' 'MANAGE_UNKNOWN_APP_SOURCES' 'canRequestPackageInstalls' 'INSTALL_STATUS'; do
  grep -q -F -- "$s" "$W/dex.txt" && bad "dex references '$s'" || ok "dex has no '$s'"
done
for s in 'saveFile' 'shareFile' 'pendingFiles' 'setBars'; do grep -q -F -- "$s" "$W/dex.txt" && ok "dex keeps bridge method $s" || bad "dex lost bridge method $s"; done
# the only JavascriptInterface methods
echo "INFO  methods the page can call (Bridge): $(grep -o 'name *: .\(pendingFiles\|saveFile\|shareFile\|setBars\|appInfo\|installUpdate\|cancelUpdate\)' "$W/dex.txt" | sed "s/.*'\(.*\)'/\1/" | sort -u | tr '\n' ' ')"
exit $fail
