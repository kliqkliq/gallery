# Feature Specification: Gallery application modernization

**Feature Branch**: `001-gallery-modernization`  
**Created**: 2026-12-09  
**Status**: Implemented; final parity validation and HTTPS backend verification remain  
**Input**: Modernize the existing Android gallery while preserving its user-visible behavior and consuming the updated year-grouped gallery payload.

## User Scenarios & Testing

### User Story 1 - Browse albums and images (Priority: P1)

As a gallery user, I can browse the available albums, open an album, and see its images so I can find the content I want to view.

**Why this priority**: Album and image browsing is the central purpose of the app and is a usable increment without search, settings, or viewer refinements.

**Independent Test**: Load a representative album-list fixture, open one image-only album tile, and verify its ordered thumbnail grid and selected-image position.

**Acceptance Scenarios**:

1. **Given** year-grouped album data has loaded, **When** I open the app, **Then** I see albums ordered newest-first by year by default, with each album's name, year, and one image selected as its cover.
2. **Given** an album is visible, **When** I select it, **Then** I see its images as a thumbnail grid in the same filename order as the current app.
3. **Given** the image grid is visible, **When** I select an image, **Then** the fullscreen viewer opens at the corresponding image.
4. **Given** I am viewing an album, **When** I navigate back, **Then** I return to the album list and the album list remains in its prior order and search state.
5. **Given** I view album or image thumbnails, **When** the screen size changes, **Then** thumbnails remain square and center-cropped while the grid adapts to the available width.

### User Story 2 - View and navigate full-size images (Priority: P1)

As a gallery user, I can view a selected image fullscreen, swipe between images, zoom in with a pinch, and see download progress when that setting is enabled.

**Why this priority**: Full-size viewing is the primary outcome of browsing and contains the most behaviorally sensitive interaction in the migration.

**Independent Test**: Open a multi-image fixture at a nonzero index; verify fullscreen display, adjacent-page swipes, pinch zoom and pan, progress visibility, and back navigation.

**Acceptance Scenarios**:

1. **Given** I select an image at index N, **When** the fullscreen viewer opens, **Then** image N is shown on a black, fullscreen background.
2. **Given** the viewer is at image N, **When** I swipe horizontally while the image is not zoomed, **Then** the adjacent image is shown and the page index changes by one.
3. **Given** an image is displayed, **When** I pinch to zoom, **Then** the image scales and can be panned without unintended page changes; moving to another page gives that page its own usable image transform.
4. **Given** download progress is enabled and a full-size image is fetched from the network with a known content length, **When** bytes arrive, **Then** a percentage progress indicator is shown and hidden when image delivery finishes.
5. **Given** progress is disabled, an image is served from cache, or the response length is unknown, **When** the image is displayed, **Then** no incorrect determinate percentage is shown.
6. **Given** the viewer is open, **When** I use system back, **Then** the viewer closes and returns to the same album grid.

### User Story 3 - Search, sort, and configure the gallery (Priority: P2)

As a gallery user, I can find albums by name, choose an album sort order, and toggle image download progress from the navigation drawer.

**Why this priority**: These controls improve discovery and preserve existing preferences, but browsing remains useful without them.

**Independent Test**: Use year-grouped fixtures containing matching and nonmatching album names; exercise all four sort options, close/reopen the app, and verify persisted settings.

**Acceptance Scenarios**:

1. **Given** the album list is visible, **When** I enter a query, **Then** matching album names are shown as the query changes, without duplicate albums.
2. **Given** albums have different names and dates, **When** I choose each of the four sort orders, **Then** albums appear in ascending/descending name/date order and the selected option is indicated.
3. **Given** I choose a sort order or change the progress setting, **When** I restart the app, **Then** both preferences retain their saved values.
4. **Given** I open the drawer, **When** I inspect its header and controls, **Then** I see the app/version and existing author/email text, sorting options, and the progress switch in the existing English or Polish localization.
5. **Given** a search query is active, **When** I close search or return from an album, **Then** the toolbar title, query, and focus/visibility behavior match the existing screen flow.
6. **Given** I scroll the album list, **When** the app bar collapses and I return to the top-level list, **Then** the toolbar responds to scrolling and expands on return as before.

### User Story 4 - Handle loading, refresh, and restoration (Priority: P2)

As a gallery user, I receive clear feedback when gallery data cannot be loaded, can retry, and do not lose the current gallery context during ordinary system recreation.

**Why this priority**: Reliable failure handling and state restoration are necessary for parity with the existing retry/version-refresh flow and Android lifecycle.

**Independent Test**: Simulate successful, empty, malformed, and failed responses; exercise retry, version changes, and app/process recreation from list, album, and viewer.

**Acceptance Scenarios**:

1. **Given** initial data is loading, **When** the request is pending, **Then** the app does not show stale or fabricated album content.
2. **Given** the data request fails, returns empty data, or contains invalid JSON, **When** loading completes, **Then** the existing data-fetch error message and retry action are shown.
3. **Given** the error state is visible, **When** I select retry and the request succeeds, **Then** the album list is restored.
4. **Given** a version check fails or returns no value, **When** the check completes, **Then** the app remains usable and does not crash or trigger an invalid refresh.
5. **Given** a successful version check differs from the previously stored version, **When** the app resumes, **Then** album data is fetched again using the existing endpoint and content contract.
6. **Given** the system recreates the app, **When** state is restored, **Then** the current album/viewer context and relevant user preferences are preserved without unnecessary duplicate requests during screen redraws.

### Edge Cases

- Year-grouped payload is null, empty, malformed, or contains an album with no images; do not crash or index an empty image list.
- The new catalog has no tags field; name filtering remains available.
- An image filename, album name, date, or tag contains mixed case, spaces, or non-ASCII characters; filtering and URL encoding retain existing semantics.
- Search has no matches, is cleared, or contains only whitespace.
- Sort order is absent or contains an unrecognized persisted integer; use the existing newest-first default.
- Request fails, is cancelled, has an unknown/zero content length, or is satisfied from cache; progress is hidden or indeterminate rather than producing invalid percentages.
- The user rapidly swipes between pages while requests are loading or zoomed; progress and transform state remain associated with the correct image.
- The user presses back while the drawer is open, in the album grid, or in the fullscreen viewer; close/pop the expected layer in that order.
- App recreation occurs while fetching or with an album/viewer route active; avoid duplicate refreshes and invalid selected indices.
- A device is below the support floor selected for the modernized application.

## Requirements

### Functional Requirements

- **FR-001**: The application MUST provide an album overview grid, an album image grid, and a fullscreen image viewer with the existing navigation sequence.
- **FR-002**: Each album MUST display its name, year, and one image from that album as its cover; image identifiers combined from `landscape`, `portrait`, and `square` MUST be ordered lexicographically.
- **FR-003**: The album list MUST support newest-first, oldest-first, name A–Z, and name Z–A ordering, with newest-first as the fallback/default.
- **FR-004**: Album search MUST match album names as the user types, and clearing the query MUST restore all albums in the active sort order. The current payload has no tags field.
- **FR-005**: Selecting a grid thumbnail MUST open the fullscreen viewer at that exact image; the viewer MUST support horizontal paging, pinch zoom, and panning while zoomed.
- **FR-006**: The viewer MUST retain a black fullscreen presentation and return to the same album grid when dismissed.
- **FR-007**: The viewer MUST show download percentage only when enabled and when a network response provides meaningful determinate progress; it MUST hide progress after image delivery.
- **FR-008**: The navigation drawer MUST contain the app identity/version, existing author/email text, all sort choices, and the persisted progress display setting.
- **FR-009**: Sort order and progress visibility MUST remain persisted, retaining the user's existing saved values.
- **FR-010**: Initial data loading, invalid/empty data failure, retry, and version-triggered refresh MUST retain the current user-visible flow.
- **FR-011**: Failed or null version checks MUST NOT crash the app or cause an invalid data refresh.
- **FR-012**: The catalog MUST be fetched from the supplied static R2 object URL and parsed as year-grouped `year`/`albums` payload. Thumbnails use `/img/{year}{album name}{image identifier}.w320.jpg` and full-size images use `/img/{year}{album name}{image identifier}.w2048.jpg`. When a full-size request fails, the viewer MUST display the thumbnail rather than remain blank. The R2 endpoint MUST NOT be treated as an API for unspecified paths.
- **FR-013**: Existing English and Polish user-visible strings MUST remain available; layout replacement MUST NOT silently drop or relabel current controls.
- **FR-014**: Back navigation MUST close the open drawer before leaving the current screen and MUST return from viewer to grid and grid to albums.
- **FR-015**: Album, search, sort, selected image, and relevant in-flight UI state MUST be restored consistently across normal configuration changes and process recreation without unnecessary duplicate requests.

- **FR-016**: Album and image screens MUST retain the current dark visual palette, square thumbnail presentation, and toolbar response to scrolling.

### Key Entities

- **Album**: A gallery grouping with a name, date, ordered image names, optional tags, encoded album path, and selected cover image.
- **GalleryImage**: An image identifier within a year-grouped album, represented by derived R2 thumbnail and full-size object URLs.
- **GalleryPreferences**: The selected sort order and whether image-download progress is shown.
- **Gallery presentation**: User-visible data/loading/error state, filtered albums, selected album, current viewer index, and current image progress.
- **VersionSnapshot**: The opaque gallery version value compared with the last observed value to decide whether to refresh.

## Success Criteria

### Measurable Outcomes

- **SC-001**: All four user stories' acceptance scenarios pass on every declared supported Android device or emulator.
- **SC-002**: For a fixed fixture, album membership, image order, all four sort orders, and name/tag search results match the legacy implementation exactly.
- **SC-003**: No service-side change is required, and deterministic fixtures cover every existing type of fetched gallery content.
- **SC-004**: A user can select any grid image and reach that image in the viewer on the first attempt in 100% of tested fixture indices, including index zero and the last index.
- **SC-005**: Viewer interaction tests demonstrate horizontal paging at base scale, pinch zoom/pan while zoomed, and correct progress visibility for network, cache, disabled, and unknown-length cases.
- **SC-006**: Existing saved sort/progress preferences are read correctly after migration, and subsequent changes survive app restart.
- **SC-007**: Empty/malformed data and failed/null version responses produce the defined UI state without an uncaught exception.
- **SC-008**: English and Polish resources cover every visible migrated label/action present in the legacy app.

## Assumptions

- This is a single-app gallery with no authentication, user-generated content, or new server API.
- The catalog is the static object `https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/data.json` and contains year groups with album orientation lists. Image objects are served from the same public R2 origin. The existing version endpoint is separate; its current response is parked HTML and its failures are ignored.
- Image object key construction is based on the provided example URL; object availability is not verified by the Android client tests.
- Album cover selection remains one random image per album per successful data load; recomposition must not rerandomize it.
- The user-visible Polish and English strings are preserved verbatim unless the owner explicitly approves copy corrections separately.
