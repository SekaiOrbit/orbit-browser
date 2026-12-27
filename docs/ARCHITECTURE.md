# Orbit Browser Architecture

Orbit Browser is an Android-only browser (`com.sekaiorbit.browser`, `minSdk 29`, `targetSdk 37`) powered by Mozilla GeckoView directly (zero `mozilla.components.*`), with two build flavors (`play` and `full`).

The previous v1 codebase is archived in `archive/orbit-browser-v1/`. The active codebase is a clean-room, fresh-code replication of ClintGecko's complete architecture, UI, and feature set.

## Package Layout (`com.sekaiorbit.browser`)
- `engine/` — **Only** package allowed to import `org.mozilla.geckoview.*`. Exposes `EngineAdapter`, `EngineSessionState`, `TabAudioState`, and `GeckoEngineAdapter` (with per-profile/incognito `contextId`, media audio control, find-in-page, and data clearing).
- `app/` — `OrbitApplication` (process check, night mode, system dark state, measurement preferences).
- `base/` — `OrbitActivity` (edge-to-edge system bars + dialog tracking).
- `profiles/` — `BrowserProfile`, `WebProfiles`, `ActiveProfile`, `ProfileDatabase`.
- `tabs/` — `BrowserTab`, `TabGroup`, `TabBarPlacement`, `InactiveTabsPolicy`, `TabPreview`, `TabDatabase`, `TabManager`, `TabSessionManager`, `TabThumbnailCache`, `OrbitTabStrip`, `TabMenuScreen`.
- `util/` — `Prefs`, `Safe`, `UrlDisplay`, `SizeFormatter`, `OriginNormalizer`, `Clipboard`, `DataUri`, `RelativeTimestamp`.
- `ui/` & `ui/theme/` — `OrbitComposeTheme` (50 accents × 2 modes × 5 `SurfaceIntensity`), `OrbitSwitch`, `OrbitCheckbox`, `OrbitRadioButton`, `OrbitSlider`, `OrbitDialog`, `OrbitOutlinedTextField`, `OrbitDropdownMenu`, `AdaptiveLayout`, `SystemBars`.
- `browser/` — `MainActivity` and multi-tab browser shell UI.
