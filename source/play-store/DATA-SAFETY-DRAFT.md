# Play Console "Data safety" form: DRAFT answers (nothing submitted)

Only answers that the final Play build supports are given. Everything else is marked as yours to decide.
The form is your declaration; Google's help page says only you have all the information, so read each answer against the
build before submitting.

## Basis (what the build does)

| Fact | Evidence |
|---|---|
| The manifest declares **no** permissions (no `INTERNET`, no storage, no location, no contacts, nothing) | `android-ci/ci/verify-play.sh`; `bundletool dump manifest` |
| No code that opens network connections; the WebView answers any non-app address with an empty 403 | verify-play dex checks (`HttpURLConnection`, `java.net.URL` absent); `Flavor.NETWORK = false` |
| No update check, no GitHub address, no version file in the packaged web files | verify-play web-asset checks |
| No third-party SDKs, analytics, ads, crash reporters or accounts | source tree (`source/android/src` is two classes plus `Flavor`; `src/` has no external scripts; fonts bundled) |
| Files are read only when the user picks them or sends them to the app (picker, "Open with", share-to) | `MainActivity` |
| Exports go to a location the user picks (Android save picker) or to an app the user picks (Android share sheet) | `MainActivity.Bridge.saveFile`, `shareFile` |
| Local storage only: recent list, edited copies, settings; `allowBackup="false"` | manifest; notes v4/v6 |

## Section: Data collection and security

* **Does your app collect or share any of the required user data types?** → **No.**
  Google defines "collect" as transmitting data off the user's device; this build cannot transmit anything.
  (Google also says on-device processing that is never sent off device is not collection.)
* Because the answer is No, the form skips the per-type questions, "encrypted in transit" and "users can request deletion".
  The form still requires the privacy policy link: see `PRIVACY-POLICY-DRAFT.md`.

## Points to double-check (yours to decide)

1. **User-initiated sharing to other apps.** Google's help says "sharing" includes an on-device transfer to another app, and also
   says a transfer that follows a specific user action the user reasonably expects is exempt. The Android share sheet is that case.
   The draft answer is still "No data shared", relying on that exemption; confirm the wording in the live form before submitting.
2. **WebView.** The app's WebView only loads files packaged inside the app. Google asks about a webview "in control of the
   code/behavior delivered": the code is yours and it never reaches the network, so nothing to declare.
3. **Other tracks and versions.** The form describes all versions distributed on Play. If you later add network features or
   publish the sideload (update-checking) build on Play, this form and the privacy policy must change first.
4. **Internal testing** tracks are exempt from showing the Data safety section, but the form is required before production.

## Not applicable to this build

Location, personal info, financial info, health, messages, photos and files collected by the developer, audio, contacts, calendar,
app activity, web browsing, app info and performance, device or other IDs: not collected.

Source for the definitions used above: Google Play Console Help, "Provide information for Google Play's Data safety section".
