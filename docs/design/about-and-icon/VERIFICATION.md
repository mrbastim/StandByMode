# About screen and launcher icon verification

## Changes

Settings now has one About entry showing the actual build version. The separate screen keeps its icon/name/version centered and aligns Project, links, authors and Licenses to one left edge. Back returns to the saved Settings scroll position; the display-protection expanded state is retained. The screen-saver explanation is under System, with equal 24dp spacing around the divider before About.

The original author and original project remain credited. MIT and third-party documents reuse the existing generated offline notices. EN/RU/TR include the new navigation and section labels. Links use minimum 48dp touch targets, button semantics and feedback when no handler is available. Section titles have heading semantics; the decorative icon is excluded from duplicate announcements. License dialogs use monochrome surfaces.

## Icon

`approved-reference.png` is the reviewed source. `tools/prepare_icon.py` extracts its clock and hills without redrawing them, removes the presentation tile/rim, maps luminance to white alpha and fits the result inside the adaptive safe circle. The adaptive background is black; the foreground has no baked-in mask. Monochrome aliases the alpha foreground. Rounded and circular legacy PNGs are provided for mdpi through xxxhdpi.

[Android adaptive icon guidance](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive) defines the 108dp canvas and central 66dp safe zone. The foreground is now aligned to the clock-hand pivot rather than the whole illustration; the fitted radius is 31.6dp with interpolation margin. The clock and hills are preserved. The bitmap asset is intentional to preserve the approved raster gradients.

![Rounded, circular and themed mask previews](icon-masks-preview.png)

## Automated checks

- 112 Android unit tests passed, including offline notices, retained authorship and localized labels.
- 13 release metadata/retry helper tests passed.
- Three icon asset checks passed: safe-circle bounds, legacy sizes/transparency and monochrome resource wiring.
- `testDebugUnitTest lintDebug assembleDebug assembleRelease` passed.
- Lint: zero errors; eight warnings (four plural candidates, two unused string labels and two adaptive XML/legacy PNG overlap warnings). The PNG variants are intentional.
- Both APKs contain full MIT and dependency license documents.
- Version properties are unchanged in this change.

## Visual checks

API 33, phone form factor: Settings entry/version, separate About page, original authorship, MIT dialog, third-party notices and system Back passed. Screenshots below show actual application output. Rounded/circular/themed icon previews were inspected separately.

![Settings](screenshots/settings-system-about-final.png)
![About](screenshots/about-portrait-final.png)
![MIT](screenshots/mit.png)
![Third-party notices](screenshots/third-party.png)

## Limits

Manual screen-reader interaction and complete large-font/landscape About verification were not completed. EN/TR labels are covered by resource tests; manual screenshots use Russian. Themed icons are shown in a generated mask preview, not a launcher screenshot. CI results are separate from these checks.
