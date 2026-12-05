# About and licenses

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

## Scope and limitations

The generated inventory reflects the resolved runtime graph of each build. Debug builds may include additional tooling. Review the generated notices when dependencies change.

This audit covers Maven runtime metadata and distributed binary archives;
it is not an exhaustive source-file or vendored-code audit. Platform fonts,
Android system components and build/test tools are not bundled runtime libraries.
The same scope limitation is visible in EN/RU/TR inside the app.

Before adding dependencies with another license, bundle its authentic full text
and update the generator's explicit license handling. Review upstream source
notices separately if packaging or dependencies change.

## Validation

Run `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease`.
Verify that both APK variants contain the generated MIT and dependency license assets, and that release excludes debug-only tooling. Check About navigation and license dialogs on a physical device, including screen-reader navigation.
