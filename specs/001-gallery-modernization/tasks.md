# Tasks: Gallery application modernization

**Input**: Design documents in `specs/001-gallery-modernization/`  
**Prerequisites**: [spec.md](spec.md), [plan.md](plan.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/gallery-service.md](contracts/gallery-service.md), [quickstart.md](quickstart.md)

**Organization**: Tasks are ordered by shared setup/foundations, then the four user stories in `spec.md`. Tests are included because regression testing was explicitly requested. Each story checkpoint is buildable and independently testable after prerequisites.

## Execution Tracking

The migration has been implemented. Completed task descriptions reflect the actual consolidated implementation, which places most UI/navigation in `ui/GalleryApp.kt` and repository/mapping behavior in `data/GalleryRepository.kt` rather than the originally proposed file-by-file decomposition. Unchecked items are remaining validation gaps or deployment gates.

## Phase 1: Setup and Characterization

**Purpose**: Establish current behavior as testable reference before source migration.

- [x] T001 [P] Characterize date defaults, ordering, four sort modes, name/tag filtering, and empty queries in Kotlin tests at `app/src/test/java/eu/kliq/gallery/domain/AlbumCatalogTest.kt`
- [x] T002 [P] Cover API paths, response failures, year-grouped DTO mapping, and image object URLs in repository/mapping tests
- [x] T003 Use deterministic MockWebServer responses and in-memory UI fakes instead of external catalog fixtures
- [x] T004 Record migration validation scenarios and existing visible behavior in `specs/001-gallery-modernization/quickstart.md`

**Checkpoint**: Existing Java build passes and characterization tests describe current outcomes before refactoring.

## Phase 2: Foundational Build and Architecture

**Purpose**: Add Kotlin/Compose foundations and shared data/state structures required by all user stories.

- [x] T005 Add compatible Kotlin/Compose plugins, Compose BOM, Navigation Compose, Lifecycle, coroutines, DataStore, Coil, and AndroidX test dependencies
- [x] T006 Set compile SDK 36, enable AndroidX/Compose, and configure Kotlin/Java 17 compilation
- [x] T007 Set min SDK 23 and target SDK 36; configure HTTPS for the existing API and disable cleartext traffic
- [x] T008 Add immutable album, image, sort, preference, and UI-state models in `app/src/main/java/eu/kliq/gallery/domain/model/GalleryModels.kt`
- [x] T009 Add year-grouped DTO mapping, orientation-list merging, ordering, and R2 image URL derivation in `app/src/main/java/eu/kliq/gallery/data/GalleryRepository.kt`
- [x] T010 Test year/list mapping, ordering, cover membership, and exact R2 object URLs in `app/src/androidTest/java/eu/kliq/gallery/data/AlbumMappingTest.kt`
- [x] T011–T012 Implement suspend repository requests, parsing, error handling, and version retrieval in `app/src/main/java/eu/kliq/gallery/data/GalleryRepository.kt`
- [ ] T013 Expand repository tests for malformed catalogs, changed/unchanged/null versions, and refresh behavior in `app/src/test/java/eu/kliq/gallery/data/GalleryRepositoryTest.kt`
- [x] T014 Add shared application dependencies in `app/src/main/java/eu/kliq/gallery/GalleryApplication.kt` and register the Application in the manifest
- [x] T015 Define the Compose dark theme in `app/src/main/java/eu/kliq/gallery/ui/GalleryApp.kt`
- [x] T016 Implement all Compose navigation destinations in `app/src/main/java/eu/kliq/gallery/ui/GalleryApp.kt`
- [x] T017 Convert the launcher to `ComponentActivity` and host Compose in `app/src/main/java/eu/kliq/gallery/MainActivity.kt`

**Checkpoint**: Kotlin/Compose build succeeds, existing domain characterization is covered, and the Compose host/navigation foundation launches without changing the backend contract.

## Phase 3: User Story 1 - Browse albums and images (Priority: P1)

**Goal**: Browse albums, open an album grid, and launch the selected image at its matching index.

**Independent Test**: With a fixed repository fixture, verify image-only album tiles, sorted filename thumbnails, selected image index, and back navigation.

### Tests for User Story 1

- [x] T018 [P] [US1] Add Compose navigation test for album list → selected album grid → viewer → back in `app/src/androidTest/java/eu/kliq/gallery/ui/AlbumsNavigationTest.kt`
- [x] T019 [P] [US1] Verify image order and tapped image index in `app/src/androidTest/java/eu/kliq/gallery/ui/AlbumsNavigationTest.kt`

### Implementation for User Story 1

- [x] T020 [US1] Implement gallery state and events in `app/src/main/java/eu/kliq/gallery/ui/albums/AlbumsViewModel.kt`
- [x] T021 [P] [US1] Implement album tiles and adaptive `LazyVerticalGrid` in `app/src/main/java/eu/kliq/gallery/ui/GalleryApp.kt`
- [x] T022 [US1] Reuse the shared `AlbumsViewModel` for selected-album image state (no separate grid ViewModel required)
- [x] T023 [US1] Implement the Coil image grid with stable image keys in `app/src/main/java/eu/kliq/gallery/ui/GalleryApp.kt`
- [x] T024 [US1] Connect album/grid destinations and preserve the tapped image index in `app/src/main/java/eu/kliq/gallery/ui/GalleryApp.kt`
- [x] T025 [US1] Implement sorting and filtering in `app/src/main/java/eu/kliq/gallery/domain/model/GalleryModels.kt` and test in `AlbumCatalogTest.kt`

**Checkpoint**: Album list → album grid → selected-image route works with fixture data and the story tests pass.

## Phase 4: User Story 2 - View and navigate full-size images (Priority: P1)

**Goal**: Replace the legacy fullscreen Activity/pager/PhotoView with Compose paging, zoom/pan, and progress.

**Independent Test**: Open a nonzero index, verify black fullscreen rendering, base-scale paging, pinch/pan while zoomed, progress states, and return to the same grid.

### Tests for User Story 2

- [x] T026 [P] [US2] Verify nonzero viewer index, paging, pinch zoom, zoomed-swipe arbitration, and back navigation in `app/src/androidTest/java/eu/kliq/gallery/ui/AlbumsNavigationTest.kt`
- [x] T027 [P] [US2] Test byte-progress calculation, unknown lengths, completion, cancellation, and request-key isolation in `app/src/test/java/eu/kliq/gallery/data/ImageProgressTrackerTest.kt`
- [x] T028 [P] [US2] Document viewer gesture validation in `specs/001-gallery-modernization/quickstart.md`

### Implementation for User Story 2

- [x] T029 [US2] Verify pager/zoom/pan gesture arbitration on an API 33 device with Compose UI testing
- [x] T030 [US2] Implement request-keyed OkHttp response-body progress Flow with bounded values and cleanup in `app/src/main/java/eu/kliq/gallery/data/ImageProgressTracker.kt`
- [x] T031 [US2] Implement image content, per-image transform state, horizontal pager, and viewer in `app/src/main/java/eu/kliq/gallery/ui/GalleryApp.kt`
- [x] T032 [US2] Collect image progress with lifecycle-aware state collection in the Compose viewer
- [x] T033 [US2] Apply black fullscreen rendering, status-bar handling, and route argument restoration
- [x] T034 [US2] Remove legacy image Activity, pager adapter, and manifest declaration

**Checkpoint**: Viewer passes Compose tests and manual pinch/pan/paging verification on an API 23+ device before legacy viewer dependencies are removed.

## Phase 5: User Story 3 - Search, sort, and configure the gallery (Priority: P2)

**Goal**: Retain live name/tag search, all four sort options, drawer content, and persisted sort/progress settings.

**Independent Test**: Exercise every sort mode and name/tag search against a fixed fixture; verify drawer content, preference migration, and restart persistence.

### Tests for User Story 3

- [ ] T035 [P] [US3] Add Compose UI tests for live name/tag search, search close behavior, and sort selection
- [x] T036 [P] [US3] Test SharedPreferences-to-DataStore migration, legacy values, defaults, and idempotence in `app/src/androidTest/java/eu/kliq/gallery/data/LegacyPreferencesMigrationTest.kt`
- [ ] T037 [P] [US3] Add English/Polish resource coverage assertions for drawer and toolbar labels

### Implementation for User Story 3

- [x] T038 [US3] Implement Preferences DataStore migration and preserve legacy keys/defaults in `app/src/main/java/eu/kliq/gallery/data/GalleryPreferencesStore.kt`
- [x] T039 [US3] Implement case-insensitive name/tag filtering and all four sort comparisons in `app/src/main/java/eu/kliq/gallery/domain/model/GalleryModels.kt`; verify in `AlbumCatalogTest.kt`
- [x] T040 [US3] Implement Compose drawer header, sort options, and progress toggle in `app/src/main/java/eu/kliq/gallery/ui/GalleryApp.kt`
- [x] T041 [US3] Add toolbar search state/actions and connect filtering in `app/src/main/java/eu/kliq/gallery/ui/GalleryApp.kt` and `AlbumsViewModel.kt`
- [x] T042 [US3] Preserve English and Polish localized strings in `app/src/main/res/values/strings.xml` and `app/src/main/res/values-pl/strings.xml`
- [x] T043 [US3] Connect DataStore values to drawer controls and viewer progress preference

**Checkpoint**: Every sort/search/persistence scenario passes, and both locales preserve existing copy and controls.

## Phase 6: User Story 4 - Loading, refresh, and restoration (Priority: P2)

**Goal**: Preserve loading/error/retry/version-refresh behavior, null safety, and current gallery context across recreation.

**Independent Test**: Use deterministic success/failure/version responses and recreate the Activity on list, album, and viewer routes; verify state, no crash, and correct refresh behavior.

### Tests for User Story 4

- [ ] T044 [P] [US4] Add Compose tests for loading, malformed/empty errors, retry success, and visible error text
- [ ] T045 [P] [US4] Add ViewModel tests for first/unchanged/changed/null/failed version checks and refresh timing
- [ ] T046 [P] [US4] Add recreation tests for active query, selected album, viewer index, and navigation state

### Implementation for User Story 4

- [x] T047 [US4] Implement loading/content/error/retry Compose states and retry action in `GalleryApp.kt` and `AlbumsViewModel.kt`
- [x] T048 [US4] Implement lifecycle-aware version checking on resume and changed-version catalog refresh in `MainActivity.kt` and `AlbumsViewModel.kt`
- [x] T049 [US4] Preserve search query in saved state and route/viewer index in Navigation Compose arguments/back stack
- [ ] T050 [US4] Test changed-version refresh failure, visible error, and retry outcome

**Checkpoint**: Failures and null version values do not crash; retry/refresh and recreation tests pass.

## Phase 7: Polish and Legacy Removal

**Purpose**: Remove obsolete code/resources/dependencies after parity and verify final application-wide behavior.

- [x] T051 Remove obsolete Glide metadata and configure the Compose launcher and internet/security settings in the manifest
- [x] T052 Remove legacy Activities, Fragments, adapters, gallery manager, JSON helpers/models, and Glide modules
- [x] T053 Remove replaced XML screen layouts, drawer menu, and unreferenced View-only resources
- [x] T054 Remove Support Library, old Glide, PhotoView, NumberProgressBar, and unused repositories/dependencies
- [x] T055 Remove placeholder package smoke tests; retain meaningful Kotlin unit/instrumentation suites
- [x] T056 Run unit, connected Compose UI, debug/release builds, and source/resource legacy-reference audit
- [x] T057 Verify `data.json` returns JSON over HTTPS and keep the unavailable version endpoint as a separate, ignored refresh dependency
- [x] T058 Parse year-grouped albums and assert thumbnail/full-size R2 image object URLs; keep version checking separate from the catalog object
- [x] T059 Parse `landscape`, `portrait`, and `square` image lists and construct `/img/{year}{album}{image}` image keys with `.w320.jpg` thumbnails

## Dependencies and Execution Order

### Phase Dependencies

- **Setup and Characterization (Phase 1)**: No migration dependency; must pass before changing logic/UI.
- **Foundational (Phase 2)**: Depends on characterization; blocks every user story.
- **US1 (Phase 3)**: Depends on foundations; delivers the browse-to-grid vertical slice.
- **US2 (Phase 4)**: Depends on US1's selected image index and navigation route. Viewer prototype must pass before legacy viewer removal.
- **US3 (Phase 5)**: Depends on US1 album list and shared state/repository. Search/sort/prefs tests can be prepared in parallel after foundations.
- **US4 (Phase 6)**: Depends on the repository and the relevant screen routes; complete before removal/polish.
- **Polish (Phase 7)**: Depends on all four stories and the full parity test suite.

### User Story Dependencies

- **US1 (P1)**: Independent after Phase 2; recommended MVP.
- **US2 (P1)**: Requires US1's image selection/index route; independently testable with fixture albums.
- **US3 (P2)**: Requires album list and shared repository; can be developed after US1.
- **US4 (P2)**: Cross-cuts repository and screen state; requires the relevant destinations from US1/US2.

### Parallel Opportunities

- T001–T003 can be authored in parallel; run the characterization tests after fixtures exist.
- T008 and T009 can proceed in parallel; T010 follows both.
- T018/T019 test files can proceed in parallel; T020/T021 and T022 are separate screen/model files after foundation.
- T026–T028 can proceed in parallel; T030 progress tracking and T029 gesture proof are separate concerns.
- T035–T037 can proceed in parallel; localization and preference code should not be edited concurrently in the same files without coordination.
- T044–T046 can proceed in parallel; story implementation remains gated by those regressions.
- Legacy removal tasks are sequential: update the manifest, remove code, remove unreferenced resources, then remove dependencies.

## Parallel Example: User Story 2

```text
Task: Add Compose viewer interaction tests in app/src/androidTest/java/eu/kliq/gallery/ui/FullscreenViewerTest.kt
Task: Add image byte-progress unit tests in app/src/test/java/eu/kliq/gallery/data/ImageProgressTrackerTest.kt
Task: Add device gesture verification steps in specs/001-gallery-modernization/quickstart.md
```

## Implementation Strategy

### MVP First

Complete characterization and foundations, then deliver **US1** (browse albums → image grid → exact selected index) and validate it independently. Do not start with the higher-risk viewer implementation.

### Incremental Delivery

After US1 passes, prototype and deliver US2 with manual gesture verification; then add US3 search/sort/preferences and US4 loading/refresh/restoration. Remove legacy classes and libraries only after each replacement's tests pass.

### Review Gates

1. Verify the proposed API 23 minimum, API 36 target, selected dependency requirements, and current distribution requirements during Phase 2.
2. Verify API and R2 resources independently over HTTPS; the R2 public origin is not an API and does not replace the catalog/version service.
3. Approve the viewer gesture/progress prototype before removing any legacy viewer classes.
4. Review exact AndroidX/Compose/Coil versions and the resolved dependency tree before dependency replacement.
5. Review full test and legacy-reference audit before deleting old source/resources.

## Notes

- Every task uses an explicit checkbox and unique sequential ID; user-story tasks include the matching `[USn]` label.
- Checkmarks represent completed implementation or validation; unchecked tasks identify explicit remaining work.
- `[P]` indicates independent files/actions with no incomplete prerequisite.
- Use target SDK 36 as the planning baseline. Preserve API paths and R2 origin; consume the current year-grouped payload and its provided image-key pattern. Keep API and R2 origins separate; do not add cleartext exceptions or HTTP fallback.
- The project now uses Compose with Kotlin and contains no legacy XML screen layouts or Java app sources. Existing unchecked UI/lifecycle tests and live HTTPS verification remain required before claiming complete parity.
