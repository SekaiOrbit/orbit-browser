# Orbit Browser Architecture

Orbit Browser is an Android-only browser (`com.sekaiorbit.browser`, `minSdk 29`, `targetSdk 37`) powered by Mozilla GeckoView directly (zero `mozilla.components.*`), with two build flavors (`play` and `full`).

The previous v1 codebase is archived in `archive/orbit-browser-v1/`. The active codebase is a clean-room, fresh-code replication of ClintGecko's complete architecture, UI, and feature set.

## Package Layout (`com.sekaiorbit.browser`)
- `engine/` — **Only** package allowed to import `org.mozilla.geckoview.*`. Exposes `EngineAdapter`, `EngineRuntimeController`, `EngineSessionState`, `TabAudioState`, and `GeckoEngineAdapter` (per-profile/incognito `contextId`, DoH/GPC runtime settings, `WebExtensionController`, media audio control, find-in-page, data clearing).
- `app/` — `OrbitApplication`.
- `base/` — `OrbitActivity` (`FragmentActivity` base with edge-to-edge system bars + dialog tracking).
- `profiles/` — `BrowserProfile`, `WebProfiles`, `ActiveProfile`, `ProfileDatabase`.
- `tabs/` — `BrowserTab`, `TabGroup`, `TabBarPlacement`, `InactiveTabsPolicy`, `TabPreview`, `TabDatabase`, `TabManager`, `TabSessionManager`, `TabThumbnailCache`, `OrbitTabStrip`, `TabMenuScreen`.
- `bookmarks/` — `Bookmark`, `BookmarkFolder`, `BookmarkDatabase`, `BookmarkManager`, `BookmarksImportExport`, `BookmarksScreen`.
- `history/` — `HistoryItem`, `HistoryManager`, `HistoryScreen`.
- `downloads/` — `DownloadTask`, `DownloadStatus`, `OrbitDownloadManager`, `DownloadsScreen`.
- `grabber/` — `GrabberRepository`, `GrabberScreen`.
- `mediacapture/` — `MediaCaptureModels`, `MediaCaptureScreen`.
- `blocker/` — `WebsiteBlockerManager`, `WebsiteBlockerScreen`.
- `privacy/` — `PrivacyPrefs` (`DohProvider`, GPC, fingerprinting, WebRTC, App Lock), `PrivacyGuard` (`BiometricPrompt`).
- `extensions/` — `OrbitExtension`, `ExtensionsScreen`.
- `backup/` — `BackupCrypto` (PBKDF2 + AES-256-GCM), `BackupRepository`, `BackupRestoreScreen`.
- `settings/` — `SettingsScreen`.
- `util/` — `Prefs`, `Safe`, `UrlDisplay`, `SizeFormatter`, `OriginNormalizer`, `Clipboard`, `DataUri`, `RelativeTimestamp`.
- `ui/` & `ui/theme/` — `OrbitComposeTheme` (50 accents × 2 modes × 5 `SurfaceIntensity`), `OrbitSwitch`, `OrbitCheckbox`, `OrbitRadioButton`, `OrbitSlider`, `OrbitDialog`, `OrbitOutlinedTextField`, `OrbitDropdownMenu`, `AdaptiveLayout`, `SystemBars`.
- `browser/` — `BuiltInSearchEngine`, `CustomSearchEngine`, `home/`, `find/`, `menu/`, `MainActivity`.
