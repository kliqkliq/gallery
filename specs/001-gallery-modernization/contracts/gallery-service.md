# Gallery API and Image Storage Contract

**Status**: The catalog JSON is a public R2 object; image objects are served from the same R2 origin. The existing version endpoint remains separate and its production availability is unverified.

The R2 origin serves static objects, not an API. The supplied `data.json` URL is a catalog object path explicitly provided for this purpose; it does not imply a version API or other API endpoints on R2.

## Catalog JSON object

URL: `https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/data.json`

| Resource | Method | Response/use |
|---|---|---|
| `/data.json` | GET | JSON array of year groups. Each group has `year` and `albums`; each album has `name` and optional `landscape`, `portrait`, and `square` arrays of image identifiers. |

The supplied object currently responds with HTTP 200 and `Content-Type: application/json`. It is parsed directly as the gallery catalog.

## Version API

The existing client version request remains `GET https://kliq.eu/galeria/version`. That host currently serves a parked HTML page rather than the expected opaque version value, so version-triggered refresh is unavailable until a valid version endpoint is supplied. Version request failures remain ignored and do not block catalog loading.

## Image object storage

Base URL: `https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/`

| Resource path | Method | Response/use |
|---|---|---|
| `img/{year}{album name}{image identifier}.w320.jpg` | GET | Low-resolution image used for album covers and grid preview. |
| `img/{year}{album name}{image identifier}.w2048.jpg` | GET | Full-size viewer image; the viewer falls back to its thumbnail if this request fails. |

For example, year `2016`, album `00`, and image identifier `IMG_1151` map to `img/201600IMG_1151.w320.jpg` for the thumbnail and `img/201600IMG_1151.w2048.jpg` for the full-size image. The supplied full-size URL returned HTTP 200 with `Content-Type: image/jpeg`. The mapper trims a trailing slash on the configured origin. Image identifiers are combined with year and album as shown; the separate legacy `/albums/...` path and `.thumbnail` suffix are no longer used.

## Compatibility Rules

- Catalog JSON is fetched directly from its supplied public object URL. Version checking remains a separate API request and is not redirected to R2.
- Image identifiers from `landscape`, `portrait`, and `square` are combined and sorted lexicographically client-side before grid/viewer indexing.
- The `.w320.jpg` thumbnail and `.w2048.jpg` full-size suffixes are verified. If the full-size request fails, display the thumbnail rather than a blank viewer.
- The current API client treats HTTP 200 and 201 as successful responses and uses 10-second connect/read timeouts. Do not silently broaden accepted responses or change timeout semantics.
- Missing/failed API responses are represented as a user-visible catalog error. A failed/null version response is ignored and must not crash or trigger a refresh.
- Tests use local deterministic fixtures/fake responses; ordinary verification does not require either live endpoint.
- Catalog and image-object requests use HTTPS. No cleartext exceptions or HTTP fallback are allowed.

## Deliberately Out of Scope

- Assuming the R2 bucket implements version or other API functionality.
- Changing image object paths, payload fields, ordering, image derivation rules, or implementing backend changes beyond consuming the supplied new structure.
