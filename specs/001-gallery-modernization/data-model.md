# Data Model: Gallery application modernization

These are application/domain concepts derived from `GalleryManager`, `JsonItem`, and the current remote JSON contract. This is not a backend schema change.

## Entities

### AlbumDto

Transport representation of one item in `data_v2.json`.

| Field | Type/constraint | Existing behavior |
|---|---|---|
| `name` | Required string | Used for display, filtering, album lookup, and URL encoding. A missing/null name is invalid input and must not crash rendering. |
| `date` | Nullable string in transport; default `"2007-01-01"` when absent | Displayed as supplied; compared lexicographically for date sorting. Existing data uses sortable date strings. |
| `images` | Required list of image-name strings | Sorted lexicographically before display. Empty/missing lists cannot provide a cover or viewer item and must be rejected/omitted as invalid album data rather than indexed. |
| `tags` | Optional list of strings | Searchable case-insensitively when present. |

`url` and `albumImage` are not input-contract fields; they are derived by the legacy app and must remain derived values rather than becoming required server fields.

### Album

Immutable in-app representation after mapping a valid DTO.

| Field | Type | Constraints/behavior |
|---|---|---|
| `name` | String | Non-null; preserves server display text. |
| `date` | String | Defaults to `"2007-01-01"` if omitted from input. |
| `imageNames` | List of String | Non-empty; lexicographically ordered as the current implementation. |
| `tags` | List of String | Empty when absent/null; retains supplied order and text. |
| `encodedAlbumPath` | String | Derived from `/albums/` plus URI-encoded `name`; never sourced from a response field. |
| `coverImageName` | String | Selected from `imageNames` once per successful data load; stable for recomposition. |

### GalleryImage

One album image with derived request paths.

| Field | Type | Constraints/behavior |
|---|---|---|
| `albumName` | String | Parent album display name. |
| `imageName` | String | Exact filename/base path from the ordered album list. |
| `basePath` | String | `encodedAlbumPath + "/" + imageName`. |
| `thumbnailUrl` | String | `basePath + ".thumbnail"`; preserve current endpoint suffix. |
| `fullImageUrl` | String | `basePath + ".jpg"`; preserve current endpoint suffix. |
| `index` | Int | Zero-based position in the sorted album image list; viewer opens at the tapped index. |

### AlbumSortOrder

| Value | Legacy persisted integer | Comparison |
|---|---:|---|
| `DATE_ASC` | 101 | Date ascending |
| `DATE_DESC` | 102 | Date descending; default |
| `NAME_ASC` | 201 | Name ascending |
| `NAME_DESC` | 202 | Name descending |

Unknown persisted integers map to `DATE_DESC`. Comparison semantics are the current string comparisons; do not introduce locale collation/date parsing in this migration.

### GalleryPreferences

| Field | Type | Legacy source/default |
|---|---|---|
| `sortOrder` | `AlbumSortOrder` | `gallery_prefs` / `sorting-type-key`; default integer `102` |
| `showImageDownloadProgress` | Boolean | `gallery_prefs` / `show-progress-bar-key`; default `true` |

DataStore migration must be idempotent and preserve both values if present.

### GalleryLoadState

User-visible catalog states:

- `Loading`: initial fetch or explicit retry/refresh in progress.
- `Content`: valid non-empty albums plus current query and sort order.
- `Error`: existing data-fetch error state and retry action.

A version check is independent of initial catalog rendering. Null/failed version results do not crash, clear valid content, or initiate a refresh. A changed non-null version triggers the same album data fetch as today.

### ImageDownloadProgress

Request-scoped state, not persistent:

| Field | Type | Semantics |
|---|---|---|
| `imageUrl` | String | Full-size image request key. |
| `bytesRead` | Long | Bytes consumed from network response body. |
| `contentLength` | Long? | Null/unknown when the server does not provide a positive length. |
| `fraction` | Float? | `bytesRead / contentLength` clamped to 0..1 when length is known; null for indeterminate/unknown. |

Progress is emitted only for actual network transfer when the display preference is enabled. Cache hits have no determinate network progress. Progress is removed on success, failure, cancellation, page disposal, or request replacement.

## Relationships and State Transitions

- One `Album` has one or more ordered `GalleryImage` entries.
- An album-list route can select one `Album`; its image-grid route can select one image index for the viewer route.
- `AlbumSortOrder` and progress preference are global application preferences.
- `GalleryLoadState` transitions `Loading → Content` on valid data, `Loading → Error` on failed/invalid data, and `Error → Loading` on retry.
- `VersionSnapshot` is opaque server text. A null result has no state transition; the first non-null result establishes the current value; a later different non-null result requests a catalog refresh.
- Search is transient screen state. It filters by case-insensitive substring in album name or any tag and does not change the stored source album list.
