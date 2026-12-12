# LibreDWG / GPL review for the Play distribution

This is an engineering check, not legal advice. Items marked **REVIEW** need a person who knows open-source licensing
(and ideally Google Play's Developer Distribution Agreement) before the first public release.

## What the app contains

* **LibreDWG** (GNU, GPL), compiled to WebAssembly: `libredwg-web.wasm`. Version string inside the file: `LibreDWG 0.14-beta+libredwg-web-v0.7.15` (rebuilt 2026-12-11 from the published tag v0.7.15 with a clean tree; the earlier npm build said `0.13.3.7825.246_0c9ab_dirty`, whose source was not published; see legal/WASM-PROVENANCE.md).
* **@mlightcad/libredwg-web 0.7.15** (GPL-3.0 per its `package.json` and the lock file): the JavaScript wrapper, bundled into `cad-worker.js`.
* The app itself, published under GPL-3.0 (`LICENSE` in the repository root; the README explains why).
* **Jost** and **IBM Plex** fonts (OFL 1.1), with their licence files in `fonts/`.

## What the Play bundle carried before and now

| Material | Published 20.2 APK | Play bundle from this branch |
|---|---|---|
| GPL-3.0 licence text | not inside the package (only in the repository) | `assets/www/licenses/LICENSE-GPL-3.0.txt` |
| Notice naming LibreDWG, libredwg-web, upstream source locations, the memory patch, and where the app's own source is | none | `assets/www/licenses/NOTICES.txt` (from `source/legal/THIRD-PARTY-NOTICES.txt`) |
| OFL licence texts for fonts | yes | yes |
| Pointer to Corresponding Source in the app's UI | none | none (**REVIEW**, see 2) |

The sideload build was deliberately left as published; the same gap exists there and the same files can be added to it when you want.

## Findings

1. **Licence and notice now travel in the package, but users cannot reach them.** The files are in `assets/www/licenses/`, which the
   app can serve at `/licenses/NOTICES.txt`, but nothing in the UI links to them. GPL expects notices to be reasonably visible.
   Suggested (not implemented, it changes the UI): an "About and licences" row on the home screen or menu that opens
   `licenses/NOTICES.txt`. **Decision needed.**
2. **Corresponding Source for the exact binary.** **UPDATE 2026-12-12: resolved by a rebuild.** The shipped wasm is now built from the published tag `v0.7.15` of mlightcad/libredwg-web with a clean tree (commands, tool versions and checksums in `legal/WASM-PROVENANCE.md`). The text below describes the earlier npm build and is kept for history. Upstream request: https://github.com/mlightcad/libredwg-web/issues/60
   * The app's own source is public in this repository (`source/`), including the web source, the Java shell and the build scripts.
   * `libredwg-web.wasm` and `cad-worker.js` are committed *build outputs*. The wasm is the npm package's wasm with its initial memory
     patched (`source/patchmem.mjs`, `build-worker.sh`); the worker is built from `worker-src.js` + `dxf-parser.js` + the npm package.
   * The embedded LibreDWG build string ends in **`_dirty`**: the engine was built from LibreDWG commit `0c9ab…` **plus uncommitted
     local changes** (by whoever built the npm package). Those changes are part of the Corresponding Source of the shipped binary.
     I could not confirm where they are published (the npm tarball contains only built files, no sources and no LICENSE file).
     **REVIEW:** find the exact `mlightcad/libredwg-web` revision that produced 0.7.15 and the LibreDWG patches it applies; archive
     them (or a pointer to an immutable tag) next to this repository's release tag.
   * Recommended: tag the commit that produced the Play upload (for example `play-20.2`) and keep that tag and a source archive
     available for as long as that version is distributed.
3. **How to satisfy "offer the source" for a store download.** GPLv3 section 6(d) lets the source sit on a different server if clear
   directions are placed next to the object code. The Play store listing is where the object code is offered, so the draft full
   description in `LISTING.md` ends with the licence and the source address. Keep that paragraph.
4. **Upstream copyright notices.** `NOTICES.txt` names LibreDWG and libredwg-web and their licences, but does not reproduce
   LibreDWG's AUTHORS/copyright lines (the npm package does not carry them). **REVIEW** whether to add LibreDWG's own `COPYING`
   and copyright statement from its release (the 0.13.3 tarball from ftp.gnu.org has them).
5. **"GPL-3.0" versus "GPL-3.0-or-later".** `NOTICES.txt` says LibreDWG is "GNU GPL (upstream: version 3 or later)". Verify
   that against LibreDWG's headers for 0.13.3 and keep wording consistent with the README.
6. **GPLv3 and Google Play's terms.** Play distributes apps under its Developer Distribution Agreement and re-signs with a
   Google-held key (Option A or B in `SIGNING-AND-VERSIONING.md`). GPLv3 forbids adding further restrictions on recipients.
   Many GPL apps are on Play, but whether any term in the agreement or in how Play delivers the app is a problem for *this*
   project is a legal question. **REVIEW.**
7. **Trademarks.** DWG and AutoCAD are Autodesk marks. The listing draft uses "DWG" only to name the file format, has no
   "AutoCAD" in the title, and carries a non-affiliation line. **REVIEW** the wording and the title.
   Research 2026-12-12 (not legal advice): Autodesk's trademark guidelines allow referential use ("for", "compatible with"), forbid putting its trademarks in a product name, and ask for a non-affiliation disclaimer ([Your business name] is not affiliated with Autodesk). So **use app-name Option 1 (`Tesseract CAD Tools`)**, not Option 2 with "DWG" in the name. The notice screen and the listing both carry the disclaimer. Other DWG viewers on Play do put "DWG" in titles (e.g. DrawingViewer CAD: DWG & DXF, BuildCAD: 2D CAD, DWG Viewer, DWG FastView), but that is not a safe precedent. Autodesk lists DWG as its trademark, while the USPTO refused to register it as a generic file-format name (2011, upheld 2013, per Wikipedia).
8. **Fonts.** OFL texts are present for Jost and IBM Plex. The fonts are used unmodified; no action.
9. **Other packages.** `package.json` build tools (esbuild, Playwright) are not shipped in the app.

## What would change if the app did not link LibreDWG

Nothing here is an argument to change the architecture. For reference only: replacing the DWG engine would be the only way to
leave GPL; keeping it means every release is a GPL-3.0 distribution with source.

## Status update, 2026-12-11 (second pass)

| Item | Status |
|---|---|
| 1. No in-app link to licences | **Fixed.** Home screen has "Licences and source code": shows `licenses/NOTICES.txt` and a button for the full GPL-3.0 text (Play build ships both files; other builds show a short fallback with the source URL). **Not yet tried on a phone**: see `TC-PlayTest-2.apk`. |
| 2. Corresponding source for the exact wasm (`_dirty`) | **Open, cannot be closed here.** Facts and checksums are recorded in `source/legal/WASM-PROVENANCE.md`, with three ways to finish it. |
| 3. LibreDWG's own licence text and authors | **Fixed.** `COPYING` and `AUTHORS` from the official 0.13.3 tarball are in `source/legal/libredwg-0.13.3/` and ship as `licenses/LibreDWG-COPYING.txt` / `LibreDWG-AUTHORS.txt`. |
| 4. "GPL-3.0" vs "or later" | **Checked.** LibreDWG 0.13.3 source headers say "version 3 … or (at your option) any later version"; notices updated. (libredwg-web's own package says "GPL-3.0"; its own headers were not read.) |
| 5. Our memory patch | In the repo (`source/patchmem.mjs`) and named in the notices. |
| 6. GPLv3 vs Google's Developer Distribution Agreement; Autodesk "DWG" wording | **Open, needs a licensing review.** |
