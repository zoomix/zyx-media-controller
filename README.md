# Wear OS Media Wrist Remote

![The phone app with its session list and per-app controls, and the watch app playing music, a podcast and an audiobook](docs/screens.png)

*Made-up playback.*

## Overview

`zyx-media-controller` is a two-module Android project (`:phone` + `:wear`) that lets a Wear OS watch control active media sessions on a paired phone.

- Phone side listens to active media sessions and publishes a normalized state payload.
- Watch side renders that state and sends playback/session-selection commands back to the phone.
- Transport controls are app-agnostic (works with any app exposing a `MediaSession`).

## Quick Test Steps

0. `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` (JDK 17–21)
1. Install both debug apps: `./gradlew :phone:installDebug :wear:installDebug`
2. On the phone, open `Media Wrist Remote`.
3. Grant Notification Access for the app when prompted.
4. On the watch, open `Media Wrist Remote` while the phone is nearby and paired.
5. Start playback in any phone media app (Spotify, YouTube Music, VLC, etc).
6. Wait for the watch to move from `Connecting` / `Nothing playing` to the active player.
7. Test `Play/Pause`, `Prev`, `Next`.
8. With multiple active sessions, swipe up/down on the watch to switch sessions and verify the page indicator. On the phone, tap a smaller card to make it the active one.

If the watch shows `Permission needed`, re-check Notification Access on phone. If it shows `Phone disconnected`, bring the phone closer, reopen the phone app once, then refresh the watch screen.

---

## Current Capabilities

- Active session discovery via phone `NotificationListenerService`
- Watch state sync over Wearable Data Layer (`/media/state`)
- Command dispatch over Wearable Message API (`/media/command`)
- Multiple sessions: a list on the phone (active one expanded), vertical paging on the watch
- Artwork sync for every session
- Watch UI states for loading, permission-required, no-session, disconnected, active player
- Per-app skip behavior support (track skip vs seek-style behavior)

---

## Target Environment

| Item | Value |
|---|---|
| Wear OS | 3.x+ (API 30+) |
| Companion phone | Android 8.0+ (API 26+) |
| Language | Kotlin |
| JDK | 17–21 |
| compileSdk / targetSdk | 37.1 / 36 |
| Gradle modules | `:phone`, `:wear` |

---

## Architecture

```
[Watch app]
  └── MediaControlViewModel
        ├── sends commands over MessageClient (/media/command)
        └── observes state from DataClient (/media/state)
                         │
                         ▼
[Phone app]
  ├── MediaSessionListenerService (active session tracking + state publishing)
  └── WatchMessageReceiver (command receiver + dispatch)
```

The phone app owns session selection and command execution through `MediaController` transport controls/custom actions, then republishes the latest canonical state to the watch.

---

## Data Protocol

Commands are UTF-8 payloads sent to `/media/command`:

- `PLAY`, `PAUSE`, `TOGGLE`
- `NEXT`, `PREVIOUS`
- `SELECT_NEXT_SESSION`, `SELECT_PREVIOUS_SESSION`
- `SELECT_SESSION_INDEX:<one-based-index>`

State is synced on `/media/state` as JSON and includes:

- connection status
- track/app metadata
- playback state + position + available actions
- active `sessionIndex` + `sessionCount`
- cover art and carousel entries

---

## Permissions

Phone:
- `android.permission.BIND_NOTIFICATION_LISTENER_SERVICE` (via `MediaSessionListenerService`)
- `android.permission.FOREGROUND_SERVICE`
- `android.permission.INTERNET` (for some metadata artwork URI fetches)

Watch:
- `android.permission.WAKE_LOCK`
- `android.hardware.type.watch`

---

## Local Dev + Deploy

### Prerequisites

- Android Studio (recent stable)
- Wear OS emulator with Play Store, or physical watch
- JDK 17–21
- Android SDK Platform 37.1

### Build and install

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :phone:installDebug :wear:installDebug
```

### Useful logs

```bash
# Watch
adb -s <watch-serial> logcat -s MediaControlViewModel WearDataListener PlayerScreen

# Phone
adb logcat -s MediaSessionListenerService WatchMessageReceiver MediaCommandDispatcher
```

---

## Google Play release

Without a key of your own, the release build is signed with the debug key, which is fine for sideloading but not for the store. To sign with your own, set these in `~/.gradle/gradle.properties`:

```properties
wristremote.storeFile=/path/to/upload.jks
wristremote.storePassword=...
wristremote.keyAlias=...
wristremote.keyPassword=...
```

Then `./gradlew bundleRelease` writes:

- `phone/build/outputs/bundle/release/phone-release.aab`
- `wear/build/outputs/bundle/release/wear-release.aab` (upload to the Wear OS release track)

Both share one application id, so bump `versionCode` in both modules and keep the phone (1000+) and watch (2000+) ranges apart.

The listing texts and images are in `docs/store`, and the [privacy policy](docs/privacy.md) in `docs`.

---

## Known Gotchas

- Notification Access is mandatory on phone for session discovery.
- Some apps publish idle/partial sessions; active-session heuristics can vary by app.
- First state updates can contain incomplete artwork while metadata catches up.
- Wear emulator images without Play Services will not support full data layer behavior.
- Keep artwork payloads compact to avoid `DataClient` size issues.

---

## License

[GPL-3.0](LICENSE)
