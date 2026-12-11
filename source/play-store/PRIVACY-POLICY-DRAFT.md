# Privacy Policy: DRAFT for Tesseract CAD Tools (Google Play version)

> **Draft. Not published.** Do not host or link this until you have filled the bracketed items and checked it against the final
> release. It describes only the Google Play build on this branch. Items in [square brackets] are decisions or facts only you can supply.

**Tesseract CAD Tools: Privacy Policy**
Effective date: [date you publish]
App: Tesseract CAD Tools (Android package `co.tesseractstudio.cad`), published by [legal name of the publisher, e.g. Tesseract Studio, with postal address].
Contact: tools@tesseractstudio.co

## The short version

Tesseract CAD Tools does not collect, send or share your data. The app has no account, no ads, no analytics and no internet
permission. Your drawings are opened and edited on your phone and stay there unless you choose to save or share them.

## What the app works with

* **Drawings you open.** When you choose a DWG or DXF file (from the file picker, "Open with", or by sharing it to the app), the app
  reads it on your phone. A temporary copy is kept in the app's private cache while the file is handed to the app, and is cleared
  the next time the app starts.
* **Data stored on your phone by the app.** The list of recently opened files, edited copies you saved inside the app,
  and your settings (theme, snap and measurement options) are kept in the app's private storage on your phone. Uninstalling the app
  removes them.
* **Files you export.** PDF, DXF and other files you create are saved where you choose with Android's file picker, or handed to
  the app you choose in Android's share sheet. After that, the other app or storage location handles the file under its own terms.

## What the app does not do

* It does not collect or transmit personal information, drawings, device identifiers, location or usage data.
* It does not contain advertising or analytics code, and does not use third-party SDKs for tracking or crash reporting.
* It does not request any Android permissions. In particular it has no internet permission, so it cannot send anything over the
  network. It cannot check for updates by itself; Google Play delivers updates.
* It does not read other files on your phone. It can only read the files you choose or send to it.

## Links and email

If you tap the contact address on the home screen, your email app opens. That is your email app, not this app, and what it sends
is under your control.

## Children

The app is not directed at children and does not knowingly collect information from anyone.

## Open source

Tesseract CAD Tools is free software under the GNU General Public License v3.0. Its source code, which you can read to verify
the statements above, is at https://github.com/Surya-Vallala/tesseract-cad. It reads DWG files with LibreDWG.

## Other versions of the app

[Decide whether this page also covers other versions. If it does, add: "The web version at cad.tesseractstudio.co and the APK download
from Tesseract Studio include an optional Check for updates button. When you tap it and agree, the app connects to
surya-vallala.github.io (GitHub Pages) to read a small version file; GitHub receives your network address as for any web request,
and no drawings are sent." If it does not, state that this policy is for the Google Play version only.]

## Changes to this policy

If the app's data practices change (for example if a future version adds network features), this policy will be updated before
that version is released, and the date above will change. [Where changes are announced.]

## Contact

Questions or requests: tools@tesseractstudio.co · [postal address / legal entity]

---
**Notes for you (delete before publishing)**

* Every factual sentence above is backed by the build: the manifest declares no permissions (checked by `android-ci/ci/verify-play.sh`),
  there are no SDKs in the source tree, the app answers network requests to any non-app address with a 403, and the cache is cleared
  in `MainActivity.onCreate`. The runtime check results are in the handoff.
* "Recent files / edited copies / settings in private storage" is the WebView's local storage and IndexedDB; the Android manifest
  sets `allowBackup="false"`, so Android's cloud backup does not copy it.
* Play expects the policy to name the publisher and give a way to contact you; fill the bracketed lines. Whether any Indian data
  protection rules apply to an app that collects nothing is a question for a lawyer; I have not given legal advice.
* Host the final text at a stable public URL you control (for example on the studio website) and enter that URL in Play Console
  (App content, Privacy policy). I have not published anything.
