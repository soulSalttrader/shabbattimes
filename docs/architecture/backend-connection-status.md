# Backend connection status

Tells the app whether it can reach **its own backend**, and if not, why: the device has no internet,
or the internet is fine and the backend is down.

## States

| `BackendConnectionStatus` | Meaning                                                                                             | Backend probed? |
|---------------------------|-----------------------------------------------------------------------------------------------------|-----------------|
| `NoInternet`              | The device's default network has no validated internet.                                             | No              |
| `BackendUnreachable`      | Internet is fine, but `GET /health/live` did not answer 2xx (refused, timeout, DNS, TLS, 4xx, 5xx). | Yes, every 5 s  |
| `Connected`               | Internet is fine and `/health/live` answered 2xx.                                                   | Yes, every 30 s |

## How it works

```
ConnectivityManager default-network callback
  -> InternetAccessSource                  Flow<Boolean> validated internet on the default network
  -> DebouncedInternetAccessObserver       hasInternetAccess 300 ms debounce, then distinct
  -> BackendPollingConnectionObserver      status: Flow<BackendConnectionStatus>
  -> consumers (ShabbatViewModel)
```

- **Internet** means the default network has `NET_CAPABILITY_INTERNET` and
  `NET_CAPABILITY_VALIDATED` (the system's own connectivity check passed). Needs minSdk 26.
- **Probe**: `BackendRetrofitReachabilityChecker` calls `BackendHealthApi.alive()` through the same
  Retrofit/OkHttp stack as the real calls, with a 3 s timeout. Any failure counts as unreachable.
  Cancellation is never swallowed.
- **Polling** runs only while someone collects `status` (plus a 5 s grace period). It restarts with
  an immediate probe.

## Contract of `BackendConnectionObserver.status`

- Emits only on change. Never completes.
- Emits nothing until the first probe finishes (up to ~3.3 s). There is no "unknown" value.
- Replays the latest status to new collectors **while sharing is active**; after sharing has stopped
  nothing is replayed, so a new collector never sees a stale status.

## Backend requirements

`GET /health/alive` on the Ktor backend must:

- answer **2xx** while the backend is able to serve requests, and be cheap (no heavy work);
- need **no authentication**;
- live at the **host root**. `BackendHealthApi` uses `@GET("/health/alive")`; the leading slash
  ignores any path in the Retrofit base URL.
- If the route moves under a prefix, change the annotation (and `BACKEND_ALIVE_PATH`, once the
  probe-on-failure change has landed);
- be **exempt from rate limiting**: a `429` is "not 2xx" and would report the backend as
  unreachable;
- exist on **every deployed environment**. Without it, every user sees `BackendUnreachable`.

Checks backend reachability, not application readiness.
Database availability is intentionally outside this check.
A database outage does not mean the backend HTTP server is unreachable.

A reverse proxy answering 502/503/504 while the backend is down is handled: it is non-2xx, so it
counts as unreachable.

## For consumers

- Inject `BackendConnectionObserver` and collect `status`.
- Need a value to render or to read at a given moment? Convert it once:
  `status.stateIn(scope, SharingStarted.Eagerly, initialValue = null)`. `null` means "not known
  yet": show nothing and fall back to the generic error message. Do not call `.first()` on `status`;
  it suspends until the first probe.
- Announce *transitions*, not states. `Flow.pairwise()` gives (previous, current); the first status
  only seeds "previous", so nothing is announced for it.
- Error texts: `Throwable?.userMessage(connection)`. The status only decides the text for
  `BackendException.Network` (no internet vs. no server connection); every other failure keeps
  its own message, because the status can be up to one poll interval old.
- Messages for a change: `connectionChangeMessage(previous, current)`. Reload data on every change
  **to** `Connected`.

## Timings

| What                                         | Value      |
|----------------------------------------------|------------|
| Internet debounce                            | 300 ms     |
| Probe timeout                                | 3 s        |
| Poll interval, reachable / unreachable       | 30 s / 5 s |
| Grace period after the last collector leaves | 5 s        |

## Known limits

- A backend that goes down is noticed within one poll interval (up to 30 s), not instantly.
- The ViewModel's subscription keeps polling while the app is in the background.
- A network that the system never validates (captive portal, blocked connectivity check) reports
  `NoInternet`, even if the backend would be reachable.
- During a Wi-Fi/cellular handover the new network is briefly unvalidated, which can show a short
  `NoInternet`.
- Wi-Fi vs. mobile data is not distinguished.

## Planned

- Probe right after a failed request, so the status stops lagging
  (`feat/backend-probe-on-request-failure`).
- Probe only while the app is in the foreground (`feat/backend-polling-foreground-only`).
- Transport / metered information, if the UI wants it.

## Development

- A dev server reached through `adb reverse`, or a hotspot without internet, reports `NoInternet`:
  the network is not validated. Use a network with internet, or add a debug-only override.
- Tests use virtual time. Fakes: `FakeInternetAccessObserver`, `FakeBackendConnectionObserver`,
  `FakeBackendReachabilityChecker`.
- Main specs: `BackendPollingConnectionObserver*`, `DebouncedInternetAccessObserver*`,
  `BackendRetrofitReachabilityCheckerSpec`, `ConnectionChangeMessageSpec`, `UserMessageSpec`,
  `PairwiseSpec`.

## Where things live

| Package                          | Contents                                                                                                                                                       |
|----------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `remote.backend.api`             | `BackendHealthApi`                                                                                                                                             |
| `remote.backend.connectivity`    | `BackendConnectionStatus`, `BackendConnectionObserver`, `BackendPollingConnectionObserver`, `BackendReachabilityChecker`, `BackendRetrofitReachabilityChecker` |
| `remote.backend.connectivity.di` | `BackendConnectionModule`                                                                                                                                      |
| generic, not backend-specific    | `InternetAccess*`, `hasValidatedInternet()`                                                                                                                    |
