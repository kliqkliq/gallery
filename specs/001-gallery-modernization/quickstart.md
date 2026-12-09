# Quickstart: Migration Validation

This guide is the verification path for the migration implementation.

## Prerequisites

- Android Studio with support for the repository's Gradle 8.13 / AGP 8.13.2 baseline.
- JDK 17 selected for Gradle.
- Android SDK platform 36 and build tools required by the app module.
- A configured Android API 23+ emulator or device for instrumentation, Compose UI, and viewer gesture verification.
- Tests use local JSON/image fixtures or fake repositories; a working live gallery service is not required.

## Build and tests

From the repository root:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

Use the current Android SDK path through Android Studio or `ANDROID_HOME`/`ANDROID_SDK_ROOT`. The implementation must not add a developer-specific SDK path to version control.

## Validation scenarios

1. **Catalog/domain**: Feed a year-grouped JSON fixture. Verify `year`/nested `albums` parsing, orientation-list merging, lexicographic image ordering, empty/malformed handling, random cover membership, exact R2 thumbnail URLs, and thumbnail fallback when a full-size request fails.
2. **Filtering and sorting**: Compare outputs against the characterized behavior for each of the four sort orders, album-name queries, case-insensitive matches, no results, and empty query. The current payload contains no tags.
3. **Preferences**: Seed legacy `gallery_prefs` with all four sort integers and both progress values. Start migration twice; verify values/defaults and that user changes survive app restart.
4. **Navigation/UI**: Compose test album list → selected album grid → tapped image at exact viewer index → system back to grid → system back to list. Check titles, drawer close behavior, search close behavior, error/retry, and English/Polish labels.
5. **Viewer gestures**: On API 23+ device/emulator, test horizontal paging at base scale, pinch zoom and pan while zoomed, switching pages without carrying the prior image transform, fullscreen black background, restoration, and back navigation.
6. **Progress/network**: With a local server, test a known-length slow image, unknown-length response, cache hit, disabled preference, completion, failure, cancellation, rapid page changes, and duplicate URL requests. Verify percentage is bounded and attached to the correct page.
7. **Refresh/lifecycle**: Test first version observation, unchanged version, changed version after resume, null/failed version response, malformed catalog, retry, and recreation while each route is active. No recomposition alone may trigger requests.
8. **Platform/network/build audit**: Verify catalog JSON uses the supplied HTTPS R2 `data.json` object, images use the documented R2 image object paths, and version checking stays separate. Confirm there is no cleartext exception or HTTP fallback; check current distribution-policy requirements.
9. **Removal/build audit**: Run all tests and assemble debug/release. Search source/resources/manifest for old Java classes, Fragments, adapters, Support dependencies, Glide modules, PhotoView, NumberProgressBar, XML screen layouts, and stale manifest references. Retain only resources/configuration still referenced.

## Expected outcome

All automated tests pass without live service access. Manual viewer gesture checks pass on a supported device/emulator. The app builds with the existing app ID and backend contract, presents the same primary interactions and translations, and installs only on API 23 or higher as documented in [plan.md](plan.md).

## Current implementation status

Debug and release builds, unit tests, and all connected instrumentation tests pass. `MainActivityLaunchTest` launches the manifest launcher Activity and asserts its Compose app title is displayed; fixture-based screen tests separately use the Compose test Activity. The catalog object has been verified as JSON over HTTPS. The version endpoint remains unavailable, and image object availability beyond the example URL has not been verified (see [research.md](research.md)). Search/sort UI coverage, localization assertions, loading/retry UI coverage, and full Activity/navigation restoration remain follow-up validation gaps; do not consider these scenarios complete based solely on the passing suite.
