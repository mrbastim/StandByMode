# About and license audit

Settings has one version-labelled About entry. Its separate screen displays the APK's `BuildConfig.VERSION_NAME` and `VERSION_CODE`,
the original author and fork author, the fork repository, its Issues, and the
original project. MIT and dependency licenses are selectable, scrollable text
inside the APK and work without a network connection. Interface: EN/RU/TR;
legal texts remain in their original language.

## Sources and reproducibility

`generateDebugLicenseAssets` / `generateReleaseLicenseAssets` resolve each
variant's runtime graph, read the actual published Maven POM license declarations,
and scan the original JAR/AAR archives (including nested JARs) for LICENSE,
NOTICE, COPYING and COPYRIGHT files. Build/test dependencies are excluded.
The generated graph includes metadata-only modules/BOMs and may include code
removed by release shrinking; it is intentionally a conservative inventory.
It is regenerated when runtime artifacts change. A missing POM or an unknown
license stops the build instead of silently assigning a license.

The complete Apache 2.0 text in `app/license-texts/Apache-2.0.txt` was retrieved
from https://www.apache.org/licenses/LICENSE-2.0.txt on 2026-11-30.
The app's MIT asset is copied directly from the root LICENSE, retaining the
original notice and adding the StandByMode modifications notice.

The one explicit inherited-license case is
`com.google.guava:listenablefuture:1.0`: its published POM declares parent
`com.google.guava:guava-parent:26.0-android`, whose POM declares Apache 2.0.
Verified sources:

- https://repo.maven.apache.org/maven2/com/google/guava/listenablefuture/1.0/listenablefuture-1.0.pom
- https://repo.maven.apache.org/maven2/com/google/guava/guava-parent/26.0-android/guava-parent-26.0-android.pom

## Observed dependencies and limits

The dev baseline was `ef585c24f36de119f073c3e612444c433a3a64b9`;
main was `8f9990c181c97c2d3b86097ae3d4c1bfad14fde5`. No branch synchronization.
Resolved runtime components include AndroidX, Kotlin stdlib 2.0.21,
Kotlin Android extensions/parcelize runtimes 1.9.22, Coroutines 1.7.3,
Okio 3.4.0, JetBrains annotations 23.0.0, and ListenableFuture 1.0.
Debug additionally includes Compose tooling. Every current POM license is
Apache 2.0, including the verified inherited case above.
The generated inventory has 105 components in debug and 98 in release,
including metadata-only components.

No separate license/notice files were found in these published binary archives,
including nested JARs. This does **not** establish that upstream source trees
have no notices. No copyright notices were invented from artifact names.
This audit covers Maven runtime metadata and distributed binary archives;
it is not an exhaustive source-file or vendored-code audit. Platform fonts,
Android system components and build/test tools are not bundled runtime libraries.
The same scope limitation is visible in EN/RU/TR inside the app.

Before adding dependencies with another license, bundle its authentic full text
and update the generator's explicit license handling. Review upstream source
notices separately if packaging or dependencies change.

## Validation

- 109 Android unit tests passed, including three About/asset/localization tests.
- 13 release metadata/CI helper tests passed.
- `lintDebug`, `assembleDebug`, `assembleRelease` passed locally.
- Lint: zero errors, five warnings (four existing plural candidates and the
  previous version-label resource, now unused by the expanded About section).
- Both final APKs contain MIT and dependency text assets byte-for-byte equal to
  generated files. Test tools are absent; release excludes debug Compose tooling.
- No physical-device About-screen interaction or screen-reader test was performed.
