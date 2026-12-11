# Play Console steps: Option B (Google-generated app signing key + your own upload key)

Decision recorded 2026-12-11: Surya chose B. Nothing below has been done; all steps are yours. Console wording changes, so match the
intent, not the exact labels.

## 0. What B means for existing users
Play copies are signed by Google's key; your sideload APK keeps your release key. The two cannot update each other. Anyone who has the
sideload app must uninstall it (losing recents, saved copies and settings in the app) before installing from Play.
Keep the sideload channel as it is. Do not reuse your release key for anything in Play.

## 1. Make a NEW upload key (on your PC, never share it)
Pick a folder outside the repo and outside any cloud-synced project folder. Use a long password you store in a password manager.
```
keytool -genkeypair -v -keystore tesseract-play-upload.p12 -storetype PKCS12 -alias upload -keyalg RSA -keysize 4096 -validity 9125
```
Back up the .p12 and the password in two separate safe places. Never paste the key or password into chat or a project doc.
If it is ever lost, Google can reset the upload key (Play Console → App integrity → App signing → request upload key reset); that is
the main reason B is safer.

## 2. Create the developer account (if you do not have one)
play.google.com/console → pay the one-time registration fee, verify identity (and phone/device). Account type matters:
a personal account created after 13 Nov 2023 must run a closed test with at least 12 testers for 14 days before you can apply for
production; an organisation account does not. Decide this before you plan a launch date.

## 3. Create the app
Create app → name "Tesseract CAD Tools" → default language → App (not game) → Free → accept declarations.
Play App Signing is on by default for new apps; leave it on and choose **"Use a Google-generated key"** (do not choose "export and
upload a key from Java keystore"). This is Option B.

## 4. Export the upload certificate and sign the bundle
Sign the unsigned bundle with the upload key (Play accepts a jarsigner signature):
```
jarsigner -keystore tesseract-play-upload.p12 -storetype PKCS12 -sigalg SHA256withRSA -digestalg SHA-256 tesseract-cad-play.aab upload
jarsigner -verify -verbose tesseract-cad-play.aab | tail -3
```
Do this on a copy of the .aab. Keep the unsigned original from the build.

## 5. First upload: Internal testing
Testing → Internal testing → Create release → upload the signed .aab → add yourself and testers by email → Save, Review, Start rollout.
On your phone, open the opt-in link, install **from the Play Store**, and repeat the on-device checklist in `HANDOFF.md`
(first uninstall the sideload app, or use a phone without it, because the signatures differ).
Check also: Licences and source code screen, airplane mode, no "Check for updates".

## 6. Store listing and declarations (yours to submit)
* Main store listing: text from `LISTING.md`; 512×512 icon (32-bit PNG with alpha); 1024×500 feature graphic; 2–8 phone screenshots.
* Privacy policy: finish `PRIVACY-POLICY-DRAFT.md`, host it at a public URL, enter the URL.
* App content: Data safety (answers in `DATA-SAFETY-DRAFT.md`), content rating questionnaire, target audience (not for children), ads: none,
  app access: no login, category.
* Fix the open licensing items first (`LICENSING-REVIEW.md`, `legal/WASM-PROVENANCE.md`); the listing text promises source availability.

## 7. Production
Personal account: run a closed test (12 testers, 14 days) → apply for production access. Organisation account: go to production directly.
Later updates: raise `versionCode` in `source/app-version.json` above the last upload (shared sequence with sideload), rebuild, sign with the
same upload key, upload.

## Checklist of secrets (never in the repo, chat or project docs)
Upload .p12 and its password; your sideload release key (unchanged, not used here).
