# Backend client

How the app talks to the Ktor backend. Every third-party call is
being replaced by backend endpoints, one slice at a time. Until a slice lands, its old direct
client stays and **never** carries backend headers.

## Terminology

The app's `*Repository` corresponds to the server's `*Source`. Names are not unified yet (decision pending for the modularization step).

## Components

| Piece                                               | Responsibility                                                       |
|-----------------------------------------------------|----------------------------------------------------------------------|
| `BackendApiConfig`                                  | Base URL (`HttpUrl`), validated at startup                           |
| `createBackendHttpClient`                           | Backend-only OkHttp: timeouts, installation header, redacted logging |
| `BackendInstallationIdInterceptor`                  | Adds `X-Installation-Id` to every backend request                    |
| `@BackendRetrofit`                                  | One Retrofit for all backend endpoints                               |
| `backendCall { }`                                   | Wraps a service call and maps every failure to `BackendException`    |
| `BackendSuccessResponse<T>`, `BackendErrorResponse` | Server envelope types                                                |

## Base URL

| Build   | Source                                                                       |
|---------|------------------------------------------------------------------------------|
| debug   | `backend.base.url` in `local.properties`, default `http://localhost:8080/`   |
| release | `backend.base.url.release` Gradle property or `BACKEND_BASE_URL_RELEASE` env |

- URLs are not in git. In an APK the URL is not a secret, so this is per-developer
  configuration, not protection.
- Release builds must use https (checked at startup).
- Local development: run the backend in Docker with port 8080 published, then
  `adb reverse tcp:8080 tcp:8080`. Cleartext is allowed for `localhost` and `10.0.2.2` in the
  **debug** source set only (`src/debug/res/xml/network_security_config.xml`).

## Identification

The installation ID (see [Installation ID](installation-Id.md)) is added by
`BackendInstallationIdInterceptor` on the backend client only. Third-party clients must never get
it.
The ID is resolved once per process. If it can't be read, the call fails with an `IOException`
(mapped to `BackendException.Network`) instead of crashing. Debug logging redacts the header.

## Timeouts

| Setting      | Value | Why                                                                |
|--------------|-------|--------------------------------------------------------------------|
| connect      | 10 s  | Mobile networks                                                    |
| read         | 25 s  | Must exceed the server's worst case, so a server 504 arrives first |
| call (total) | 30 s  | Hard upper bound for one request                                   |

The server calls its provider with a 5 s request timeout and up to 2 retries, so its worst
case is about 15 s plus backoff. If the server's config changes, revisit these values. The app
does not retry automatically, because the server already does. Retrying is user-triggered.

## Error mapping

Every failure becomes a `BackendException`. Callers branch on the type, never on `message`.

| Situation                                                        | Type                                | Retry                          |
|------------------------------------------------------------------|-------------------------------------|--------------------------------|
| 400 (`VALIDATION_FAILED`, `MALFORMED_REQUEST`)                   | `InvalidRequest`                    | No. An app bug. Log `traceId`. |
| 429                                                              | `RateLimited(retryAfterSeconds)`    | After the delay                |
| 500, 503, 504, `REMOTE_UNAVAILABLE`, `REMOTE_TIMEOUT`, ...       | `ServiceProblem(retryable = true)`  | User-triggered, with backoff   |
| 403, 404, 405, `REMOTE_REJECTED`, unknown codes, non-JSON bodies | `ServiceProblem(retryable = false)` | No                             |
| 2xx with a malformed body                                        | `InvalidResponse`                   | No                             |
| Timeout (read, call)                                             | `Timeout`                           | User-triggered                 |
| Other `IOException` (offline, DNS, refused, id unavailable)      | `Network`                           | When back online               |
| Anything else                                                    | `Unexpected`                        | No                             |

Rules:

- Use `backendCall { }` around service calls, and never `runCatching` around a suspend call,
  because it swallows `CancellationException`. `backendCall` rethrows it.
- `errorCode` is a `String`, not an enum. The server may add codes within v1.
- DTOs ignore unknown keys and give optional fields defaults.
- The `REMOTE_*` family is not fixable by the user. The UI shows one generic "service problem"
  state.

## Contract fixtures

The server records its HTTP exchanges as JSON (`docs/api/*` in the server repo). The app keeps
a mirror in `app/src/test/resources/contract/`.

- Sync: `scripts/sync-contract-fixtures.sh <path-to-server-repo>`, from the app repo root, after
  the server change is merged and checked out. `SERVER_COMMIT` records the source.
- The directory is an exact mirror. Don't put app-only files in it.
- A fixture diff is a contract change. Mention it in the PR description.
- `BackendErrorResponseTest` has an expectation for every `error-*` fixture. A new server error
  fails
  it until the app decides how to handle it.
- Order of work: the server changes first, then sync, then the app changes.

## Adding an endpoint

1. Server change and fixtures are merged. Run the sync script.
2. Add the Retrofit interface with **no default parameter values**.
3. Add DTOs (success `data` only, since the envelope is shared) and a mapper to the domain model.
4. Call through `backendCall { }`. Map `BackendException` to the feature's UI states in one place.
5. Test the mapper against the recorded success fixtures.

## Tests

- `BackendErrorResponseTest`: recorded errors, synthetic responses, and transport failures.
- `BackendInstallationIdInterceptorTest`: the header is sent, read once, never leaked to third
  parties,
  and redacted in logs.
