# Signing and versioning for Google Play: what to decide first

Status: **nothing was changed.** No keystore, key backup, project doc or secret was opened, copied or used while preparing the
Play build. `app-version.json` is untouched (20.2, code 2002). The `.aab` is unsigned.

## The one rule that decides everything

Android only installs an update over an installed app when **the package ID is the same, the versionCode is higher, and the
signing certificate is the same.** The sideload APKs are signed with the Tesseract Studio release key. Google Play, with
Play App Signing (mandatory for new apps), re-signs what it delivers with the *app signing key*, which is chosen once, when the
app is first created in Play Console.

Because the Play package ID stays `co.tesseractstudio.cad`, a phone can only have one copy, and which key signed it matters.

## How existing sideload users can move to Play without reinstalling

Only if Play delivers the app signed with **the same certificate** as their installed APK (Option A below), and the Play build's
versionCode is higher than what they have (2002 or newer sideload release). Then Android treats the Play copy as an in-place
update: the app's private data (recent files list, saved edited copies, preferences) stays. Whether the Play Store app itself
shows an "Update" button to a copy that was installed from outside Play depends on Play's installer rules; confirm that in the
closed test with a phone that has the sideload APK, before promising it to users. Installing the Play listing over the top should
work either way if the certificates match.

If the certificates differ (Option B), Android refuses with "App not installed / signatures do not match". The user has to
uninstall the sideload app first, which erases its private storage. They should save their edited drawings out first. The
reverse also holds: a phone with the Play copy cannot take a sideload APK update.

## Options

**A. Use the existing release key as the Play app signing key.** In Play Console (Setup, App integrity, App signing) choose to
provide your own key. The key is exported and encrypted with Google's PEPK tool and uploaded; Google's page says an existing RSA
key of at least 2048 bits can be used, and the release key is RSA 4096. Play then re-signs with that key, so Play and sideload
installs share a signature, and users can move either way.
* Gain: sideload users keep their data; one signature across both channels.
* Cost: the private key leaves your sole custody (Google holds it, encrypted at rest). Sideload and Play are then tied to one
  key; if it is ever compromised, both channels are affected (Play offers a key upgrade process, sideload does not).
* Do it **before the first upload**: for a new app this choice is made at creation.
* You would still create a separate **upload key** (a new key, used only to sign bundles you upload). Do not reuse the release key as
  the upload key.
* Hygiene note: the build notes say a backup of the release key lives in a project document. Consider moving it out of any
  shared/project storage into an offline password manager or hardware-backed store, whichever option you choose. I did not open that file.

**B. Let Google generate the app signing key (default).** Simplest and safest for Play. Play and sideload then have different
signatures and cannot update each other. Existing sideload users stay on the sideload channel (its Check for updates keeps
working for them) or uninstall and reinstall from Play. New users pick one channel. Needs a clear message on the download page
("Play version and APK version cannot be installed over each other").

**C. Change the Play package ID** (e.g. a suffix) so both can coexist on one phone. You asked to keep `co.tesseractstudio.cad`, so
this is only listed for completeness. It cannot be undone after publishing.

## Versioning decisions

1. **One versionCode sequence for both channels** (recommended): keep `app-version.json` as the single source. The sideload updater
   offers an update when the server's `code` is greater than the installed `APP.code`; Play needs each upload to be higher than the
   previous one. A single increasing number satisfies both. Current code 2002 is already published as the sideload 20.2 APK; the
   first Play upload may reuse 2002, but the next release of either channel must be 2003 or higher.
2. Whether a Play-only hotfix may use a code that the sideload channel then skips (harmless: sideload only needs a larger number).
3. `versionName` can stay shared (20.2). Play shows it to users.
4. The Play build currently reads the same file, so no code change was needed; nothing about versioning was altered.

## Other decisions that affect upload

* **Developer account type.** Personal accounts created after 13 Nov 2023 must run a closed test with at least 12 opted-in
  testers for 14 continuous days before applying for production access. Organisation accounts are exempt. Which do you have?
* **Target API:** the app targets 36, which meets Play's current requirement that new apps and updates target Android 16 (API 36).
* **Developer verification:** Android is rolling out developer verification for apps installed outside Play, and Play Console will
  let you register package names and extra signing keys for apps you distribute elsewhere. If you keep a sideload channel with the
  same package ID, check what that registration requires for your region and timing before choosing Option A or B.
* **Upload key custody:** where the new upload key lives and who can sign.

## Decisions I need from you

1. Option A (reuse release key as Play app signing key) or Option B (Google-generated key)?
2. Personal or organisation Play developer account?
3. Keep a single shared versionCode sequence (recommended)?
4. Do you keep the sideload channel after Play launches, and if yes, what do you tell existing sideload users?

Sources: Google Play Help, "Use Play App Signing"; Android Developers, "Sign your app"; Play Console Help, "App testing
requirements for new personal developer accounts"; Play Console Help, "Target API level requirements for Google Play apps".
