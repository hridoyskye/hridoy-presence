# Project status

Last updated: 2026-12-17

## Completed in source

- Android Kotlin/Jetpack Compose project with Gradle Kotlin DSL, Version Catalog, MVVM ViewModel, dark theme, custom vector icon, and ten navigable feature screens.
- Discord OAuth2 Authorization Code + PKCE scaffolding, state/callback validation, `identify` profile lookup, token refresh, and Android Keystore/DataStore encrypted token storage.
- Room entities and DAO for local activity presets, history, and user-maintained game catalog records.
- Custom activity editor, validation, local live preview, time display, and up to two HTTPS button fields.
- UsageStatsManager foreground detection with explicit Usage Access flow and screen-visible-only monitoring.
- NotificationListenerService media-session metadata reader after the user grants notification access.
- DataStore settings for manual priority, automatic switching preference, and detection pause.
- PKCE/activity validation unit tests, Room instrumentation coverage, and a Compose launch smoke test.
- GitHub Actions for unit tests, emulator instrumentation, debug APK assembly, and artifact upload.

## Pending work

- Download/configure Discord's official Social SDK and implement the Android native C++/NDK bridge. No Rich Presence has been published by this implementation.
- Confirm the Discord application is eligible and has Social SDK enabled; register the app-specific redirect URI and set the Actions variable `DISCORD_CLIENT_ID`.
- Add an Android foreground service if reliable background app detection is desired, accounting for foreground-service and notification requirements.
- Implement game-to-preset mappings and safe automatic switching; detection currently identifies package names but never changes or publishes a Discord activity.
- Integrate an approved game metadata source for Xbox/Nintendo catalogs; the local catalog accepts user-entered records only.
- Add ViewModel/repository integration tests and expand OAuth callback/error-path coverage.
- Add a Gradle wrapper if future contributors need builds without an installed Gradle distribution.

## Build and test status

- Local build: **not run**. This environment has Java but no Gradle installation or Android SDK.
- CI APK build: **pending the first GitHub Actions run** after push. No APK artifact is claimed yet.
- Tests: added but not executed yet.

## Known limitations

- `DISCORD_CLIENT_ID` is unset by default. OAuth login reports setup instructions until configured.
- The account OAuth flow is separate from Social SDK integration. A connected profile does not mean Rich Presence is connected.
- Custom activity preview, presets, history, and games are local data only; the app does not claim that a profile activity was published.
- Foreground detection is limited to recent usage events and runs only while its screen is visible. It does not inspect game internals or mission progress.
- Media metadata depends on the active player exposing a MediaSession and the user enabling notification access.
- Xbox/Nintendo metadata, remote artwork, background monitoring, and automatic switching are not implemented.

## Owner actions

1. Create a Discord Developer Portal application and enable/configure the required OAuth public-client setting.
2. Register `discord-<APPLICATION_ID>:/authorize/callback` in the Developer Portal.
3. Add the public `DISCORD_CLIENT_ID` Actions variable, then run Android CI.
4. Download the debug APK from the workflow run's artifact and install it on the phone.
5. For actual Rich Presence, enable the official Discord Social SDK and provide/configure its Android SDK distribution before bridge implementation.

## Discord integration status

- OAuth profile integration: implemented in source; pending owner app configuration and CI build verification.
- Social SDK eligibility/support: current Discord docs describe Android support; the project does not include SDK files or bridge integration.
- Rich Presence publishing: not implemented; no fake "published" status is displayed.
