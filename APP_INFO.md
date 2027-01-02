# Orbit Browser — App Info

## Identity & Versioning
- **App Name:** Orbit Browser
- **Package ID / Application ID:** `com.sekaiorbit.browser`
- **Namespace:** `com.sekaiorbit.browser`
- **Version Name:** `0.2.0`
- **Version Code:** `2`
- **Repository:** `https://github.com/SekaiOrbit/orbit-browser.git`

## Android & Build Configuration
- **Platform:** Android only
- **minSdk:** `29` (Android 10)
- **compileSdk:** `37` (minor API level `2`)
- **targetSdk:** `37`
- **Java / JVM Target:** `17`
- **ABI Filter:** `arm64-v8a`
- **Build Flavors (`distribution` dimension):**
  - `play` — Google Play build (no self-updater, no restricted permissions)
  - `full` — Full build (includes self-updater check)
- **Gradle Version:** `9.9.4` (Android Gradle Plugin `9.5.3`, Kotlin `2.4.21`)

## Engine & UI Stack
- **Browser Engine:** Mozilla GeckoView (`org.mozilla.geckoview:geckoview:162.0.20261218144139`), used directly without Mozilla Android Components
- **UI Framework:** Kotlin, Jetpack Compose (`composeBom` `2026.12.00`), Material 3

## Release Signing
- **Signing Certificate SHA-256 Fingerprint:** `415f5e6fa334a875bd857c4d9071d0530a27224298a71384f370f464193a831b`
- **CI Signing Secrets:** `ORBIT_KEYSTORE_BASE64`, `ORBIT_KEYSTORE_PASSWORD`, `ORBIT_KEY_ALIAS`, `ORBIT_KEY_PASSWORD`
- **FileProvider Authority:** `${applicationId}.fileprovider` (`com.sekaiorbit.browser.fileprovider`)

## Permissions Declared
- `android.permission.INTERNET`
- `android.permission.ACCESS_FINE_LOCATION`
- `android.permission.ACCESS_COARSE_LOCATION`
- `android.permission.CAMERA`
- `android.permission.RECORD_AUDIO`
- `android.permission.POST_NOTIFICATIONS`
- `android.permission.FOREGROUND_SERVICE`
- `android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK`
- `android.permission.USE_BIOMETRIC`
