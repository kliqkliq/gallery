# Data Model: Gallery application modernization

These are application/domain concepts derived from `GalleryManager`, `JsonItem`, and the current remote JSON contract. This is not a backend schema change.

## Entities

### GalleryYearDto

Transport representation of one year-group item in the static `data.json` catalog object.

| Field | Type/constraint | Existing behavior |
|---|---|---|
| `year` | Required string | Passed to each album mapper as its displayed date and image-object key prefix. |
| `albums` | List of `AlbumDto` | Albums nested under this year. |

The catalog is fetched from `https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/data.json`. The separate version request remains at its existing URL, `https://kliq.eu/galeria/version`; this R2 object URL does not imply other API paths are available on R2.

### AlbumDto

Transport representation of one album nested under a year.

| Field | Type/constraint | Existing behavior |
|---|---|---|
| `name` | Required string | Used for display and combined with year for image-object keys. Missing/blank names are skipped. |
| `landscape` | Optional list of image identifiers | Combined with the other orientation lists, then sorted lexicographically. |
| `portrait` | Optional list of image identifiers | Combined with the other orientation lists, then sorted lexicographically. |
| `square` | Optional list of image identifiers | Combined with the other orientation lists, then sorted lexicographically. |

### Album

Immutable in-app representation after mapping a valid DTO.

| Field | Type | Constraints/behavior |
|---|---|---|
| `name` | String | Non-null; preserves server display text. |
| `date` | String | Year supplied by the enclosing year group. |
| `imageNames` | List of String | Non-empty; combines orientation arrays and sorts lexicographically. |
| `tags` | List of String | Empty; the new payload contains no tags. |
| `coverImageName` | String | Selected from `imageNames` once per successful data load; stable for recomposition. |

### GalleryImage

One album image with derived request paths.

| Field | Type | Constraints/behavior |
|---|---|---|
| `albumName` | String | Parent album display name. |
| `imageName` | String | Exact filename/base path from the ordered album list. |
| `basePath` | String | R2 origin + `/img/{year}{album name}{image identifier}`. |
| `thumbnailUrl` | String | `basePath + ".w320.jpg"`; exact form e.g. `/img/201600IMG_1151.w320.jpg`. |
| `fullImageUrl` | String | `basePath + ".w2048.jpg"`; exact form e.g. `/img/201600IMG_1151.w2048.jpg`. |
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
