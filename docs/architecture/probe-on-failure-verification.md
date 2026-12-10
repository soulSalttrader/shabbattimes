# Verifying `feature/backend-probe-on-request-failure` on an emulator

**What the feature changes:** the delay between "a real request to the backend failed" and "the status says
`BackendUnreachable`". Before: up to 30 s (the next scheduled probe). After: about 2 s (`MIN_PROBE_GAP`).
Nothing else changes. If you do not make a real request, both builds behave identically.

## 1. Prepare

**Two builds, same applicationId, no stale installs**

```
git worktree add ../app-before <commit before this PR>        # e.g. origin/main
git worktree add ../app-after  feature/backend-probe-on-request-failure
(cd ../app-before && ./gradlew :app:assembleDebug)            # use your app module name
(cd ../app-after  && ./gradlew :app:assembleDebug)
cp ../app-before/app/build/outputs/apk/debug/app-debug.apk before.apk
cp ../app-after/app/build/outputs/apk/debug/app-debug.apk  after.apk
```

Debug builds only: the OkHttp logging interceptor (which shows every request, including the probes) is added for debug.

**Emulator**

- A normal AVD (API 26+). It must have a *validated* network, which needs internet on the host. Check:
  `adb -e shell dumpsys connectivity | grep -i validated` should show `VALIDATED`. If not, you will only ever see `NoInternet`.
- The backend runs on the host. Reach it through `10.0.2.2:<port>` or `adb -e reverse tcp:<port> tcp:<port>`.
- Stop the backend by killing the Ktor process. That gives an immediate "connection refused", the cleanest signal.
  Do **not** test through a tunnel or proxy (ngrok, Cloudflare Tunnel): an offline tunnel often answers 404 or 530,
  which the feature deliberately ignores (it only reacts to IOExceptions and 502/503/504).

**Logging**

```
adb -e logcat -c
adb -e logcat -v time -s OkHttp
```

You will see `--> GET .../health/live` for every probe, and `<-- HTTP FAILED: java.net.ConnectException` for failures.
Optional, identical in both builds (do not commit): in `BackendPollingConnectionObserver`, add
`.onEach { Log.d("BackendStatus", it.toString()) }` just before `.shareIn(...)`.

**Install one build at a time**

```
adb -e install -r -d before.apk       # or after.apk
adb -e shell am force-stop <your.package>
adb -e shell dumpsys package <your.package> | grep lastUpdateTime     # proves which build is installed
```

## 2. Procedure (identical for both builds)

Pick an in-app action that sends a backend request and is quick to repeat (pull to refresh, opening the screen,
changing a location).

1. Start the backend. Launch the app. Wait until the status is `Connected`. In logcat a `/health/live` 200 appears about every 30 s.
2. The moment a `/health/live` 200 appears, note its time as **T0**. Within 2 seconds, kill the backend.
   (Starting right after a probe is what makes the difference large: the next scheduled probe is then ~30 s away.)
3. Immediately do the in-app action. Logcat shows `HTTP FAILED: ...ConnectException`. Note the time as **T1**.
4. Watch for the next `/health/live` request (**T2**) and for the "backend unreachable" toast (**T3**).
5. Repeat 3 times per build. Restart the backend between runs and wait for `Connected` again.

| Build | T0 | T1 | T2 (next probe) | T3 (toast) | T3 - T1 |
|---|---|---|---|---|---|
| before | 23:12:57.494 | 23:13:02.741 | 23:13:32.552 | 23:13:27.508 | 24.767 s  |
| before | 23:27:22.685 | 23:27:28.299 | 23:27:52.719 | 23:27:52.719 | 24.420  |
| |  |  |  |  |   |
| after | 23:32:07.435 | 23:32:15.072 | 23:32:15.086 | 23:32:17.092 | 2.020 s  |
| after | 23:07:18.080| 23:07:24.080  | 23:07:26.125 | 23:07:26.125 | 2.045 s |

## 3. What you should see

| | before | after |
|---|---|---|
| Next `/health/live` after the failed request | ~30 s after T0, on the regular cadence | ~2 s after T0 (or at once if T1 is later than T0 + 2 s) |
| Toast "backend unreachable" | up to 30 s | ~2-3 s after the failed request |
| Extra probe that is off the 30 s cadence | never | yes, one |

## 4. Controls (these must look the same in both builds)

- **No in-app action:** stop the backend and only watch. Both builds flip at the next scheduled probe, within 30 s.
  This is the most common reason for "I see no difference": nothing triggered a request.
- **Backend back up:** start it again. Both builds flip to `Connected` within 5 s.
- **Airplane mode:** both show `NoInternet`, and no probes are sent.
- **A request that fails with 400 or 500** (if you can provoke one): no extra probe in either build.

## 5. If you see no difference

| Symptom | Likely cause | Check |
|---|---|---|
| No extra probe, same 30 s flip | No request failed in the window. Or you waited longer than 30 s before acting. | Do the in-app action within seconds of killing the backend |
| Failing request logged, but no extra probe | The failure was not an IOException or 502/503/504: a tunnel or proxy answered 404/530/500 | Look at the response code in logcat |
| Failing request logged, but no extra probe | The call was cancelled (screen left) and ignored on purpose | Stay on the screen until the failure is logged |
| Extra probe only ~10 s after the action | The host is blackholed, not refusing: the 10 s connect timeout delays the failure itself | Kill the process instead of dropping packets |
| No extra probe at all | `BackendProbeRequests` is not a singleton, or the observer is not the instance that reads it: interceptor and observer use different channels | `@Singleton` on the class; one `@Binds`; observer injects the same class |
| No extra probe at all | The failing call does not go through the `@BackendOkHttp` client, or another caller of `createBackendHttpClient` was not updated | Temporary `Log.d` in the interceptor |
| Status never leaves `NoInternet` | The emulator network is not validated | `dumpsys connectivity` |
| Same behaviour as before | A stale APK is installed | `lastUpdateTime`; uninstall and reinstall |
| Already `BackendUnreachable` before the action | The status retries every 5 s, so the difference is small | Always start from `Connected` |

## 6. Clean up

`git worktree remove ../app-before ../app-after`, and remove any temporary `Log.d` lines.
