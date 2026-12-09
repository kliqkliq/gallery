# Research: Gallery application modernization

**Feature**: [spec.md](spec.md)  
**Date**: 2026-12-09

This design research is constrained to the existing repository, its pinned Gradle modernization, and the requirement to preserve the app's behavior and backend. Exact library versions are intentionally left to implementation-time compatibility verification against the Android Studio/SDK environment.

## Decisions

### Single-module MVVM with repository boundary

- **Decision**: Keep one Android app module. Use immutable Kotlin domain models, a repository for gallery/version data, screen ViewModels exposing `StateFlow`, and Compose UI that renders state and emits events. Supply dependencies through a small application-level provider.
- **Rationale**: The app has a small local surface and one remote data source. This separates blocking I/O, legacy business rules, UI state, and rendering without adding a module graph, DI framework, or boilerplate use-case layer.
- **Alternatives considered**: Preserve `GalleryManager` as a stateful UI callback holder (retains lifecycle coupling and mutable lists); introduce a full Clean Architecture/use-case layer or Hilt (unjustified for current scope).

### Compose and Navigation Compose

- **Decision**: Use Compose Material 3/Foundation for the app-owned screens, lazy album/image collections, drawer and toolbar controls, and Navigation Compose for albums → album images → fullscreen viewer.
- **Rationale**: Replaces the actual legacy Views, supports state-driven rendering, and models the existing back-stack flow explicitly.
- **Alternatives considered**: Keep Activities/Fragments and embed isolated ComposeViews (temporary incremental bridge only); use one manually switched screen flag (less robust deep/back-stack handling).

### Minimum SDK 23, target SDK 36, and HTTPS catalog/storage endpoints

- **Decision**: The owner has approved dropping support for older devices and raising both SDK levels. Use min SDK 23 and target/compile SDK 36 as the planning baseline, then verify selected library requirements and current distribution-policy requirements during implementation. Fetch the catalog from the supplied R2 `data.json` object and images from their R2 object paths. Keep the version request separate; no replacement version URL has been supplied.
- **Rationale**: API 23 is a practical modern floor that exceeds Compose's API 21 baseline while retaining reasonable device coverage; targeting API 36 allows the app to adopt current platform behavior rather than carrying forward the legacy target.
- **Alternatives considered**: Keep API 16 support (incompatible with a full Compose UI); use the Compose minimum of API 21 (unnecessary legacy coverage for this project); retain target SDK 25 (preserves permissive legacy networking defaults but postpones platform modernization).
- **Risk/mitigation**: Devices below API 23 will no longer install the app. The supplied R2 catalog object is verified as JSON; version endpoint availability remains unresolved. Do not assume the public bucket serves unspecified API paths. Do not add a cleartext exception or permit HTTP fallback.

### Existing backend through shared OkHttp and Gson

- **Decision**: Retain Gson's JSON field/default semantics and endpoint contract. Use a shared OkHttp client with suspend/IO-dispatched repository calls rather than `AsyncTask`/`HttpURLConnection`; do not introduce Retrofit unless implementation demonstrates a concrete benefit.
- **Rationale**: OkHttp and Gson are already present, and the service is a small fixed set of GET resources. This reduces dependency churn and minimizes risk to request and parsing behavior while allowing cancellation and test injection.
- **Alternatives considered**: Retrofit (convenient typed endpoints but additional dependency and little benefit for three fixed resources); keep `HttpURLConnection` (would duplicate image-network stack and make cancellation/progress coordination harder).

### Coil Compose for image loading; custom progress Flow

- **Decision**: Replace Glide 3 and its View target modules with Coil Compose 2.7.0 using the shared OkHttp 4.12.0 client. Preserve low-resolution `.w320.jpg` thumbnail preview, full-size `.w2048.jpg` loading, and the existing opt-in network byte percentage via a narrowly-scoped OkHttp response-body tracker exposed as request-keyed Flow state.
- **Rationale**: Glide 3's adapters/targets are coupled to `ImageView`, `PagerAdapter`, and the custom View progress module; Coil's Compose integration fits declarative UI. OkHttp response streaming already underpins the old progress feature and can retain the same network-byte semantics.
- **Alternatives considered**: Upgrade Glide and use a View bridge (keeps imperative target lifecycle); use Compose `AsyncImage` without progress (drops an existing feature); add a separate progress SDK (unnecessary).
- **Implementation proof**: Progress is tracked at the shared OkHttp response-body layer and keyed by request URL; unit tests cover bounded progress, unknown lengths, completion, cancellation, and request isolation.

### DataStore migration from existing SharedPreferences

- **Decision**: Use Preferences DataStore and its SharedPreferences migration from `gallery_prefs`; keep the existing keys and map the four integer sort constants without resetting user settings.
- **Rationale**: Avoids a migration that silently discards user choices while modernizing persistence and exposing settings as a Flow.
- **Alternatives considered**: Continue direct SharedPreferences (simpler but callback/lifecycle-oriented); start empty DataStore (breaks preference continuity).

### Fullscreen viewer uses Compose pager and pointer transforms

- **Decision**: Implement fullscreen viewing with Foundation `HorizontalPager`, per-image transform state, and Compose pointer gestures for pinch zoom/pan, backed by Coil.
- **Rationale**: Replaces `ViewPager`, `PhotoView`, `ImageView`, and the separate viewer Activity rather than preserving a legacy View island.
- **Alternatives considered**: Compose pager with `AndroidView(PhotoView)` (lower initial gesture risk but not a full View migration); custom raw touch handling (unnecessary below Compose transform/pager APIs).
- **Implementation proof required**: Prototype swipe at base scale, pan at zoom scale, gesture transition, paging to adjacent content, lifecycle cancellation, and orientation/process recreation. Do not remove the old viewer until all checks pass.

### Preserve logic, refactor only boundaries

- **Decision**: Treat legacy sorting/filtering, URL construction/encoding, random cover selection timing, JSON defaults, localization, retry/version-check rules, preference defaults, and navigation as characterization-test contracts. Refactor code shape while preserving outputs and timing visible to users.
- **Rationale**: The migration's goal is platform/UI/architecture modernization, not a feature or backend redesign.
- **Alternatives considered**: Opportunistic behavior cleanup (risks changing current functionality and makes migration regressions harder to isolate).

## Dependency Disposition

| Existing dependency/component | Planned disposition | Reason |
|---|---|---|
| Android Support AppCompat, Support v4, Design, RecyclerView | Remove after the final corresponding View/Fragment is deleted; use AndroidX/Compose libraries required by target UI | Legacy UI is replaced, not converted one widget at a time |
| ConstraintLayout 1.1.0 | Remove after source/resource reference check | Existing app layouts use CoordinatorLayout/FrameLayout; no Compose need |
| Glide 3.8.0, Glide OkHttp integration 1.5.0, `GlideConfiguration` | Replace with Coil Compose 2.7.0 and retain a tested progress tracker | View-only adapter and custom modules do not serve Compose |
| PhotoView 2.0.0 | Remove after zoom/pan parity tests pass | Compose viewer owns gestures |
| NumberProgressBar 1.4 | Replace with Compose Material progress indicator | View widget cannot be used in the Compose-only screen |
| OkHttp 3.10.0 | Reuse as the common transport, but align/upgrade only as required by the selected Coil integration and current Android support | Current HTTP stack is old; avoid two incompatible clients |
| Gson 2.8.2 | Retain initially and verify fixture parity; update only if required by supported toolchain/security policy | Preserve existing JSON handling and minimize churn |
| JUnit 4.12 / old Support Espresso runner | Keep JUnit 4 test semantics; replace obsolete Support instrumentation stack with AndroidX test and Compose UI testing dependencies | Existing tests are placeholders and current stack predates AndroidX |
| JitPack-only libraries | Remove with their feature dependency; keep JitPack repository only if a remaining selected dependency requires it | Avoid unnecessary repository usage |

## Review Notes

The owner has approved dropping support for older Android devices and modernizing both SDK levels. The proposed API 23 minimum and API 36 target are planning baselines, not a substitute for checking current dependency minimums and distribution requirements when selecting exact tool/library versions. The backend's HTTPS rollout is a deployment dependency; the migrated app should use HTTPS and must not include a cleartext workaround.

## Implementation Status

The catalog is fetched as the static object `https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/data.json`; a GET returned HTTP 200 with `Content-Type: application/json` and the year-grouped payload. The same R2 origin stores image objects at `/img/{year}{album name}{image identifier}.w320.jpg` for thumbnails and `.w2048.jpg` for full-size images; both supplied image object variants returned HTTP 200. The R2 origin is not treated as an API. The separate existing version URL `https://kliq.eu/galeria/version` currently serves parked HTML, so version-triggered refresh remains unavailable and its failure is ignored; a replacement version endpoint has not been supplied. The app manifest sets `usesCleartextTraffic="false"` and there is no network security config or cleartext exception. Implemented library versions are Kotlin 2.2.20, Compose BOM 2025.10.00, Coil Compose 2.7.0, OkHttp 4.12.0, and Gson 2.13.2.
