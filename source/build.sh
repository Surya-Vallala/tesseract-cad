#!/bin/bash
set -e
cd "${TC_SRC:-/home/claude/dwgtest}"
ACI=$(cat aci.txt)
APPV=$(python3 -c "import json;d=json.load(open('app-version.json'));print(json.dumps({k:d[k] for k in ('name','code','date')}))")
# Two flavours of the same source. Lines between "@SIDELOAD-BEGIN" and "@SIDELOAD-END" (Check for updates UI, version
# check, APK downloader) are kept for the web app and the sideload APK (out/tesseract-cad-tools.html, as before) and
# dropped for the Google Play build (out/tesseract-cad-tools-play.html).
JS="src/part2.js src/part3.js src/part4.js src/part5.js src/part6.js src/part7.js src/part8.js"
assemble() { { cat src/part1.html; echo '<script>'; echo "const APP = $APPV; // app version (app-version.json)"; cat $JS | sed "s/ACI_TABLE_PLACEHOLDER/$ACI/"; echo '</script>'; }; }
for f in src/part1.html $JS; do
  [ "$(grep -c '@SIDELOAD-BEGIN' $f)" = "$(grep -c '@SIDELOAD-END' $f)" ] || { echo "unbalanced @SIDELOAD markers in $f" >&2; exit 1; }
done
assemble | sed '/@SIDELOAD-\(BEGIN\|END\)/d' > out/tesseract-cad-tools.html
assemble | sed '/@SIDELOAD-BEGIN/,/@SIDELOAD-END/d' > out/tesseract-cad-tools-play.html
# syntax check of the script
{ echo "const APP = $APPV;"; cat src/part2.js src/part3.js src/part4.js src/part5.js src/part6.js src/part7.js src/part8.js | sed "s/ACI_TABLE_PLACEHOLDER/$ACI/"; } > ${TMPDIR:-/tmp}/app-check.js
node --check ${TMPDIR:-/tmp}/app-check.js && echo "syntax ok"
# the Play script must also be valid on its own
sed -n '/^<script>$/,/^<\/script>$/p' out/tesseract-cad-tools-play.html | sed '1d;$d' > ${TMPDIR:-/tmp}/app-check-play.js
node --check ${TMPDIR:-/tmp}/app-check-play.js && echo "syntax ok (play)"
ls -la out/tesseract-cad-tools.html out/tesseract-cad-tools-play.html
