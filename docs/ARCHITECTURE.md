# Orbit Browser Architecture

Orbit Browser is an Android-only browser (`com.sekaiorbit.browser`, `minSdk 29`, `targetSdk 37`) powered by Mozilla GeckoView directly (zero `mozilla.components.*`), with two build flavors (`play` and `full`).

The previous v1 codebase is archived in `archive/orbit-browser-v1/`. The active codebase is a clean-room, fresh-code replication of ClintGecko's complete architecture, UI, and feature set.

## Package Layout (`com.sekaiorbit.browser`)
- `engine/` — **Only** package allowed to import `org.mozilla.geckoview.*`. Exposes `EngineAdapter`, `EngineRuntimeController`, `GeckoEngineAdapter`, and the built-in `assets/orbit-ext/` WebExtension (`webRequest` blocking, passive media scanner, contextmenu hit-testing).
- `app/` — `OrbitApplication` (night mode, system dark state, `CrashHandler`, measurement preferences).
- `base/` — `OrbitActivity` (`FragmentActivity` base with edge-to-edge system bars + dialog tracking).
- `appicon/` — 9 `<activity-alias>` launcher icon options (`AppIconOption`).
- `backup/` — `BackupCrypto` (PBKDF2 + AES-256-GCM), `BackupRepository`, `BackupRestoreScreen`.
- `blocker/` — `WebsiteBlockerManager`, `WebsiteBlockerScreen`.
- `bookmarks/` — `Bookmark`, `BookmarkFolder`, `BookmarkDatabase`, `BookmarkManager`, `BookmarksImportExport`, `BookmarksScreen`.
- `browser/` — `MainActivity`, `SearchOverlay`, `BuiltInSearchEngine`, `CustomSearchEngine`, `home/`, `find/`, `menu/`, `sheets/`, `siteinfo/`, `cookiescontrol/`, `reader/`.
- `crash/` — `CrashHandler` & bug report template.
- `customtab/` — `CustomTabActivity`.
- `customtheme/` — `CustomThemeStore`, `CustomThemeEditorScreen` (`colorpicker-compose`).
- `downloads/` — `DownloadTask`, `DownloadStatus`, `OrbitDownloadManager` (1–8 HTTP `Range` segments + `MediaStore.Downloads` export), `DownloadsScreen`.
- `extensions/` — `OrbitExtension`, `ExtensionsScreen`.
- `grabber/` — `GrabberRepository` (BFS crawler), `GrabberScreen`.
- `history/` — `HistoryItem`, `HistoryManager`, `HistoryScreen`.
- `lucky/` — `LuckySearch`.
- `media/` — `MediaPlaybackService`.
- `mediacapture/` — `MediaCaptureModels`, `MediaCaptureScreen`.
- `parental/` — `ParentalControls`, `ParentalGateDialog`.
- `privacy/` — `PrivacyPrefs`, `PrivacyGuard` (`BiometricPrompt`).
- `profiles/` — `BrowserProfile`, `WebProfiles`, `ActiveProfile`, `ProfileDatabase`, `ProfilesScreen`.
- `settings/` — `SettingsScreen`, `SettingsComponents`, `BrowserSettingsScreen`, `LookAndFeelScreen`, `PrivacySettingsScreen`, `RemainingSettingsPanes` (`SiteSettingsPane`, `AccessibilityPane`, `DownloadSettingsPane`, `DataSaverPane`, `HomepageSettingsPane`).
- `setup/` — `SetupScreen`, `SetupPrefs`.
- `shortcuts/` — `ShortcutsManager`.
- `tabs/` — `BrowserTab`, `TabGroup`, `TabBarPlacement`, `InactiveTabsPolicy`, `TabPreview`, `TabDatabase`, `TabManager`, `TabSessionManager`, `TabThumbnailCache`, `OrbitTabStrip`, `TabMenuScreen`.
- `translation/` — `TranslationManager`.
- `update/` — Flavor-isolated `UpdateChecker` (`full`: GitHub Releases check; `play`: no-op).
- `util/` — `Prefs`, `Safe`, `UrlDisplay`, `SizeFormatter`, `OriginNormalizer`, `Clipboard`, `DataUri`, `RelativeTimestamp`.
- `ui/` & `ui/theme/` — `OrbitComposeTheme`, `FaviconCache`, `OrbitSwitch`, `OrbitCheckbox`, `OrbitRadioButton`, `OrbitSlider`, `OrbitDialog`, `OrbitOutlinedTextField`, `OrbitDropdownMenu`, `AdaptiveLayout`, `SystemBars`.
- `widget/` — `OrbitSearchWidget`, `SearchWidgetReceiver` (Glance AppWidget).
