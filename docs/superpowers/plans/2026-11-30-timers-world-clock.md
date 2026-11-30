# Timers and World Clock Implementation Plan

**Goal:** Implement approved SVG proportions with responsive Compose and correct timezone arithmetic.
**Architecture:** WorldClockContent shares instant-based formatting and centered time columns. LocalTimerCard keeps session logic and existing full-clock branch; widget branch adopts ring and controls.
**Tech Stack:** Kotlin, Compose, java.time, JUnit/Robolectric.
**Spec:** docs/superpowers/specs/2026-11-30-timers-world-clock-design.md

## Global Constraints
No About edits, unrelated staged files, merge or release. Realme XT only. Controls >=48dp. Theme and Ambient preserved.

## Review Focus
DST overlap must preserve the exact Instant. Fractional and negative differences must retain minutes. Long city labels, seconds and 12-hour times must fit. Narrow timer controls must wrap without overlap. Ambient must hide controls without changing session state.

## Tasks
- [x] Add WorldClockPresentationTest: New York winter/summer and overlap, Moscow->Tokyo midnight, Kolkata/Kathmandu fractional and negative differences, zero, Russian date.
- [x] Implement WorldClockPresentation.kt and WorldClockContent.kt; replace full WorldClockFace and CompactWorldClockWidget with shared rendering. Fit measured text to equal-width columns, use localized hour unit.
- [x] Adapt widget branch of LocalTimerCard: proportional title, ring, digits, wrapped 48dp controls; leave store/actions and fullscreen presentation unchanged.
- [x] Run testDebugUnitTest, lintDebug and isolated debug build; verify real Realme screens for zones/themes/seconds/Ambient/accessory sides and widgets. Save screenshots and comparison outside app source.
- [ ] Review scoped diff, commit explicit files, push feature branch, create PR to dev, follow CI to completion.
