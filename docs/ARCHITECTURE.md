# Orbit Browser Architecture

Orbit Browser is an Android-only browser (`com.sekaiorbit.browser`, `minSdk 29`, `targetSdk 37`) powered by Mozilla GeckoView directly (zero `mozilla.components.*`), with two build flavors (`play` and `full`).

The previous v1 codebase is archived in `archive/orbit-browser-v1/`. The active codebase is a clean-room, fresh-code replication of ClintGecko's complete architecture, UI, and feature set.

## Package Layout (`com.sekaiorbit.browser`)
- `engine/` — **Only** package allowed to import `org.mozilla.geckoview.*`. Exposes `EngineAdapter`, `EngineSessionState`, and `GeckoEngineAdapter`.
- `app/` — `OrbitApplication` (process check, night mode, system dark state, measurement preferences).
- `util/` — `Prefs`, `Safe`, `UrlDisplay`, `SizeFormatter`, `OriginNormalizer`.
- `ui/theme/` — `ThemeMode`, `SurfaceIntensity`, `AppearancePrefs`, `AccentOptions` (50 accents), `AccentPalettes`, `OrbitThemeResolver`, `OrbitComposeTheme`.
- `browser/` — `MainActivity` and browser shell UI.
