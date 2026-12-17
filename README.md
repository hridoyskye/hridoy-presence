# hridoy-presence
Personal Android Discord Rich Presence Application

## Current implementation

This repository now contains an Android Kotlin/Jetpack Compose app foundation for composing, previewing, and organizing Discord activity ideas, plus optional Discord profile authorization and Android app/media detection.

**Rich Presence publishing is not yet implemented.** Discord's official Social SDK supports Android, but publishing must be integrated through that SDK in an eligible/configured Discord application. OAuth profile access and a local preview do not grant activity publishing. The app deliberately labels previews and saved presets as local.

Implemented in source:

- Dark purple Compose interface with Dashboard, Discord Profile, Custom RPC, Game Catalog, Automatic Detection, Media Detection, Presets, Activity History, Permissions, and Settings screens.
- OAuth 2.0 Authorization Code + PKCE, `identify` scope, state and callback validation, token refresh, and `/users/@me` profile retrieval.
- Android Keystore AES-GCM encrypted OAuth token storage through DataStore.
- Custom activity fields, local real-time preview, input validation, timestamps, and up to two HTTPS button fields.
- Room persistence for presets, history, and user-entered game catalog records.
- Opt-in Usage Access foreground app scan and screen-visible-only monitoring.
- Notification-listener integration for metadata exposed by active media sessions.
- GitHub Actions unit/instrumentation checks and debug APK artifact upload.

External catalog metadata, background game monitoring, automatic activity switching, and Discord publishing are not implemented. See [PROJECT_STATUS.md](PROJECT_STATUS.md).

## Technology and project layout

| Component | Version |
|---|---:|
| Kotlin | 2.2.21 |
| Android Gradle Plugin | 8.13.2 |
| Gradle (CI) | 8.13 |
| Compose BOM | 2025.10.00 |
| Navigation Compose | 2.9.5 |
| Room | 2.8.3 |
| DataStore | 1.1.7 |
| Coroutines | 1.10.2 |
| OkHttp | 4.12.0 |
| Minimum Android version | Android 8.0 (API 26) |
| Target SDK | 35 |

Dependency versions are in `gradle/libs.versions.toml`. Package: `com.hridoy.presence`.

```text
app/src/main/java/com/hridoy/presence/
  auth/          OAuth PKCE, encrypted token storage, Usage Access
  data/local/    Room database and DataStore preferences
  data/model/    Activity draft model and validation
  media/         NotificationListenerService media session reader
  ui/            Compose screens, navigation, ViewModel
```

## Discord profile setup

1. Create an application in the [Discord Developer Portal](https://discord.com/developers/applications).
2. In OAuth2 settings, enable the public-client/native OAuth flow if prompted. This app does not use a client secret.
3. Add this redirect URI, replacing `YOUR_APP_ID` with the application's ID: `discord-YOUR_APP_ID:/authorize/callback`.
4. Set the repository Actions variable `DISCORD_CLIENT_ID` to the application ID: **Settings → Secrets and variables → Actions → Variables**. It is an application identifier, not a secret.
5. Run the **Android CI** workflow again to produce an APK with the matching deep-link scheme.
6. Install the APK, open **Discord Profile**, and tap **CONTINUE WITH DISCORD**. The app requests only the `identify` scope.

The app validates the OAuth `state` and PKCE verifier on return. Profile fields are limited to what Discord returns from the authorized `/users/@me` endpoint; unavailable data such as a bio is not invented.

## Rich Presence integration status

Discord's [Social SDK mobile guide](https://discord.com/developers/docs/social-sdk/core-concepts/mobile) lists Android support (Android 7+) and documents Rich Presence on Android. Its [Rich Presence guide](https://discord.com/developers/docs/social-sdk/development-guides/setting-rich-presence) describes activities as game/app integration through the SDK. It is separate from ordinary OAuth.

The official SDK is distributed through Discord's Developer Portal and requires an application with Social SDK enabled. An Android-native Compose application needs the Android native integration (C++/NDK bridge or a supported engine integration), SDK files/configuration, and the registered mobile redirect. Those SDK files and application credentials are not present in this repository; no unofficial user-token or Discord-client IPC workaround is used. Therefore, the current activity preview and local presets do not indicate that Rich Presence is connected or published.

Official references: [Social SDK overview](https://discord.com/developers/docs/social-sdk/overview), [platform compatibility](https://discord.com/developers/docs/social-sdk/core-concepts/platform-compatibility), [mobile account linking (PKCE and redirect requirements)](https://discord.com/developers/docs/social-sdk/development-guides/account-linking-on-mobile), and [OAuth2 guide](https://discord.com/developers/docs/topics/oauth2).

## Permissions and privacy

- **Usage Access** is requested from Android Settings only when Automatic Detection is opened. Detection scans recent foreground events and polls only while its screen is visible.
- **Notification access** is optional and user-enabled in Android Settings. It reads active media-session metadata from apps that expose it; no notification-posting permission is requested.
- No location, contacts, microphone, or Discord password permission is requested.
- OAuth tokens are encrypted using Android Keystore AES-GCM. Activity presets, games, history, and preferences remain local. There is no analytics or app backend.

## Build and download an APK using a phone

1. Open this repository on GitHub and select **Actions → Android CI → Run workflow** (or wait for a push build).
2. Open the completed workflow run, scroll to **Artifacts**, and download `hridoy-presence-debug-apk`.
3. Extract the ZIP on Android, tap `app-debug.apk`, and approve installation for the browser/files app if Android asks.

The APK is debug-signed for testing, not production release. The workflow runs unit tests and an emulator-based Compose smoke test. Local builds require JDK 17 and Android SDK 36:

```bash
gradle testDebugUnitTest assembleDebug -PDISCORD_CLIENT_ID=YOUR_APP_ID
```

Output: `app/build/outputs/apk/debug/app-debug.apk`. A client ID is not required to compile, but Discord login remains unavailable until configured.

The APK artifact is uploaded immediately after a successful unit-test/build step, before the emulator smoke test runs. A hosted-emulator issue therefore won't prevent downloading a successfully assembled APK.
