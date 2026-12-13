# Fo — Android app (phase 1)

Minimal Kotlin + Compose chat. No accounts, no settings, no visual design yet.

- `MainActivity.kt` — the chat screen: message list, composer, thinking state with a
  live seconds counter, and error text that says what went wrong.
- `Api.kt` — one POST to `{API_BASE_URL}/api/chat`. The Wajo key is never in this app.
- `DeviceId.kt` — a random install id, used as `userId` until there are accounts.

The server URL is a BuildConfig field (`API_BASE_URL` in `app/build.gradle.kts`).

## Build

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk     # platform 34 + build-tools 34.0.0
gradle assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`.

`keystore/fochat.jks` is a throwaway signing key committed on purpose so later
builds install over this one. Password and alias are `fochat`. Replace it with a
private key before anything like a store release.
