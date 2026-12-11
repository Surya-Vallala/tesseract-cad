# Tesseract CAD Tools: Google Play preparation, handoff

Date: 2026-12-11 · Repo: Surya-Vallala/tesseract-cad · **Branch: `play-store-build`** (off `main` at 0e81609, v20.2) · Local only: nothing pushed, merged, published or submitted.

## Summary

* A separate Play build now exists. It has no update UI, no update check, no APK downloader/installer, no `installUpdate`/`cancelUpdate`/`appInfo` bridge methods, **no `REQUEST_INSTALL_PACKAGES` and no `INTERNET`**. Package ID stays `co.tesseractstudio.cad`.
* The sideload build is still produced by the unchanged `android-ci/ci/build.sh` and still contains the updater, `INTERNET` and `REQUEST_INSTALL_PACKAGES`.
* An **unsigned** `.aab` builds and passes `bundletool validate` and my static checks.
* **Update, 2026-12-11 15:49 IST: Surya tested on his own phone and reported all checklist items working** (airplane mode; picker and Open with for DXF and DWG; layouts; measure; draw and undo; Recent; PDF/DXF export and share; no update button). That was a side-by-side test APK (`co.tesseractstudio.cad.playtest`, throwaway key) built from the same Play code, not the exact .aab, and it is a report, not something I observed; the network-traffic proof and the Play-installed .aab are still open. Earlier status: **my own on-device testing was NOT completed.** The only Android I could run was a software-emulated x86 emulator, and the WebView crashed on it (details below). Treat every runtime claim as unverified until you run the checklist at the end on a real phone.
* Signing and versioning were **not changed**. Decisions needed from you are in `SIGNING-AND-VERSIONING.md` (summary below).

## Branch and changed files

Modified: `source/src/part1.html`, `source/src/part8.js`, `source/build.sh`, `source/android/AndroidManifest.xml`, `source/android/src/co/tesseractstudio/cad/MainActivity.java`.
New: `.gitignore`, `source/android/src/co/tesseractstudio/cad/{Flavor,Updater,UpdateBridge}.java` (sideload only), `source/android/play/src/co/tesseractstudio/cad/Flavor.java` (Play overlay), `source/build-android-flavors.sh`, `source/android-ci/ci/build-aab.sh`, `source/android-ci/ci/verify-play.sh`, `source/legal/THIRD-PARTY-NOTICES.txt`, and `source/play-store/{BUILD,SIGNING-AND-VERSIONING,LICENSING-REVIEW,LISTING,PRIVACY-POLICY-DRAFT,DATA-SAFETY-DRAFT,HANDOFF}.md`.
Not touched: top-level `android/`, `docs`/GitHub Pages files, the published APK, `publish-android.sh`, `sign-apk.py`, any key or key document.

How the split works: lines between `@SIDELOAD-BEGIN` / `@SIDELOAD-END` markers (web files and manifest) are deleted for Play; the Java updater lives in two sideload-only classes, and the Play flavour replaces a small `Flavor` class and leaves them out. Details: `BUILD.md`.

## Build and validate commands

```
cd source
export ANDROID_HOME=/path/to/android-sdk                 # build-tools 36.0.0, platforms;android-36
export BUNDLETOOL_JAR=/path/to/bundletool-all-1.18.3.jar # or BUNDLETOOL_CP='/path/to/lib/*'
./build-android-flavors.sh play        # -> ../build-android/play/out/tesseract-cad-play.aab (UNSIGNED)
./build-android-flavors.sh sideload    # -> ../build-android/sideload/out/release-unsigned.apk (sign as before)
java -jar $BUNDLETOOL_JAR validate --bundle=../build-android/play/out/tesseract-cad-play.aab
android-ci/ci/verify-play.sh ../build-android/play/out/tesseract-cad-play.aab
```
Full explanation, including why bundletool on the existing pipeline is smaller than a Gradle module, is in `BUILD.md`. Note: in the build sandbox `verify-play.sh` prints its own FAIL/OK lines; read those, because its exit status is unreliable when piped.

## Bundle and signing status

* Bundle: `build-android/play/out/tesseract-cad-play.aab`, 2,824,629 bytes, sha256 `d218a452872bee85f26723fe3429656176340a402e818cb392d3cdf299a8d691` (build output, git-ignored; rebuild with the commands above).
* **Unsigned** (confirmed: no signature entries). Play needs it signed with an upload key or Play App Signing; nothing was signed, and no key, password or key document was opened or used.
* Manifest (`bundletool dump manifest`): package `co.tesseractstudio.cad`, versionCode 2002, versionName 20.2, minSdk 26, targetSdk 36, **no permissions**.
* A universal APK generated from the bundle with a throwaway key: about 2.78 MB; confirmed no permissions.

## Verification actually done (static)

* Sideload APK: builds through the unchanged CI script, including with the raw manifest that contains the marker comments; contains `INTERNET`, `REQUEST_INSTALL_PACKAGES`, `UpdateBridge`, `installUpdate`, `cancelUpdate`, `appInfo` and the update UI (as intended). Its packaged web files are byte-identical to the published 20.2 APK except `index.html`, which differs only by the intended edits (CSS comment, button markup layout, relocated version helper).
* Play bundle, `verify-play.sh`: 0 FAIL. Packaged web files contain none of: "Check for updates", `btnUpd`, `updSheet`, `android/version.json`, `github.io`, `@SIDELOAD`. The dex has no `PackageInstaller`, `HttpURLConnection`, `java.net.URL`, `installUpdate`, `cancelUpdate`, `appInfo`, `Updater`, `UpdateBridge`, `canRequestPackageInstalls`. The bridge keeps `pendingFiles`, `saveFile`, `shareFile`, `setBars`. Remaining absolute URLs in the web files are licence/namespace comments only (OFL, w3.org, a Jost font comment, a placeholder host for the app's own `appassets` address).
* Network: any request to a non-app address is answered with an empty 403 in the Play flavour (so even page script could not reach out), and there is no INTERNET permission, so Android would block it anyway.
* Licences: the bundle carries `licenses/LICENSE-GPL-3.0.txt` and `licenses/NOTICES.txt`.

## Tests actually run on Android: what happened

Setup: Android emulator (API 34 "ATD" and, earlier, Google APIs images) in software mode, because the sandbox has no hardware virtualisation. Result:

* Installed the Play test build (debuggable, throwaway key, permissions: none) and launched it. The app process ran for roughly a minute; Android reported **no runtime or install permissions**.
* Then the WebView's renderer process crashed (`Renderer process … crash detected (code 5)`), which takes the app down (`SIGTRAP`). This repeated on every launch. The emulator itself was also unstable (system services restarting, Google fonts provider timing out).
* Control: the sideload test build built from the unchanged pipeline also did not stay alive on this emulator. That points at the emulator (old WebView 113, software CPU), not my change, but I did not prove it, because I could not get any build to run long enough to attach the debugger.
* I did not finish a single functional test: no file-picker open, "Open with", layout switching, measuring, edit/undo, recent reopen, PDF/DXF export, and no offline or network-traffic runtime check. **None of these has been verified on Android.**

Test files prepared (kept outside the repo, not committed): `synthetic-room.dxf` (a made-up 10 m × 6 m room) and three LibreDWG upstream test DWGs (`sample_2000.dwg`, `example_2018.dwg`, `sample_2018.dwg`). The upstream DWGs are not synthetic in the sense you meant and not client drawings. Building a DWG writer (LibreDWG's `dxf2dwg`) was blocked by the environment's safety check and I did not work around it; the bundled web library can read DWG but cannot write it. If you want a made-for-purpose synthetic DWG, supply one or tell me to proceed another way.

Could not test: everything in the paragraph above, plus real-phone behaviour, tablets, Android versions other than 14, back-button behaviour, share targets, and Play's own install flow (internal testing).

## Licensing update (second pass, 16:00 IST)
Added an in-app "Licences and source code" screen, shipped LibreDWG's COPYING/AUTHORS in the bundle, confirmed "GPL v3 or later" from the LibreDWG 0.13.3 headers, and wrote `source/legal/WASM-PROVENANCE.md`. Still open: the exact source of the `_dirty` wasm, and the legal review. See the status table at the end of `LICENSING-REVIEW.md`. New bundle sha256 `069f555dad95494429892f213fa09fbe7e1909b4ace8cd6ccd056d5d9fa6b966` (supersedes the one above).

## Licensing: needs your attention (details in `LICENSING-REVIEW.md`)

1. The app is GPL-3.0 and ships LibreDWG. The bundle includes the licence text and notices, and the listing's last paragraph carries the source URL (GPLv3 §6(d)). The app has **no in-app link** to licences yet; I recommend adding an About row.
2. The shipped WASM was built from LibreDWG 0.13.3 with a "dirty" build string, so the exact patched source for that binary is not confirmed in the repository. Commit the patches or the build recipe before release.
3. Check whether the licence is "GPL-3.0" or "or later", and that the memory patch to libredwg-web is published.
4. Get a licensing review for GPLv3 against Google's Developer Distribution Agreement and the Autodesk "DWG" trademark wording before launch.

## Signing and versioning: decisions for you (do not change anything until you decide)

Existing sideload users can upgrade over the current app **only if** a new build has the same package ID, the same signing key and a higher versionCode. Play will not install over a sideloaded app signed with a different key; users would have to uninstall (losing local data) or stay on the sideload channel.
Decisions: (1) reuse your release key as the Play App Signing key (uploaded via Google's PEPK tool; chosen when the app is created in Play Console, so decide first), or let Google generate one (cleaner key custody, but Play-installed and sideloaded copies can't update each other); (2) a single shared versionCode sequence for both channels; (3) a separate upload key; (4) account type: a personal account created after 13 Nov 2023 needs a closed test with 12 testers for 14 days before production. Also: a copy of the release key sits in a project document, which is a hygiene risk; I did not open it. Full text: `SIGNING-AND-VERSIONING.md`.

## Remaining blockers before submission

1. Run the on-device checklist below on a real phone (or a hardware-accelerated emulator).
2. Decide signing, versioning and account questions above; create the Play app and signing.
3. Licensing items 1–4 above.
4. Exports from the logo kit: 512×512 32-bit PNG store icon **with alpha** (the repo's `icon-512.png` has no alpha); 1024×500 feature graphic without alpha (not in the kit yet); alt text; screenshots (taken from the tested build). See `LISTING.md`.
5. Publish the privacy policy at a URL you control after filling the bracketed items, and submit Data safety yourself (draft: "no data collected or shared").
6. Target API: Play requires API 36 for new apps from 31 Aug 2026; the build already targets 36.

## On-device checklist for a real phone (about 15 minutes)

1. Install a debug-signed APK made from the bundle, or upload the bundle to Internal testing once signed.
2. Settings → Apps → Tesseract CAD Tools → Permissions shows none; turn on airplane mode.
3. Open the synthetic DXF via the picker, then again with "Open with" from Files; open a DWG; check the layout tabs; measure the 10.00 m wall and the area; draw a line, undo it; go home and reopen from Recent.
4. Export PDF and DXF; share one to another app.
5. Confirm there is no "Check for updates" button on the home screen and no GitHub traffic (for example with a firewall app or `adb shell` network stats).

*No credentials, signing material or client drawings are included in this document or the branch.*
