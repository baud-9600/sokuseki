# 足跡 sokuseki — Location for the Mudita Kompakt

[![build](https://github.com/baud-9600/sokuseki/actions/workflows/build.yml/badge.svg)](https://github.com/baud-9600/sokuseki/actions/workflows/build.yml)

An OwnTracks client for the Kompakt's e-ink screen. It posts
OwnTracks-compatible location messages to a Home Assistant OwnTracks HTTP
webhook and is built to keep working while the phone sleeps: a foreground
service, a wake lock around each fix, and an alarm that fires in Doze. There is
no Google Play Services, no FusedLocationProvider and no MQTT library.

*Sokuseki* (足跡) means footprints or tracks, the trail the phone leaves
behind. The application id is `de.asdfghasdfgh.sokuseki`.

| | |
|:--:|:--:|
| <img src="docs/screenshots/home.png" width="240" alt="Home, with sample fixes"> | <img src="docs/screenshots/settings.png" width="240" alt="Settings, with a sample webhook"> |
| *Home, with sample fixes: the last fix on the map, the service, the queue and the permissions* | *Settings, with a sample webhook: address, user, device, tracker and interval* |
| <img src="docs/screenshots/about.png" width="240" alt="About, with version, licence and libraries"> | |
| *About: version, licence and the libraries with their licences* | |

Taken on a real Mudita Kompakt, with sample data.

This repository holds only the Android app. Home Assistant, the OwnTracks
integration and the webhook are not in the tree, and neither is a server. The
map is a read-only preview on a monochrome OpenFreeMap style, not a map to
navigate with. The screenshots come from the `-Pdemo` build, which carries
invented fixes and is not published.

## Hardware and toolchain

| | |
|---|---|
| Device | Mudita Kompakt (Android 12, API 31), e-ink |
| App | `de.asdfghasdfgh.sokuseki`, 0.2.0 (20000), `arm64-v8a` |
| SDK | `compileSdk 36`, `minSdk 31`, `targetSdk 31`, Java 17 |
| Build | JDK 17 (release 21), Gradle 8.14.3, AGP 8.13.1 |
| Kotlin | 2.2.21 |
| UI | MMD 1.0.2, Compose 1.9.5, MapLibre 11.11.0 |
| Network | `HttpURLConnection` only; no OkHttp and no Play Services |

## What it does

- A real foreground service with `foregroundServiceType="location"`, so
  Android keeps the process alive with the screen off.
- A partial wake lock held for at most three minutes around each fix and HTTP
  request.
- An `AlarmManager` watchdog at the configured interval, using exact alarms
  where the permission is granted, so Doze does not silence it.
- Restart after boot and after the app is replaced (`MY_PACKAGE_REPLACED`).
- A persistent FIFO at `files/pending.jsonl`; the newest 20 fixes are kept and
  retried on the next cycle, oldest first, so Home Assistant ends on the
  current position.
- A read-only map preview of the last fix, with the service state, last send,
  queue and permissions on the home screen.
- Start and stop from the bar, a manual send, and a log with the accuracy and
  provider of every fix.
- English and German; the launcher name is *Location* and *Standort*.

## Home Assistant setup

1. In Home Assistant open **Settings → Devices & services → Add
   integration → OwnTracks**.
2. Home Assistant shows a webhook URL and an optional encryption key. sokuseki
   uses the unencrypted HTTP mode, so only the URL is needed. Keep it private:
   in HTTP mode the long webhook ID is the only secret.
3. Enter the URL, a username (sent as `X-Limit-U`) and a device name (sent as
   `X-Limit-D`) in the app.
4. The tracker appears as `device_tracker.<username>_<device>`.

The app sends the same JSON fields as the Android OwnTracks app (`_type`,
`lat`, `lon`, `acc`, `tst`, `batt`, `bs`, `tid`, `conn`, `topic`, ...). Home
Assistant requires a non-zero accuracy and the `X-Limit-U` header; both are
always included.

## Build

The CI build uses JDK 17; the release workflow uses JDK 21 and restores the
shared signing key from repository secrets. A push to `main` that changes
`versionName` creates the matching `v<version>` tag and starts that workflow.
Android SDK platform 36 is required. MMD `1.0.2` is resolved from `~/.m2` when
present, otherwise from Maven Central.

```sh
./gradlew :app:assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk

./gradlew :app:testDebugUnitTest
# -> app/build/reports/tests/testDebugUnitTest/index.html

./gradlew :app:assembleRelease
# -> app/build/outputs/apk/release/app-release.apk

adb install -r app/build/outputs/apk/release/app-release.apk
# -> installs over a build signed with the same key
```

The screenshot build is made with `-Pdemo`:

```sh
./gradlew :app:assembleDebug -Pdemo
# -> app/build/outputs/apk/demo/sokuseki-demo.apk
```

It uses invented fixes, an invented webhook and no location, network or
service. Its application id is `de.asdfghasdfgh.sokuseki.demo`, so it installs
beside the real app. It must not be published.

A release build needs the shared key in `signing/signing.keystore` and
`signing/signing.properties`. There is no fallback key in the repository:
without one, `assembleRelease` writes an unsigned APK that cannot be installed.

## Configuration

The settings screen is the normal way to configure the app. For a device
prepared from a build machine, the gitignored `local.properties` can supply
first-start defaults:

```properties
sdk.dir=/path/to/Android/sdk
owntracks.url=https://home.example/api/webhook/…
owntracks.user=mk
owntracks.device=kompakt
owntracks.tid=kt
```

Those values become `BuildConfig` fields. The CI and demo builds contain no
private webhook.

| Setting | Default | Effect |
|---|---|---|
| Webhook URL | empty | required; must start with `http://` or `https://` |
| Username | empty | required; `X-Limit-U`, also the Basic-auth user |
| Device ID | empty | required; `X-Limit-D` |
| Tracker ID | empty | optional `tid` in the payload |
| Password | empty | optional; adds HTTP Basic authentication |
| Interval | 5 min | 1 to 120 minutes; also the alarm interval in Doze |
| Self-signed TLS | off | accepts any certificate and host name; weakens TLS |
| Service | stopped | **Save & start** stores the settings and starts |

## How a cycle works

1. The foreground service and the alarm wake the device.
2. A partial wake lock is held for at most three minutes.
3. The best recent fix is chosen from GPS, network, passive and cached
   providers. A network fix is used without waiting for GPS only when its
   accuracy is 50 m or better; fixes older than 3 minutes and fixes worse than
   100 m are ignored.
4. The JSON payload is posted to the webhook with `X-Limit-U` and `X-Limit-D`.
5. On a retryable failure the payload is appended to `files/pending.jsonl`
   (newest 20). On recovery the oldest queued fixes go first and the current
   fix last.
6. The next alarm is scheduled.

The in-service loop and the alarm watchdog deliberately overlap; a minimum gap
of half the interval prevents two points a few seconds apart.

## Permissions

The app asks for precise and background location, notifications (Android 13+
only; the Kompakt runs Android 12), exemption from battery optimization, and
exact alarms. The status screen shows which are still missing and offers the
relevant system screens. Background location and the battery exemption matter
for updates in deep sleep; without exact alarms Android may defer the watchdog.

## Status

`0.2.0`, `versionCode 20000`, is the version in this tree and is tagged
`v0.2.0`. The newest published release is `v0.1.1`; the download link always
points at the newest release:

<https://github.com/baud-9600/sokuseki/releases/latest/download/sokuseki.apk>

Tested on a Mudita Kompakt running MuditaOS K 1.6.1 (Android 12):

- a manual send reached the real Home Assistant webhook with HTTP 200;
- one-minute cycles continued with the screen off and the device forced into
  deep Doze;
- after a simulated reboot the foreground service was running and sending;
- after an app update the service restarted on its own;
- with Wi-Fi and mobile data off, two fixes were queued and drained after the
  network returned, with the next request at HTTP 200;
- the release APK is signed with the shared certificate
  `311b5cbb24e690121d1d2df664cb879e7a88b74ffee5be87c897c04a59aa6665` and
  installs over the previous release.

There are unit tests for the payload, the request headers and the queue. There
are no instrumentation tests.

Known limits:

- HTTP webhook only. MQTT and the OwnTracks Recorder `/pub` endpoint are not
  implemented.
- No OwnTracks region, waypoint or beacon messages.
- Payload encryption is not implemented; use HTTPS or a trusted LAN.
- The queue keeps the newest 20 fixes. Older points are dropped during a long
  outage; the current position matters more than a complete history.
- The map loads tiles from OpenFreeMap and sends the visible area and the IP
  address there. Without a network it stays empty.
- The self-signed option turns off certificate and host-name checking. Use it
  only on a trusted network.

Two Home Assistant settings are still recommended. `max_gps_accuracy: 100`
makes Home Assistant ignore reports worse than 100 m, and a Home zone radius of
about 200–250 m stops a 180 m drift counting as leaving home. If the old
`org.owntracks.android` app is installed, stop or uninstall it: it uses the
same identification and can feed the same tracker with a second stream.

## Licence

MIT. See [LICENSE](LICENSE).

Copyright (c) 2026 Manuel Kuklinski.
