# Implementation Plan: Gallery application modernization

**Branch**: `001-gallery-modernization` | **Date**: 2026-12-09 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/001-gallery-modernization/spec.md`

## Summary

Migrate the existing one-module gallery to idiomatic Kotlin and Compose without changing its user-facing gallery behavior or service paths/payload. The implementation uses a small MVVM/repository boundary with immutable domain/UI state, coroutines and `StateFlow`, Navigation Compose, DataStore migration for existing preferences, and Coil for Compose image loading. Keep the existing app ID, backend host/paths/payload, and business rules. The owner approved dropping support for older devices; the implemented baseline is min SDK 23 and target/compile SDK 36. The app uses HTTPS and has no cleartext exception, but backend readiness remains unverified. Build and validate the fullscreen viewer early because paging, zoom/pan, and byte-progress reporting have gesture and networking interactions.

**Implementation status**: The Kotlin/Compose migration is implemented and debug/release builds, unit tests, and connected instrumentation tests pass. Some UI/lifecycle regression scenarios remain untested; HTTPS API readiness is an external deployment gate. See [tasks.md](tasks.md) and [quickstart.md](quickstart.md) for current gaps.

## Technical Context

**Language/Version**: Kotlin 2.2.20; Java 17 toolchain/runtime  
**Primary Dependencies**: Compose BOM 2025.10.00, Compose UI/Foundation/Material 3, Navigation Compose 2.9.5, Lifecycle Compose 2.9.4, coroutines 1.10.2, Preferences DataStore 1.1.7, Coil Compose 2.7.0, OkHttp 4.12.0, Gson 2.13.2; JUnit 4 and AndroidX/Compose UI test libraries  
**Storage**: In-memory gallery dataset; Preferences DataStore with migration from existing `gallery_prefs` SharedPreferences; no database or offline catalog  
**Testing**: JUnit 4 unit tests for pure mapping/filtering/state logic, AndroidX instrumentation tests for Android URI/resource/preferences behavior, Compose UI tests, deterministic HTTP fixtures, and manual gesture validation on API 23+ emulator/device  
**Target Platform**: Android API 23+; compile and target SDK 36 as the planning baseline; verify the selected dependencies and current distribution requirements before implementation  
**Project Type**: Single-module Android application  
**Performance Goals**: Album scrolling, grid scrolling, paging, and pinch/pan remain responsive at normal device frame rates; list filtering operates on the in-memory album list without visible input lag  
**Constraints**: Preserve app ID `eu.kliq.gallery`; preserve album JSON field meanings, sort/filter rules, image object paths/encoding/suffixes, saved preference values, and English/Polish copy; fetch the catalog from the supplied static object URL; keep version checking separate; do not allow cleartext traffic
**Scale/Scope**: One Android app, one Compose Activity, a remote album catalog, a thumbnail grid, and a fullscreen image viewer; no backend or account system changes

## Constitution Check

`.specify/memory/constitution.md` contains only the unfilled Spec Kit template; the repository has no ratified project-specific architecture or test gates. The feature-specific gates are therefore:

| Gate | Result | Rationale |
|---|---|---|
| Preserve current behavior and backend contract | PASS | Spec and read-only service contract enumerate existing behavior and exact remote paths/suffixes. |
| Kotlin and Compose for app-owned screens | PASS | The target structure removes Java app logic and XML/View screens after parity; platform config/resources may remain. |
| Smallest maintainable architecture | PASS | Keep one Gradle app module; add repository, immutable models/state, ViewModels, and a simple dependency container; no use-case classes or DI framework absent a concrete need. |
| Testable increments | PASS | Characterize current logic first, then implement/test each user story independently. |
| Platform compatibility is explicit | PASS WITH VERIFICATION | Owner approves dropping support for older devices; plan min SDK 23 and verify it against chosen libraries and distribution requirements. |
| Network transport | PASS WITH COORDINATION | Use the same service host/paths/payload over HTTPS after backend rollout; do not add cleartext exceptions. |

No complexity violations require additional modules, a database, a new backend, or a full MVI framework.

## Architecture and Technology Choices

- **UI**: Compose Material 3, Compose Foundation lazy lists/grids and `HorizontalPager`; app theme maps existing dark palette, typography, spacing, borders, and progress colors. Keep existing 100dp album cover and grid thumbnail sizing, adaptive 100dp grid columns, 5dp grid spacing, center-cropped thumbnails, and collapsing/expanding app bar behavior. Keep launcher icons and relevant drawable/string resources.
- **Navigation**: One `ComponentActivity` hosting a Navigation Compose graph with `albums`, `album/{albumName}`, and `viewer/{albumName}?index={imageIndex}` destinations. Use encoded route arguments or stable identifiers to safely represent album names; back returns viewer → grid → albums. The viewer destination hides the status bar and uses the existing black fullscreen presentation while retaining current system navigation-bar behavior.
- **State/architecture**: One app module with a shared `AlbumsViewModel` exposing immutable `StateFlow` state, a `GalleryRepository` for album/version operations, pure sorting/filtering logic, and a small application-level dependency provider. Navigation Compose owns the list/grid/viewer back stack. A separate ViewModel for each destination was unnecessary for this app's current state model.
- **Network/data**: Fetch catalog JSON from the supplied static object URL `https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/data.json`. Keep the separate version check on its existing host; that endpoint currently returns parked HTML, so failure remains ignored until a valid version URL is provided. Fetch images from the R2 origin using `/img/{year}{album name}{image identifier}.w320.jpg` thumbnails and `.w2048.jpg` full-size paths. Combine the `landscape`, `portrait`, and `square` arrays and sort identifiers lexicographically. The new payload contains no tags.
- **Preferences**: DataStore stores typed sort order and progress preference. Use a one-time SharedPreferences migration from file `gallery_prefs`; map integer values `101`, `102`, `201`, and `202` to the corresponding order, defaulting to `102`, and retain `show-progress-bar-key` default `true`.
- **Images/progress**: Use Coil Compose 2.7.0 with the shared OkHttp client, with thumbnail preview while the full image loads. A small OkHttp response-body progress tracker emits request-keyed progress for full-size requests. Cache hits do not report fabricated network progress; unknown content length is indeterminate; request tracking is cleaned up when delivery completes or is cancelled.
- **Fullscreen interaction**: Use Compose `HorizontalPager` with per-page zoom/pan transform state and pointer transform gestures. At base scale, horizontal drags page; when zoomed, image pan takes precedence. Reset/associate transforms per image key and validate gesture arbitration on device. Retain black background and start at tapped index.
- **Build/test**: Use Gradle 8.13, AGP 8.13.2, and JDK 17. Compile/target SDK 36 and min SDK 23. Kotlin/Compose and AndroidX dependencies are pinned in `app/build.gradle`; the legacy Support test stack is replaced by AndroidX test libraries. The client uses HTTPS for catalog and image objects, preserves the app ID, and disables cleartext traffic.

## Existing Component Migration Inventory

| Existing file/component | Current responsibility | Target |
|---|---|---|
| `app/src/main/java/eu/kliq/gallery/activity/MainActivity.java` | Main screen, drawer, search, prefs, fragment navigation, AsyncTask fetches, error view | `eu.kliq.gallery.MainActivity.kt` hosting Compose theme/navigation; screen ViewModels handle UI state and events |
| `app/src/main/java/eu/kliq/gallery/activity/ImageActivity.java` | Fullscreen window and image pager Activity | Fullscreen Compose viewer destination; remove second Activity after viewer parity |
| `app/src/main/java/eu/kliq/gallery/fragment/AlbumsFragment.java` | Album list and callbacks | `ui/albums/AlbumsScreen.kt` and album row composable |
| `app/src/main/java/eu/kliq/gallery/fragment/ImagesFragment.java` | Album image grid and viewer launch | `ui/album/AlbumImagesScreen.kt` using `LazyVerticalGrid` |
| `app/src/main/java/eu/kliq/gallery/adapter/AlbumsRecyclerViewAdapter.java` | Album name/date/cover row | Image-only Compose album tile in adaptive `LazyVerticalGrid` |
| `app/src/main/java/eu/kliq/gallery/adapter/ImagesGridViewAdapter.java` | Thumbnail loading in `GridView` | Compose grid item with Coil |
| `app/src/main/java/eu/kliq/gallery/adapter/ImageAdapter.java` | `ViewPager`, `PhotoView`, thumbnail/full-size request, progress bar | Compose `HorizontalPager`, zoom/pan image composable, Coil requests, progress state |
| `app/src/main/java/eu/kliq/gallery/GalleryManager.java` | JSON mapping, cover selection, sorting/filtering, selected album, callbacks | `GalleryRepository`/domain mapper and immutable ViewModel state; preserve rules |
| `app/src/main/java/eu/kliq/gallery/json/JsonItem.java` | Mutable JSON-backed album and URL helpers | DTO plus immutable `Album`/`GalleryImage` models and tested URL mapper |
| `app/src/main/java/eu/kliq/gallery/json/JsonHelper.java` | Blocking HTTP GET and nullable response | Suspend remote data source using shared OkHttp client |
| `app/src/main/java/eu/kliq/gallery/SortingType.java` | Integer sort constants | Kotlin `AlbumSortOrder` enum/value mapping retaining persisted integer compatibility |
| `app/src/main/java/eu/kliq/gallery/OnErrorListener.java`, `OnListChangedListener.java` | UI callback interfaces | Explicit state/events via `StateFlow`; remove callback interfaces |
| `app/src/main/java/eu/kliq/gallery/glide/GlideConfiguration.java` | Glide bitmap decode options | Coil image-loader defaults chosen to preserve full-quality images |
| `app/src/main/java/eu/kliq/gallery/glide/OkHttpProgressGlideModule.java` | Glide/OkHttp image byte progress | Shared OkHttp progress tracker integrated with Coil requests |
| `app/src/main/java/eu/kliq/gallery/glide/ProgressTarget.java`, `WrappingTarget.java` | Glide target wrappers/lifecycle | Flow-based progress state and Compose lifecycle collection |
| `activity_main.xml` | Drawer, coordinator/app bar, toolbar/search, fragment container, error/retry | Compose `Scaffold`, `ModalNavigationDrawer`, app bar/search, navigation content and error state |
| `activity_image.xml` | Black fullscreen `ViewPager` host | Compose fullscreen viewer destination |
| `fragment_albums_list.xml`, `album_item.xml` | Album list and row | Compose adaptive album overview grid and album tile composable |
| `fragemnt_images.xml`, `image_item.xml` | Thumbnail grid and cell | Compose `LazyVerticalGrid` and thumbnail composable |
| `drawer_header.xml`, `menu/drawer.xml` | App/version/author details, sort choices, progress switch | Compose drawer header and controls |
| `styles.xml`, `colors.xml`, `dimens.xml`, `drawable/border.xml`, `drawable/drawer_item_color.xml` | Legacy View theme/layout styling | Compose theme/shapes/dimensions and selected state; remove only after no references remain |
| `drawable/cloud_off.xml` | Offline/error illustration | Retain and display with `painterResource`, or replace only if parity-approved |
| `values/strings.xml`, `values-pl/strings.xml` | English and Polish UI labels | Preserve existing resource IDs/copy or map to Compose string resources without copy drift |
| `app/src/main/ic_launcher-web.png`, `res/mipmap-*/ic_launcher.png` | Launcher artwork | Retain all launcher image assets |
| `AndroidManifest.xml` | INTERNET permission, launcher and image Activities, Glide metadata | Retain internet permission/launcher; remove viewer Activity and Glide metadata when migrated; keep only needed platform XML |
| `ExampleUnitTest.java`, `ExampleInstrumentedTest.java` | Placeholder tests | Replace with behavior-focused unit/instrumentation/Compose tests |

## Migration Phases

1. **Characterize behavior**: Add deterministic JSON/image URL/sort/filter/preference fixtures and record screen states, translations, and navigation behavior before changing implementation. Verify current Gradle/JDK baseline builds.
2. **Enable Kotlin and Compose alongside Java**: Add compatible plugins/dependencies, AndroidX/test setup, Compose theme and a Compose host without changing app behavior. Confirm build and Compose test harness.
3. **Introduce data/domain boundaries**: Add immutable Kotlin models, mapper, sort/filter logic, remote source/repository, error/version states, and migrated preferences. Keep old screens temporarily while proving new layer against characterization tests.
4. **Migrate album list and grid (US1)**: Replace Fragments/adapters and main host with Compose destinations, verify list/grid/navigation parity, and remove only the replaced legacy UI components.
5. **Migrate fullscreen viewer (US2)**: Prototype Coil thumbnail/full-size loading and progress first; implement Compose paging/zoom/pan/fullscreen; verify gesture arbitration, page index, lifecycle cancellation, and cache/error behavior before removing `ImageActivity`, `ImageAdapter`, PhotoView, and progress widgets.
6. **Migrate discovery/settings (US3)**: Implement toolbar title/search behavior, live name/tag filtering, four sort choices, drawer header, preference migration, and English/Polish UI.
7. **Migrate loading, refresh, and restoration (US4)**: Implement loading/error/retry and resume version checks, null-safe version behavior, navigation/back restoration, saved-state handling, and in-flight work ownership.
8. **Remove legacy surface and verify parity**: Remove Java classes, XML layouts/menu/style-only resources, old libraries and manifest metadata only after reference scans and tests confirm no dependencies remain. Keep platform XML and shared assets as needed. Run full unit/instrumentation/Compose suite and build release/debug variants.

Each phase ends with a build plus the narrowest relevant unit/UI test suite. Do not start viewer migration before the Compose pager/zoom/progress proof of concept passes.

## Project Structure

### Documentation (this feature)

```text
specs/001-gallery-modernization/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── gallery-service.md
├── checklists/
│   └── requirements.md
└── tasks.md
```

### Source Code (target structure)

```text
app/src/main/
├── AndroidManifest.xml
├── java/eu/kliq/gallery/
│   ├── MainActivity.kt
│   ├── GalleryApplication.kt
│   ├── data/
│   │   ├── images/ImageProgressTracker.kt
│   │   ├── preferences/GalleryPreferencesDataStore.kt
│   │   ├── remote/GalleryDto.kt
│   │   ├── remote/GalleryRemoteDataSource.kt
│   │   └── repository/DefaultGalleryRepository.kt
│   ├── domain/
│   │   ├── model/Album.kt
│   │   ├── model/GalleryImage.kt
│   │   ├── model/AlbumSortOrder.kt
│   │   ├── AlbumCatalog.kt
│   │   └── repository/GalleryRepository.kt
│   └── ui/
│       ├── GalleryApp.kt
│       ├── navigation/GalleryNavHost.kt
│       ├── albums/AlbumsScreen.kt
│       ├── albums/AlbumsViewModel.kt
│       ├── album/AlbumImagesScreen.kt
│       ├── album/AlbumImagesViewModel.kt
│       ├── viewer/FullscreenViewerScreen.kt
│       ├── viewer/ViewerViewModel.kt
│       ├── components/GalleryDrawer.kt
│       └── theme/{Color,Theme,Type}.kt
├── res/values/strings.xml
├── res/values-pl/strings.xml
└── res/mipmap-*/ic_launcher.png

app/src/test/java/eu/kliq/gallery/
├── data/GalleryRepositoryTest.kt
├── domain/AlbumFilteringTest.kt
├── domain/AlbumSortingTest.kt
└── data/GalleryVersionRefreshTest.kt

app/src/androidTest/java/eu/kliq/gallery/
├── ui/AlbumsNavigationTest.kt
├── ui/SearchAndSortTest.kt
├── ui/LoadingRetryTest.kt
├── ui/FullscreenViewerTest.kt
├── data/AlbumMappingTest.kt
└── data/LegacyPreferencesMigrationTest.kt

app/src/androidTest/assets/gallery/
└── catalog-fixtures.json
```

**Structure Decision**: Retain the existing single `:app` module. Organize by data/domain/UI responsibility and screen feature without introducing multi-module build complexity. Names are a target proposal; implementation may consolidate tiny files while retaining these boundaries.

## Complexity Tracking

No unjustified complexity. The progress tracker is narrowly required to retain an existing user-visible feature after moving from Glide targets to Compose. No new backend, database, DI framework, or module split is planned.
