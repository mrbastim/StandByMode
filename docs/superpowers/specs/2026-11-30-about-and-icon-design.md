# About screen and launcher icon

Provide one version-labelled About entry in Settings and a separate scrollable screen with Back, app icon/name, actual build version, Project links/authors and offline MIT/dependency notices. Preserve original authorship and existing notice generation. Keep EN/RU/TR, semantic headings, minimum touch targets and system Back. Screen-saver explanation belongs to System. Retain the Settings scroll position when returning.

Use the reviewed raster in `docs/design/about-and-icon/approved-reference.png`. Extract its clock and hills without redrawing; remove the presentation tile/rim before adaptive masking. Use a black background, transparent white/grayscale foreground, alpha-based monochrome and density-specific legacy icons. Keep artwork within the central safe zone and preview rounded/circular/themed rendering.

Approach: extend existing Compose Settings and license dialogs with a saved nested screen state. A separate activity or navigation dependency is unnecessary for one nested page. No version change, release, merge, or unrelated features. Public documentation contains technical results only.
