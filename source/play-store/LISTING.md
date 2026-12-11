# Google Play listing: DRAFT (nothing submitted)

Written for the Play build on this branch (no network permission, no update check). Every feature sentence comes from the build
notes and the app source; the right-hand column of the claims table says whether it was exercised during the Android test run
for this branch (see the handoff). Edit freely; nothing here has been entered in Play Console.

## Store listing text

**App name** (30 characters max; Play Console shows a counter)
* Option 1: `Tesseract CAD Tools` (19)
* Option 2: `Tesseract CAD Tools: DWG & DXF` (30)

**Short description** (80 max; 75 used)

> Open, measure and mark up DWG and DXF drawings on your phone, even offline.

**Full description** (4,000 max; about 1,800 used)

```
Tesseract CAD Tools opens DWG and DXF drawings on your phone and lets you check, measure and mark them up on site. It works fully offline: your drawings stay on your phone.

OPEN
- Open DWG and DXF files from your phone, from "Open with" in Files, WhatsApp or Gmail, or by sharing a file to the app
- Model space and every layout (sheet) as tabs along the bottom, plus a Recent list for the drawings you used last
- Up to five drawings open at once, each in its own tab

MEASURE
- Distance, continuous distance, area, angle, arc length and coordinates
- Snap to endpoints, midpoints, centres, intersections and more, with a magnifier for precise placing
- Measurements work through layout viewports

MARK UP AND EDIT
- Draw lines, polylines, circles, arcs, rectangles and text; move, copy, rotate, mirror, scale and delete
- Undo and redo
- Red markups on their own layer: pen, arrow, cloud, text note, leader and number tags
- Layers: switch on and off, make current, create new

SHARE
- Export a PDF with your choice of paper size, scale, colour or black and white, and a preview
- Save your edited drawing as DXF, and send files with Android's share sheet (WhatsApp, email, Drive and more)

PRIVATE AND OFFLINE
- No account, no ads, no analytics, and no internet permission: drawings are read and edited on your phone only

GOOD TO KNOW
- DWG files are opened read-only; saving writes a DXF copy
- Not a replacement for desktop CAD software

Tesseract CAD Tools is free software under the GNU General Public License v3.0. It reads DWG files with LibreDWG. Source code and licences: https://github.com/Surya-Vallala/tesseract-cad
DWG is a trademark of Autodesk, Inc. This app is not affiliated with or endorsed by Autodesk.
Questions and suggestions: tools@tesseractstudio.co
```

The last block is deliberate: it is the "clear directions next to the object code" for GPL source (see `LICENSING-REVIEW.md`, item 3)
and the trademark line. Keep both. Avoid adding words Play restricts in metadata ("best", "#1", "free" as a claim, "download now").

**Category / tags** (your choice; suggested): Productivity (or Tools). Contact email `tools@tesseractstudio.co`; website
`https://cad.tesseractstudio.co` (confirm it is the page you want shown); privacy policy URL: **needed**, see `PRIVACY-POLICY-DRAFT.md`.

## Claims table

| Claim in the description | Source | Exercised in this branch's Android test |
|---|---|---|
| Opens DWG and DXF from the picker, "Open with", share-to | build notes v20.0, `AndroidManifest.xml` | see handoff |
| Model and layout tabs; Recent list | notes v19, v17 | see handoff |
| Distance, area, angle, arc length, coordinates | notes v15 | see handoff (distance, area) |
| Snaps, magnifier | notes v8, v11 | not separately tested |
| Draw tools and edit tools, undo/redo | notes v15–v17 | see handoff (line, undo) |
| Markup tools on their own layer | notes v16 | not tested |
| Layers on/off/current/new | notes v15 | not tested |
| PDF export with paper size, scale, colour, preview | notes v8, v9 | see handoff |
| Save as DXF, Android share sheet | notes v20.0 | see handoff |
| "No account, no ads, no analytics, no internet permission" | Play manifest, `verify-play.sh`, no SDKs in source | static checks pass; runtime checks in handoff |
| "DWG opened read-only; saving writes DXF" | notes, known limits | not tested |
| "Up to five drawings open at once" | `MAX_DOCS` in notes v5 | not tested |

Delete or soften any row that you do not want to promise.

## Screenshot shot list

Use the synthetic drawing(s) made for testing (a 10 m × 6 m room with layouts), never a client drawing. Capture on a phone or
emulator at 1080 × 1920 (9:16). Play accepts 2–8 phone screenshots, PNG or JPEG up to 8 MB, each side 320–3,840 px, longer side at
most 2.3× the shorter; recommended: at least four at 1080 px or larger for large-format placements. A 1080 × 2340 phone fits but
9:16 crops are the safer shape.

1. **Home**: new TC logo, "Open DWG / DXF", Recent list with the synthetic drawing (dark theme, the default).
2. **Plan view**: the synthetic room, model tab, layer strip visible.
3. **Layouts**: the "A3 Plan" tab selected, showing the sheet and viewport.
4. **Measure distance**: the 10.00 m wall with the dimension chip.
5. **Measure area**: the room area chip (60 m²) and perimeter.
6. **Mark up**: a red cloud and arrow on the drawing.
7. **Edit**: a selection with the blue selection row (move / copy / rotate / mirror / delete) and undo/redo visible.
8. **Share as PDF**: the PDF options sheet (paper, scale, colour) or the preview.

Optional: one light-theme shot; tablet screenshots (the app installs on tablets, and Play lists apps without tablet shots lower on
those devices). Write alt text (≤140 characters) for every graphic.

## Graphics: what still needs to be exported

From the finalized TC logo kit (OneDrive: Apps/CAD Tools Mobile/Logo; the 3D close-up was chosen as the app icon on 10 Dec 2026):

1. **Hi-res store icon**, 512 × 512 px, 32-bit PNG **with alpha**, at most 1,024 KB. Square, full-bleed, no pre-rounded corners, no
   shadow, no text or badges (Play adds the shape and shadow). The repository's `icon-512.png` has the right artwork (centre two
   thirds of the 3D layer, the same look as the launcher icon) but is saved as RGB without an alpha channel, so re-export it as
   RGBA from `Master/TC_Red_Lacquer` (or confirm the plain conversion is acceptable).
2. **Feature graphic**, 1024 × 500 px, JPEG or 24-bit PNG **without alpha**. Not in the kit or the repository yet. Needs
   designing: the 3D mark from `Master/TC_Red_Lacquer` (1254 px) or `Digital/` transparent 1024/2048 PNG, the name "Tesseract CAD
   Tools" in Jost, one short line at most. Keep the mark and text away from the edges (Play crops it on some surfaces) and avoid pure
   black, pure white or dark-grey backgrounds (Play guidance), so charcoal #131213 needs a lighter or red-toned treatment. A frame
   from `Animation/TC_Plan_to_Red_Lacquer.gif` (plan turning into the mark) is a natural starting point.
3. **Alt text** for the icon, feature graphic and each screenshot.
4. Not needed: the animation GIF/MP4 (the app has no animation; Play wants a YouTube link for video), print PDFs, the website hero.

Screenshots are captured from the finished Play build, not exported from the kit.

## Other Play Console items (declarations are yours to submit)

App access: no login. Ads: none. Target audience: not directed at children. Content rating questionnaire. Data safety: see
`DATA-SAFETY-DRAFT.md`. Government/financial/health declarations: not applicable as far as the app goes. The manifest declares no
permissions, so there are no permission declarations to make.
