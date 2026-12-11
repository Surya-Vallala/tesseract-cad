# Google Play build: how to build and validate

Status: unsigned Android App Bundle. Nothing here signs, uploads or publishes anything.

## What is a "Play build"

One source tree, two flavours:

| | sideload (existing) | play (new) |
|---|---|---|
| Output | `release-unsigned.apk` (you sign it with the release key, as before) | `tesseract-cad-play.aab` (unsigned) |
| Check for updates button, version check, APK downloader/installer | yes | **removed** |
| JavaScript bridge (`window.TCNative`) | file, share, save, window bars **and** `installUpdate`, `cancelUpdate`, `appInfo` | file, share, save, window bars only |
| `INTERNET` | yes | **no** |
| `REQUEST_INSTALL_PACKAGES` | yes | **no** |
| Any other permission | none | none |
| Package ID | `co.tesseractstudio.cad` | `co.tesseractstudio.cad` |
| `versionName` / `versionCode` | from `app-version.json` (20.2 / 2002) | same file, unchanged |

How the split works (nothing is switched at run time; the Play files simply do not contain the code):

* Web app: lines between `@SIDELOAD-BEGIN` and `@SIDELOAD-END` in `src/part1.html` and `src/part8.js` are dropped by `build.sh`
  for `out/tesseract-cad-tools-play.html`. For the web app and the sideload APK those lines are kept (only the marker lines are removed).
* Android: `android/src/.../Flavor.java`, `Updater.java` and `UpdateBridge.java` are the sideload flavour. The Play build
  deletes `Updater.java` and `UpdateBridge.java`, and replaces `Flavor.java` with `android/play/src/.../Flavor.java`.
  `MainActivity` only talks to `Flavor`, so the Play build fails to compile if anything still reaches for the updater.
* Manifest: the two permissions sit between `@SIDELOAD-BEGIN` / `@SIDELOAD-END` comments in `android/AndroidManifest.xml`;
  the Play build deletes that block. In the Play build the WebView also answers any non-app address with an empty 403.
* The sideload pipeline (`build-android.sh` → `ci/build.sh` → `sign-apk.py` → `publish-android.sh`) is unchanged.

## Tools (tested versions)

* JDK 17 or newer (tested with 21), `python3`, `node` 22, `zip`, `unzip`
* Android SDK: `build-tools;36.0.0` and `platforms;android-36`
* bundletool 1.18.3. Easiest: `bundletool-all-1.18.3.jar` from <https://github.com/google/bundletool/releases>.
  (In the sandbox where this was written GitHub downloads were blocked, so bundletool 1.18.3 and its dependencies were resolved
  from Google Maven instead, and run as `BUNDLETOOL_CP='<dir>/*'`. Same code; with that variant the commands below need
  `--aapt2=$ANDROID_HOME/build-tools/36.0.0/aapt2` when you use `build-apks`.)

## Build

```bash
cd source
export ANDROID_HOME=/path/to/android-sdk
export BUNDLETOOL_JAR=/path/to/bundletool-all-1.18.3.jar      # or BUNDLETOOL_CP='/path/to/lib/*'

./build-android-flavors.sh play        # -> ../build-android/play/out/tesseract-cad-play.aab   (UNSIGNED)
./build-android-flavors.sh sideload    # -> ../build-android/sideload/out/release-unsigned.apk (sign as before)
./build-android-flavors.sh all         # both
```

`build-android/` is git-ignored. Each run starts clean. The script uses repository-relative paths (no `/home/claude/...`).
It builds the web app from `src/`, and takes the DWG engine (`cad-worker.js`, `libredwg-web.wasm`), logos and fonts from the
committed files in the repository root (the same files the website serves; the published 20.2 APK carries byte-identical copies).
The Play package also carries `assets/www/licenses/` (GPL-3.0 text and `NOTICES.txt`, see `LICENSING-REVIEW.md`).

Also produced for testing only: `play/out/test-play.apk` (same Play sources and manifest, `android:debuggable`, throwaway key).

## Validate

```bash
# 1. Structure, then manifest and packaged-asset checks (exit status 0 = every check passed)
java -jar $BUNDLETOOL_JAR validate --bundle=../build-android/play/out/tesseract-cad-play.aab
android-ci/ci/verify-play.sh ../build-android/play/out/tesseract-cad-play.aab
java -jar $BUNDLETOOL_JAR dump manifest --bundle=../build-android/play/out/tesseract-cad-play.aab

# 2. Prove the bundle installs: make a device-ready APK set with a THROWAWAY key (never your release or upload key)
keytool -genkeypair -keystore /tmp/throwaway.p12 -storetype PKCS12 -storepass test1234 -keypass test1234 \
        -alias t -keyalg RSA -keysize 2048 -validity 2 -dname CN=throwaway-test
java -jar $BUNDLETOOL_JAR build-apks --bundle=../build-android/play/out/tesseract-cad-play.aab --output=/tmp/play.apks \
     --mode=universal --ks=/tmp/throwaway.p12 --ks-pass=pass:test1234 --ks-key-alias=t --key-pass=pass:test1234
java -jar $BUNDLETOOL_JAR get-size total --apks=/tmp/play.apks
```

`verify-play.sh` checks that the manifest has the right package ID and **no** permissions, that the packaged web files contain none
of the update/GitHub strings, that the dex has no `PackageInstaller`, `HttpURLConnection`, `java.net.URL`, `installUpdate`,
`cancelUpdate`, `appInfo` or `Updater`, and that the bridge still has `pendingFiles`, `saveFile`, `shareFile` and `setBars`.

## Sign (not done here)

Play only accepts a signed bundle. The unsigned `.aab` has no signature (`jarsigner -verify` says "no manifest").
After you have decided the signing setup (see `SIGNING-AND-VERSIONING.md`), with **your upload key**:

```bash
jarsigner -keystore /path/to/upload-keystore.jks -sigalg SHA256withRSA -digestalg SHA-256 \
          ../build-android/play/out/tesseract-cad-play.aab <upload-key-alias>
jarsigner -verify -certs ../build-android/play/out/tesseract-cad-play.aab | head
```

Then upload in Play Console (internal testing first). Nothing in this repository stores or reads key material.

## Why not Gradle

The app is ~30 KB of Java, no libraries, no native code, no resources beyond icons. The existing aapt2 → javac → d8 pipeline already
produces everything an app bundle needs; bundletool only adds the packing step (`aapt2 link --proto-format`, module layout,
`bundletool build-bundle`). A Gradle module would add the Android Gradle Plugin, a wrapper, version catalogs and a second build
definition to keep in step with the sideload pipeline, for no gain here. Revisit Gradle only if you add Kotlin/AndroidX libraries,
native code, instrumented tests or feature modules.
