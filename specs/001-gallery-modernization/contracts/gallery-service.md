# Existing Gallery Service Contract

**Status**: Existing service contract; the Android client is configured for HTTPS, but the backend HTTPS rollout remains unverified.

The Android client uses `https://kliq.eu/galeria`. Preserve the host, path meanings, response shape, and image naming behavior. A HEAD request to the HTTPS catalog path returned HTML rather than the expected JSON; verify all resources with GET requests once the backend rollout is ready.

| Resource | Method | Response/use |
|---|---|---|
| `/data_v2.json` | GET | JSON array of albums. Each album has `name`, optional `date` (legacy default `2007-01-01`), `images`, and optional `tags`. |
| `/version` | GET | Opaque text value compared with the last observed version to decide if album JSON should be refreshed. |
| `/albums/{URI-encoded album name}/{image name}.thumbnail` | GET | Low-resolution image used for album covers and grid/viewer preview. |
| `/albums/{URI-encoded album name}/{image name}.jpg` | GET | Full-size viewer image. |

## Compatibility Rules

- Catalog and version requests remain GET requests to the same paths; no authentication, query parameters, write requests, or new server resources are introduced.
- Image names are sorted lexicographically client-side before grid/viewer indexing.
- Album names are URI-encoded in the album path; image names remain the names supplied by the existing JSON contract.
- The `.thumbnail` and `.jpg` suffixes are literal and must not be changed.
- The current client treats HTTP 200 and 201 as successful JSON responses and uses 10-second connect/read timeouts. Request behavior should be characterized before the transport refactor; do not silently broaden accepted responses or change timeout semantics in this migration.
- Missing/failed responses are represented as a user-visible catalog error for the data request. A failed/null version response is ignored and must not crash or trigger a refresh.
- Tests use local deterministic fixtures/fake responses; ordinary verification must not depend on the live service.
- Catalog, version, thumbnail, and full-size image requests must all work over HTTPS after the backend rollout.
- Do not configure cleartext exceptions or HTTP fallback.

## Deliberately Out of Scope

- Changing the domain, service paths, payload fields, ordering contract, image derivation rules, or implementing backend changes as part of the Android migration.
- The planned HTTP-to-HTTPS rollout is coordinated separately; the Android migration consumes the HTTPS service and does not retain an HTTP fallback.
