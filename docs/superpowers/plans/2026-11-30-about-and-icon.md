# About screen and launcher icon implementation plan

**Goal:** Deliver the specified About screen and approved launcher artwork in one PR to dev.
**Architecture:** Saved nested Compose screen, existing offline license dialogs, deterministic raster asset conversion.
**Tech Stack:** Kotlin, Compose, Android resources, Pillow for build-time artwork preparation only.
**Spec:** ../specs/2026-11-30-about-and-icon-design.md

## Constraints
Preserve version properties, original authorship and notice generation. EN/RU/TR. Technical and anonymized public evidence only.

## Tasks
- [x] Inspect current dev, previous PR and notice implementation.
- [x] Add AboutScreen; replace expanded Settings section with version-labelled entry; move screen-saver explanation to System.
- [x] Add localized headings, Back and link-error feedback; retain offline license dialogs.
- [x] Derive adaptive, monochrome and legacy artwork from approved reference; inspect mask preview.
- [x] Verify tests, lint, debug/release builds, portrait navigation and screenshots; record remaining visual limits.
- [x] Review exact diff/version/privacy scope.
- [ ] Open one PR to dev; CI follow-up is separate.
