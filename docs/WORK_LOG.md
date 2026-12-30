# Work log

Every agent adds an entry at the end of each task. Newest at the bottom. Do not edit old entries.

Entry format:
```
## YYYY-MM-DD, agent/tool name, task
- What changed:
- Files:
- Tested (how, result):
- Decisions made (also add to DECISIONS.md):
- Open problems / next step:
```

## 2026-12-25, Claude, project documents created
- What changed: created README.md, AGENTS.md, SECURITY.md, TRADEMARKS.md, CREDITS.md and the docs folder from the planning conversation.
- Files: all documentation. No code.
- Tested: not applicable.
- Decisions made: see DECISIONS.md.
- Open problems / next step: choose whether to keep the name Orbit Browser (O1), then start M0.

## 2026-12-25, Antigravity, add planning docs to repository
- What changed: added README.md, AGENTS.md, SECURITY.md, TRADEMARKS.md, CREDITS.md, and docs/ (ARCHITECTURE.md, DECISIONS.md, ROADMAP.md, WORK_LOG.md) on branch `docs/initial-planning`.
- Files: README.md, AGENTS.md, SECURITY.md, TRADEMARKS.md, CREDITS.md, docs/ARCHITECTURE.md, docs/DECISIONS.md, docs/ROADMAP.md, docs/WORK_LOG.md.
- Tested: verified git status and file contents on branch `docs/initial-planning`.
- Decisions made: none.
- Open problems / next step: review and merge `docs/initial-planning` into `main`, decide on O1 (name) if desired, and begin M0 (empty Android app + CI).

## 2026-12-25, Antigravity, M0 foundation and engine connection
- What changed: scaffolded the Gradle Android project (`app` module) with `play` and `full` flavors, added `EngineAdapter` and `GeckoEngineAdapter` in `engine/` (only package importing `org.mozilla.geckoview.*`), connected it to `MainActivity` and Compose `BrowserApp`, added `EngineBoundaryTest`, and added `.github/workflows/android-ci.yml`.
- Files: gradle/libs.versions.toml, settings.gradle.kts, build.gradle.kts, gradle.properties, app/build.gradle.kts, app/src/main/AndroidManifest.xml, app/src/main/res/values/strings.xml, app/src/play/java/com/sekaiorbit/browser/FlavorConfig.kt, app/src/full/java/com/sekaiorbit/browser/FlavorConfig.kt, app/src/main/java/com/sekaiorbit/browser/branding/AppBranding.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/ui/theme/Theme.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/test/java/com/sekaiorbit/browser/EngineBoundaryTest.kt, .github/workflows/android-ci.yml, docs/ARCHITECTURE.md, docs/WORK_LOG.md.
- Tested: GitHub Actions CI run `51786684435` passed (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayDebug`, `assembleFullDebug`).
- Decisions made: none.
- Open problems / next step: install debug APK on a phone to confirm a blank screen opens, then start M1a (load a test page).

## 2026-12-25, Antigravity, switch workflow to main branch
- What changed: merged `feat/m0-engine-foundation` (including `docs/initial-planning`) into `main`, updated `AGENTS.md` and `docs/DECISIONS.md` (D21) so all work goes directly on `main` until M2 auto-update pipeline is set up, and updated `.github/workflows/android-ci.yml` to run on pushes to `main`.
- Files: AGENTS.md, docs/DECISIONS.md, .github/workflows/android-ci.yml, docs/WORK_LOG.md.
- Tested: pending CI run on `main`.
- Decisions made: D21 in `docs/DECISIONS.md`.
- Open problems / next step: clean up temporary branches and verify CI on `main`.

## 2026-12-25, Antigravity (subagents + Head Reviewer), M1a page loading
- What changed: added `EnginePageState` and `StateFlow<EnginePageState>` to `EngineAdapter`, wired GeckoView `ProgressDelegate` and `ContentDelegate` in `GeckoEngineAdapter` (with `ensureSessionOpen()`), updated `BrowserApp` to show a loading progress bar and full-screen web view, and loaded `https://en.m.wikipedia.org` on launch in `MainActivity` for M1a phone testing.
- Files: app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved after fixing session-open ordering; GitHub Actions CI run `51788609284` passed (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayDebug`, `assembleFullDebug`).
- Decisions made: none.
- Open problems / next step: verify M1a on phone (scroll, zoom, video), then proceed to M1b (address bar, search, back, forward, reload).

## 2026-12-25, Antigravity (subagents + Head Reviewer), M1b navigation & arm64-v8a release APK
- What changed: configured `arm64-v8a` ABI filter and signed `release` APK output in CI; added `canGoBack`, `canGoForward`, `goBack()`, `goForward()`, `reload()`, `stop()`, and `NavigationDelegate` to `engine/`; added `UrlInputResolver` in `security/`; added Material 3 address bar, search, back/forward/reload/stop buttons, and `BackHandler` in `BrowserApp.kt`.
- Files: app/build.gradle.kts, gradle/libs.versions.toml, .github/workflows/android-ci.yml, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/security/UrlInputResolver.kt, app/src/test/java/com/sekaiorbit/browser/security/UrlInputResolverTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; GitHub Actions CI run `51789564070` passed (103 MB `arm64-v8a` release APKs, verified on phone).
- Decisions made: none.
- Open problems / next step: proceed to M1c (tabs) + Material You UI refresh.

## 2026-12-25, Antigravity (subagents + Head Reviewer), M1c multi-tab support & Material You UI
- What changed: added multi-tab session management (`EngineTab`, `EngineTabsState`, `newTab`, `selectTab`, `closeTab`) in `engine/`; upgraded `Theme.kt` to Material You dynamic color (with calm non-neon fallback); redesigned `BrowserApp.kt` with a pill address bar, tab count badge, and `ModalBottomSheet` tab switcher.
- Files: app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/test/java/com/sekaiorbit/browser/engine/EngineTabsStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/theme/Theme.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; GitHub Actions CI run `51790726095` passed.
- Decisions made: none.
- Open problems / next step: proceed to M3 (permissions & safe external links).

## 2026-12-25, Antigravity (subagents + Head Reviewer), M3 permissions & safe external links
- What changed: added `ExternalLinkValidator` (blocking `javascript:`, `file:`, `intent:`, `content:`, `data:` from external intents) and `AndroidManifest.xml` runtime permissions (`CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`) + `http`/`https` `VIEW` intent filter; added `PermissionDelegate` and `PromptDelegate` in `engine/` (`EnginePromptRequest`, `AndroidPermissionRequest`, `FilePickerRequest`); wired Material 3 prompt/permission dialogs, `ActivityResultContracts`, and `onNewIntent` validation in `BrowserApp.kt` and `MainActivity.kt`.
- Files: app/src/main/AndroidManifest.xml, app/src/main/java/com/sekaiorbit/browser/security/ExternalLinkValidator.kt, app/src/test/java/com/sekaiorbit/browser/security/ExternalLinkValidatorTest.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved after nullability fix; GitHub Actions CI run `51791741997` passed.
- Decisions made: none.
- Open problems / next step: proceed to M4 (downloads).

## 2026-12-25, Antigravity (subagents + Head Reviewer), M4 downloads
- What changed: added `EngineDownloadRequest` and `ContentDelegate.onExternalResponse` in `engine/`; added `DownloadRepository` in `data/` using Android `DownloadManager` with filename sanitization, completion notifications, and tap-only opening (never auto-opened); added download confirmation dialog, overflow menu, and Downloads sheet in `BrowserApp.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/data/DownloadRepository.kt, app/src/test/java/com/sekaiorbit/browser/data/DownloadSanitizerTest.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; GitHub Actions CI run `51792297157` passed.
- Decisions made: none.
- Open problems / next step: proceed to M5 (menus, settings, history, bookmarks).

## 2026-12-25, Antigravity (subagents + Head Reviewer), M5 menus, settings, history & bookmarks
- What changed: added `BrowserStorage` in `data/` for persistent bookmarks, history, and privacy settings (`httpsOnly`, `trackerBlocking`); added `engineVersion`, `onContextMenu`, and `applyPrivacySettings` in `engine/`; wired main menu, long-press context menu, Bookmarks/History sheets, Settings switches, and About/Credits section in `BrowserApp.kt` and `MainActivity.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/test/java/com/sekaiorbit/browser/data/BrowserStorageTest.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/ARCHITECTURE.md, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; GitHub Actions CI run `51792990666` passed.
- Decisions made: none.
- Open problems / next step: verify v0.1 (M0–M5) `arm64-v8a` release APK on phone; M2 (auto-update pipeline) and M6 (add-ons) remain for later.

## 2026-12-25, Antigravity (subagents + Head Reviewer), full settings & UI customization
- What changed: expanded `BrowserSettings` (`ThemeMode`, `dynamicColor`, `toolbarAtBottom`, `compactToolbar`, `SearchEngine`, `homePageUrl`, `javaScriptEnabled`, `desktopMode`, `httpsOnly`, `trackerBlocking`); updated `UrlInputResolver` for selectable search engines; added `applyAdvancedSettings` and `clearBrowsingData` in `engine/`; created `SettingsSheet.kt` with categorized Appearance, Search, Privacy, Advanced, About/Credits, and `"Planned"` placeholders for unbuilt features; wired top/bottom/compact toolbar and dynamic theme switching in `BrowserApp.kt`, `Theme.kt`, and `MainActivity.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/test/java/com/sekaiorbit/browser/data/BrowserStorageTest.kt, app/src/main/java/com/sekaiorbit/browser/security/UrlInputResolver.kt, app/src/test/java/com/sekaiorbit/browser/security/UrlInputResolverTest.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/theme/Theme.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; GitHub Actions CI run `51793995690` passed.
- Decisions made: none.
- Open problems / next step: verify updated `arm64-v8a` release APK on phone.

## 2026-12-25, Antigravity (subagents + Head Reviewer), Batch 1 engine & security polish
- What changed: added `OutgoingLinkDecision` / `classifyOutgoingUri` in `security/`; configured strict ETP (`EtpLevel.STRICT`), Total Cookie Protection (`ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS`), and Safe Browsing in `GeckoEngineAdapter`; wired `NavigationDelegate.onLoadRequest` (`target="_blank"` new tabs + external app confirmation with `FLAG_ACTIVITY_REQUIRE_NON_BROWSER`), `ContentDelegate.onCloseRequest`, and `ContentDelegate.onFullScreen` + `exitFullScreen()` with immersive system bars in `BrowserApp.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/security/ExternalLinkValidator.kt, app/src/test/java/com/sekaiorbit/browser/security/ExternalLinkValidatorTest.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; GitHub Actions CI run `51795481345` passed.
- Decisions made: none.
- Open problems / next step: proceed to Batch 2 (UI & UX upgrade).

## 2026-12-25, Antigravity (subagents + Head Reviewer), Batch 2 UI & UX upgrade
- What changed: created `BrowserSheets.kt` with 2-column grid tab switcher (`"Close all"` + `"New tab"`) and tiered bottom-sheet overflow menu (quick nav/share row + one-tap Clear browsing data); updated `BrowserApp.kt` with wider URL pill, clean domain display when unfocused, long-press Top/Bottom toggle, bookmark/history omnibar suggestions, and Undo snackbar on tab close.
- Files: app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/ARCHITECTURE.md, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; GitHub Actions CI run `51796181098` passed.
- Decisions made: none.
- Open problems / next step: verify CI passes and test the `arm64-v8a` release APK on phone.

## 2026-12-25, Antigravity (subagents + Head Reviewer), security & stability hardening
- What changed: hardened `ExternalLinkValidator` (control-char stripping, `about:blank` only, `blob:`/`filesystem:`/`view-source:`/`jar:`/`resource:`/`moz-extension:` blocking, `\`/`@` authority rejection); added `data_extraction_rules.xml`, `POST_NOTIFICATIONS`, and `uiMode|fontScale` configChanges in `AndroidManifest.xml`; added prompt queue, `onCrash`/`onKill`, `onLoadError`, `session.setActive` tab throttling, `Intent.URI_INTENT_SCHEME` parsing, and empty-permission rejection in `GeckoEngineAdapter`; added status bar contrast sync in `Theme.kt`, `FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY` guard in `MainActivity.kt`, `imePadding()`, `PageErrorOverlay`, and confirmation dialogs in `BrowserApp.kt`.
- Files: app/src/main/res/xml/data_extraction_rules.xml, app/src/main/AndroidManifest.xml, app/src/main/java/com/sekaiorbit/browser/security/ExternalLinkValidator.kt, app/src/test/java/com/sekaiorbit/browser/security/ExternalLinkValidatorTest.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/theme/Theme.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; GitHub Actions CI run `51797934158` passed.
- Decisions made: none.
- Open problems / next step: proceed to ClintGecko-inspired engine & UI improvements.

## 2026-12-25, Antigravity (subagents + Head Reviewer), ClintGecko Batch A engine & correctness fixes
- What changed: added `viewportMode` for Desktop Mode, `ProgressDelegate.onSecurityChange` (`isSecure`), `onSessionStateChange` + `restoreState` crash recovery, `PermissionDelegate.onMediaPermissionRequest` (WebRTC camera/mic) + silent `PERMISSION_AUTOPLAY_INAUDIBLE`, case-insensitive download headers + `response.body?.close()`, human-readable `WebRequestError` messages, and `onForeground`/`onBackground`/`onTrimMemory` lifecycle hooks.
- Files: app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; GitHub Actions CI run `51799873375` passed.
- Decisions made: none.
- Open problems / next step: proceed to Batch B (gestures, animations, AMOLED, expressive progress).

## 2026-12-25, Antigravity (subagents + Head Reviewer), ClintGecko Batch B gestures, animations & expressive UI
- What changed: added `amoledDark` setting & true-black AMOLED theme support; added horizontal URL-pill swipe to switch tabs with directional `AnimatedContent` slide transition, vertical URL-pill swipe to open tabs, long-press tab badge to open a new tab, `"Paste & Go"` chip in omnibar suggestions, swipe-to-close tab cards, Material 3 Expressive wavy progress indicator, and `ModalBottomSheet` link context menu.
- Files: app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/test/java/com/sekaiorbit/browser/data/BrowserStorageTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/theme/Theme.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; GitHub Actions CI run `51800516894` passed.
- Decisions made: none.
- Open problems / next step: verify CI passes and test on phone.

## 2026-12-25, Antigravity, Home Page & Full-Screen Settings Hub UI redesign
- What changed: added `material-icons-extended` (Apache-2.0); created `HomePage.kt` (app icon badge, time greeting, centered pill search bar, 4 quick-action tiles, Favorites card); rewrote `SettingsSheet.kt` into a full-screen `SettingsScreen` Hub + 7 sub-pages (`Browser`, `Look & Feel`, `Privacy & Security`, `Site Settings`, `Downloads`, `Data Saver`, `About & Credits`) with `24.dp` grouped cards and `12.dp` icon tiles; added Home button and `HomePage`/`SettingsScreen` wiring in `BrowserApp.kt`.
- Files: gradle/libs.versions.toml, app/build.gradle.kts, app/src/main/java/com/sekaiorbit/browser/ui/HomePage.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/ARCHITECTURE.md, docs/WORK_LOG.md.
- Tested: verified zero `org.mozilla.geckoview` imports in `ui/`; GitHub Actions CI run `51802224004` passed.
- Decisions made: none.
- Open problems / next step: verify CI passes and test the `arm64-v8a` release APK on phone.

## 2026-12-25, Antigravity, Home screen default, speed-dial shortcuts & wallpaper customization
- What changed: replaced Wikipedia default URL with `about:blank` (native Home screen) across `BrowserSettings`, `EngineAdapter`, and `SettingsScreen`; added custom gallery wallpaper (`saveHomepageWallpaper`, `clearHomepageWallpaper`), image dimming & blur sliders, full-brightness toggle, and speed-dial shortcuts (`HomeShortcut`, `addShortcut`, `removeShortcut`, 5-column grid with `+` and long-press remove) in `HomePage.kt` and `SettingsPage.HOMEPAGE`.
- Files: app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/test/java/com/sekaiorbit/browser/data/BrowserStorageTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/HomePage.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: GitHub Actions CI run `51804137538` passed.
- Decisions made: none.
- Open problems / next step: add Find in Page, Accessibility, Privacy & Downloads settings.

## 2026-12-25, Antigravity, Find in Page, Accessibility, Privacy & Downloads features
- What changed: added `UrlInputResolver.stripTrackingParams` (with unit tests); added `EngineFindResult`, `findInPage`, `findNext`, `findPrevious`, `clearFindInPage` (`GeckoSession.finder`), and `applyAccessibilitySettings` (`automaticFontSizeAdjustment`, `fontSizeFactor`, `forceUserScalableEnabled`) in `engine/`; added `stripTrackingParams`, `blockScreenshots` (`FLAG_SECURE`), `clearDataOnExit`, `automaticFontSize`, `fontSizePercent`, `forceZoom`, `quickDownload`, `downloadWifiOnly` (`setAllowedOverMetered`), and `keepScreenOnDownloads` (`FLAG_KEEP_SCREEN_ON`) across `BrowserStorage`, `DownloadRepository`, `SettingsSheet` (Accessibility sub-page + Privacy/Downloads + Translations/Website Blocker/Video Player/Extensions placeholders), `BrowserSheets`, `BrowserApp` (`FindInPageBar`), and `MainActivity`.
- Files: app/src/main/java/com/sekaiorbit/browser/security/UrlInputResolver.kt, app/src/test/java/com/sekaiorbit/browser/security/UrlInputResolverTest.kt, app/src/main/java/com/sekaiorbit/browser/data/DownloadRepository.kt, app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/test/java/com/sekaiorbit/browser/data/BrowserStorageTest.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: verified zero `org.mozilla.geckoview` imports outside `engine/`; GitHub Actions CI run `51806382428` passed.
- Decisions made: none.
- Open problems / next step: add Website Blocker and Print/PDF + Copy Clean Link.

## 2026-12-25, Antigravity, Website Blocker & Print/PDF + Copy Clean Link
- What changed: added `DomainBlocker` (with unit tests in `DomainBlockerTest.kt`) and `WebsiteBlockerRepository` (MIT-licensed StevenBlack category lists + custom domains); wired `setDomainBlocklist` in `GeckoEngineAdapter.onLoadRequest` and `printCurrentPage` via `GeckoSession.saveAsPdf()` + `GeckoViewPrintDocumentAdapter` + `PrintManager`; added `WebsiteBlockerScreen.kt` (`WebsiteBlockerContent`) and wired `SettingsPage.WEBSITE_BLOCKER`, `"Copy clean link"`, and `"Print / Save as PDF"` in `OverflowMenuSheetContent`; updated `CREDITS.md`.
- Files: CREDITS.md, app/src/main/java/com/sekaiorbit/browser/security/DomainBlocker.kt, app/src/test/java/com/sekaiorbit/browser/security/DomainBlockerTest.kt, app/src/main/java/com/sekaiorbit/browser/data/WebsiteBlockerRepository.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/WebsiteBlockerScreen.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, docs/WORK_LOG.md.
- Tested: GitHub Actions CI run `51808208262` passed.
- Decisions made: none.
- Open problems / next step: add Private/Incognito tabs, Per-Site Info/Shields sheet, and Reader Mode.

## 2026-12-25, Antigravity, Private/Incognito tabs & Per-Site Info/Shields sheet
- What changed: added `isPrivate` to `EnginePageState` / `EngineTab` and `newTab(url, isPrivate)` using `GeckoSessionSettings.Builder().usePrivateMode(isPrivate)` in `engine/`; added Private tab creation on `HomePage` and `TabsGridSheetContent`, suppressed history recording / history omnibar suggestions / undo snackbar and enforced `FLAG_SECURE` for private tabs; added `SiteInfoSheetContent` (tappable from the address bar security/private icon) with HTTPS status, JS, Desktop Mode, Tracker Blocking, and Website Blocker shortcut.
- Files: app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/HomePage.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: GitHub Actions CI run `51809156301` passed.
- Decisions made: none.
- Open problems / next step: implement Reader Mode.

## 2026-12-25, Antigravity, Reader Mode
- What changed: added built-in `reader@orbit.browser` WebExtension (`assets/reader/manifest.json` + `reader.js`) using GeckoView `WebExtensionController.ensureBuiltIn` and `PortDelegate` native messaging to extract article title, byline, site name, and paragraphs; added `EngineReaderArticle`, `readerArticle`, `extractReaderArticle()`, and `clearReaderArticle()` to `EngineAdapter` / `GeckoEngineAdapter`; created `ReaderModeOverlay.kt` (Light/Sepia/Dark themes + A-/A+ font sizing) and wired `"Reader Mode"` in `OverflowMenuSheetContent` and `BrowserApp.kt`; removed the Reader Mode placeholder from `SettingsSheet.kt`.
- Files: app/src/main/assets/reader/manifest.json, app/src/main/assets/reader/reader.js, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/ReaderModeOverlay.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: GitHub Actions CI run `51809825861` passed.
- Decisions made: none.
- Open problems / next step: implement M6 Extensions + Developer Mode, remaining Planned settings, and M2 pipeline.

## 2026-12-25, Antigravity, M6 Extensions & Developer Mode add-on install
- What changed: added `EngineExtension`, `EngineExtensionInstallPrompt`, `refreshExtensions`, `installExtension`, `setExtensionEnabled`, `setExtensionPrivateAllowed`, `uninstallExtension`, and `WebExtensionController.PromptDelegate` (`onInstallPromptRequest`) in `engine/`; added `developerModeExtensions` to `BrowserStorage`; created `ExtensionsScreen.kt` (`ExtensionsContent`) with Mozilla Add-ons browser button, Developer Mode toggle, `.xpi` file picker & URL installer, enable/private/uninstall controls; wired Extensions in `SettingsSheet.kt`, `BrowserSheets.kt`, and `BrowserApp.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/main/java/com/sekaiorbit/browser/ui/ExtensionsScreen.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: GitHub Actions CI run `51811115131` passed.
- Decisions made: none.
- Open problems / next step: implement Data Saver, Disable Images/Autoplay, Categorize Downloads, and Custom Themes.

## 2026-12-25, Antigravity, Data Saver, Disable Images/Autoplay, Categorize Downloads & Custom Themes
- What changed: added `ColorPalette` (`Orbit Blue`, `Ocean Teal`, `Forest Green`, `Sunset Amber`, `Roseberry`), `categorizeDownloads`, `dataSaver`, `disableImages`, and `disableAutoplay` in `BrowserStorage` and `Theme.kt`; added `Orbit/<Category>` subfolder routing (`resolveSubfolder`) in `DownloadRepository` with unit tests in `DownloadSanitizerTest`; added `applyDataSaverSettings` in `engine/` (`background.js` `webRequest` image blocking via `orbitSaver` port + `PERMISSION_AUTOPLAY_*` blocking in `PermissionDelegate`); replaced placeholders in `SettingsSheet.kt` and wired in `BrowserApp.kt` & `MainActivity.kt`.
- Files: app/src/main/assets/reader/manifest.json, app/src/main/assets/reader/background.js, app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/main/java/com/sekaiorbit/browser/data/DownloadRepository.kt, app/src/test/java/com/sekaiorbit/browser/data/DownloadSanitizerTest.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/theme/Theme.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, docs/WORK_LOG.md.
- Tested: GitHub Actions CI run `51812171616` passed.
- Decisions made: none.
- Open problems / next step: implement Video Player/PiP, Translations, VPN/Proxy List, and M2 pipeline.

## 2026-12-25, Antigravity, Video Player/PiP, Translations, VPN/Proxy & M2 Engine Update Pipeline
- What changed: added generic HTML5 video fullscreen gestures (`video.js`) and Picture-in-Picture (`supportsPictureInPicture="true"`, `onUserLeaveHint` in `MainActivity.kt`) + `SettingsPage.VIDEO_PLAYER`; added `translateCurrentPage` / `restoreTranslatedPage` via `GeckoSession.sessionTranslation` + `SettingsPage.TRANSLATIONS` and `"Translate page"` in `OverflowMenuSheetContent`; added `VpnProxyScreen.kt` (`SettingsPage.VPN_PROXY`) with manual HTTP/SOCKS5 proxy config, system VPN shortcut, and provider extension links (D13); added `.github/workflows/geckoview-update.yml` (M2 automated GeckoView Maven check & PR into `beta`).
- Files: app/src/main/AndroidManifest.xml, app/src/main/assets/reader/manifest.json, app/src/main/assets/reader/video.js, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/VpnProxyScreen.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, .github/workflows/geckoview-update.yml, docs/WORK_LOG.md.
- Tested: GitHub Actions CI run `51813138126` passed.
- Decisions made: none.
- Open problems / next step: wire release keystore signing into CI and `app/build.gradle.kts`.

## 2026-12-26, Antigravity, Release keystore signing
- What changed: added `signingConfigs.release` in `app/build.gradle.kts` driven by `ORBIT_KEYSTORE_PATH`, `ORBIT_KEYSTORE_PASSWORD`, `ORBIT_KEY_ALIAS`, and `ORBIT_KEY_PASSWORD`; updated `.github/workflows/android-ci.yml` to decode `ORBIT_KEYSTORE_BASE64`, build signed `play` and `full` release APKs, verify the SHA-256 signing certificate with `apksigner`, and delete the temporary keystore with `if: always()`.
- Files: app/build.gradle.kts, .github/workflows/android-ci.yml, docs/WORK_LOG.md.
- Tested: GitHub Actions CI run `51882435200` passed (`apksigner` SHA-256 verified).
- Decisions made: none.
- Open problems / next step: set Orbit Browser launcher & Home screen logo.

## 2026-12-26, Antigravity, Set Orbit Browser default logo & launcher icon
- What changed: generated adaptive and legacy mipmap launcher icons (`mipmap-anydpi-v26` + `mipmap-mdpi`..`xxxhdpi`) and `drawable-nodpi/orbit_logo.png` from the provided Orbit logo; configured `android:icon` and `android:roundIcon` in `AndroidManifest.xml`; replaced the old `Icons.Filled.Public` placeholder on `HomePage.kt` with `R.drawable.orbit_logo`.
- Files: app/src/main/AndroidManifest.xml, app/src/main/java/com/sekaiorbit/browser/ui/HomePage.kt, app/src/main/res/values/ic_launcher_background.xml, app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml, app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml, app/src/main/res/drawable-nodpi/ic_launcher_foreground.png, app/src/main/res/drawable-nodpi/orbit_logo.png, app/src/main/res/mipmap-*/ic_launcher*.png, docs/WORK_LOG.md.
- Tested: GitHub Actions CI run `51923259406` triggered on `main`.
- Decisions made: none.
- Open problems / next step: reorganize Settings Hub by connection and use cases.

## 2026-12-26, Antigravity, Reorganize Settings Hub by connection & use cases
- What changed: grouped `SettingsPage.HUB` into `Browsing & Appearance`, `Tools & Media` (Extensions, Video Player, Translations), `Privacy, Security & Network` (Privacy & Security, Website Blocker, Site Settings, VPN & Proxy), `Downloads & Data`, and `About`; moved Address Bar Position into `Look & Feel` alongside Compact Toolbar so all layout and theme settings stay together.
- Files: app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: add local Orbit Profile and Backup/Restore + Auto backup.

## 2026-12-26, Antigravity, Local Orbit Profile & Backup/Restore + Auto backup
- What changed: added `OrbitProfile` (editable name, custom avatar or Orbit logo, active-minute leveling `100m = 1 LV`, bookmarks/history/downloads/backup counters) and `BackupSettings` in `BrowserStorage.kt`; created `BackupRepository.kt` (portable JSON export/restore + scheduled auto-backup to SAF folder or `Download/Orbit Browser Backup` with overwrite option) and unit tests in `BackupRepositoryTest.kt`; created `OrbitProfileCard.kt` and `BackupRestoreScreen.kt` (Internal Service Backup/Restore + Auto backup toggle, folder picker, overwrite toggle, and 0d..30d frequency slider); wired into `SettingsSheet.kt`, `BrowserApp.kt`, and `MainActivity.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/main/java/com/sekaiorbit/browser/data/BackupRepository.kt, app/src/test/java/com/sekaiorbit/browser/data/BackupRepositoryTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/OrbitProfileCard.kt, app/src/main/java/com/sekaiorbit/browser/ui/BackupRestoreScreen.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: add Brave-style Site Settings permissions & defaults.

## 2026-12-26, Antigravity, Site permissions & content settings (Brave defaults)
- What changed: added `SitePermissionMode` (`BLOCKED`, `ASK`, `ALLOWED`) and all 15 site permission defaults plus Content toggles (`blockThirdPartyCookies`, `javaScriptEnabled`, `allowPopupsAndRedirects`, `allowSound`, `allowProtectedContent`, `allowOnDeviceSiteData`, `desktopMode`, `quickDownload`, `jsOptimizationEnabled`, `disableAutoplay = false`, `autoRemoveUnusedPermissions`) matching Brave's defaults (excluding Ethereum/Solana/Google sign-in); enforced location/camera/microphone/notifications/protected-content/storage/sound/autoplay in `GeckoEngineAdapter` via `EngineSitePermissionPolicy`; built full interactive `SiteSettingsPage` in `SettingsSheet.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: add Brave Rust adblock (`adblock-rust`) engine and Settings UI.

## 2026-12-26, Antigravity, Brave Rust Ad Blocker (`adblock-rust`) + Settings UI
- What changed: added `rust/orbit-adblock` crate (`adblock` MPL-2.0 + `jni` MIT/Apache-2.0) with Rust unit tests and JNI bridge (`BraveAdblockBridge.kt`); added `AdblockRepository.kt` (Off/Standard/Aggressive modes, EasyList, EasyPrivacy, Peter Lowe's List, Fanboy's Annoyance List, custom ABP filters, blocked counter) and unit tests (`AdblockRepositoryTest.kt`); created `AdblockScreen.kt` (`SettingsPage.ADBLOCK`); wired `orbitAdblock` native messaging in `background.js`, `GeckoEngineAdapter.kt`, `BrowserApp.kt`, and `MainActivity.kt`; added Rust `aarch64-linux-android` cross-compile step in `.github/workflows/android-ci.yml`; updated `CREDITS.md` and `.gitignore`.
- Files: CREDITS.md, .gitignore, .github/workflows/android-ci.yml, rust/orbit-adblock/Cargo.toml, rust/orbit-adblock/src/lib.rs, app/src/main/assets/reader/background.js, app/src/main/java/com/sekaiorbit/browser/security/BraveAdblockBridge.kt, app/src/main/java/com/sekaiorbit/browser/data/AdblockRepository.kt, app/src/test/java/com/sekaiorbit/browser/data/AdblockRepositoryTest.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/AdblockScreen.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: unify Ad Blocker, Tracker Blocking, and Website Blocker into one screen.

## 2026-12-26, Antigravity, Unified Ad Blocker & Blockers screen
- What changed: combined Brave Rust Ad Blocker (`AdblockSettingsContent`), Enhanced Tracker Blocking, and Category Website Blocker (`WebsiteBlockerContent`) into a single unified `Ad Blocker & Blockers` screen in `SettingsSheet.kt`, and consolidated the Settings Hub entry under `Privacy, Security & Network`.
- Files: app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: redesign overflow menu bottom sheet with profile card, circular quick-toggles, and 2-column action grid.

## 2026-12-26, Antigravity, Modern Overflow Menu bottom sheet redesign
- What changed: redesigned `OverflowMenuSheetContent` in `BrowserSheets.kt` and wired in `BrowserApp.kt` with the Orbit Profile header card (avatar, level, backup chip, clear data & settings icons), 4 circular quick-toggle pills (VPN, Data Saver, Ad Blocker, Dark mode), a 2-column rounded action tile grid (Bookmarks, Downloads, History, Reader Mode, Find in page, Translate, Extensions, Private tab, Copy clean link, Print/PDF), and bottom settings shortcuts (Appearance, Backup & restore, Ad Blocker & Blockers, Settings & About).
- Files: app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: redesign Home screen, add web app favicons, and build full-screen Tab Management UI.

## 2026-12-26, Antigravity, Web App Favicons, Home Screen & Tab Manager redesign
- What changed: added `FaviconCache.kt` and `SiteFavicon.kt` (memory + disk cached website logos) so Home screen shortcuts and tab cards display real site icons; updated `HomePage.kt` with top 5-column favicon speed-dial grid, wallpaper center showcase, bottom search pill, and 2-pill Bookmarks/Private row; added `tabThumbnails` and `captureActiveTabThumbnail()` via `GeckoView.capturePixels()` in `engine/`; created full-screen `TabsScreen.kt` (`TabsManagerOverlay`) with Active/Private pill toggle, search filter, Grid/Carousel/List layout modes, live previews, and floating bottom bar; wired in `BrowserApp.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/FaviconCache.kt, app/src/main/java/com/sekaiorbit/browser/ui/SiteFavicon.kt, app/src/main/java/com/sekaiorbit/browser/ui/HomePage.kt, app/src/main/java/com/sekaiorbit/browser/ui/TabsScreen.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: remove white status bar strip and hide duplicate toolbar on Home screen.

## 2026-12-26, Antigravity, Edge-to-edge status bar & single Home search bar
- What changed: removed outer `systemBarsPadding()` white status bar strip in `BrowserApp.kt` so `HomePage` wallpaper and `MaterialTheme.colorScheme.background` render edge-to-edge behind the transparent status bar; hid the extra `BrowserTopBar` when `isHomePage && !isAddressFocused` so only the Home screen search bar is visible (and appears focused when tapped); added Tabs count badge and Profile/Menu button to `HomePage.kt` bottom bar.
- Files: app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/ui/HomePage.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: enable direct Mozilla Add-ons Store inline `.xpi` installation.

## 2026-12-26, Antigravity, Direct Mozilla Add-ons Store extension install
- What changed: enabled `extensionsWebAPIEnabled(true)` on `GeckoRuntimeSettings.Builder` (`mozAddonManager`) and intercepted `.xpi` / `application/x-xpinstall` responses in `GeckoEngineAdapter.onExternalResponse` to call `installExtension(url)` directly (triggering the native permission prompt) instead of downloading to local storage; added installed extensions summary in `OverflowMenuSheetContent`.
- Files: app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: add background audio/video playback service and PiP controls.

## 2026-12-26, Antigravity, Background media playback service & PiP toolbar button
- What changed: added `MediaPlaybackService` (foreground `mediaPlayback` service with `MediaSession` and Play/Pause/Stop notification controls); added `EngineMediaState`, `MediaSession.Delegate`, `setBackgroundPlaybackEnabled`, `mediaPlay/Pause/Stop`, and background `session.setActive(true)` retention for playing media in `GeckoEngineAdapter`; added `backgroundPlayback` setting, toolbar Picture-in-Picture button (`Icons.Filled.PictureInPictureAlt`) when media is active, and `onUserLeaveHint` auto-PiP when playing or fullscreen.
- Files: app/src/main/AndroidManifest.xml, app/src/main/java/com/sekaiorbit/browser/media/MediaPlaybackService.kt, app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: test background playback, media notification controls, and PiP on phone.


## 2026-12-26, Antigravity, Brave-style Ad Blocker fix & mutual exclusion with Gecko ETP
- What changed: fixed `m.youtube.com` stalling by moving `adblockBridge.rebuildEngine()` off the main thread (`Dispatchers.Default`), skipping `main_frame` in `background.js`, and skipping same-site (first-party) requests in `BraveAdblockBridge.shouldEvaluateRequest` when in `Standard` mode; separated **Brave Ad Blocker (`adblock-rust`)** and **Gecko Enhanced Tracking Protection (GeckoView ETP)** on the unified `Ad Blocker & Blockers` screen with toggle switches for every blocker (including third-party cookies, tracking parameter stripping, and pop-ups/redirects); enforced mutual exclusion so enabling Brave Ad Blocker turns off Gecko ETP and vice versa (defaulting `trackerBlocking = false` while Brave `Standard` is on).
- Files: app/src/main/assets/reader/background.js, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/security/BraveAdblockBridge.kt, app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/main/java/com/sekaiorbit/browser/ui/AdblockScreen.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: verify `m.youtube.com` loads with Brave Standard Ad Blocker enabled and confirm mutual-exclusion toggles on phone.


## 2026-12-26, Antigravity, Filter list download reliability & error reporting
- What changed: added `User-Agent`, redirect handling, `fallbackUrl` mirrors (`easylist-downloads.adblockplus.org` and Peter Lowe plaintext), atomic temp-file writes, and `lastError` surfacing in `AdblockRepository.kt` and `AdblockScreen.kt`; also fixed `Aggressive` chip text wrapping on `AdblockScreen.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/AdblockRepository.kt, app/src/main/java/com/sekaiorbit/browser/ui/AdblockScreen.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: verify filter lists download cleanly on phone.


## 2026-12-26, Antigravity, Full in-app Live Logs & Diagnostics with .txt export
- What changed: added thread-safe `OrbitLogger` ring-buffer logger (`OrbitLogger.kt`) with unit tests (`OrbitLoggerTest.kt`), created `LogsScreen.kt` (`LogsScreenContent`) with live tailing, pause/resume, category filters (`All`, `Adblock`, `Nav`, `Errors`), search, Copy, Share, Clear, and `.txt` export via `CreateDocument`; instrumented `GeckoEngineAdapter.kt` and `AdblockRepository.kt` to log engine init, `orbitSaver` port events, `orbitAdblock` blocks/rebuilds, navigation lifecycle/errors, and filter list downloads; wired `SettingsPage.LOGS` in `SettingsSheet.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/OrbitLogger.kt, app/src/test/java/com/sekaiorbit/browser/data/OrbitLoggerTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/LogsScreen.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/data/AdblockRepository.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: open Live Logs & Diagnostics on phone while loading `m.youtube.com` with Brave Standard Ad Blocker enabled and export/inspect the log.


## 2026-12-26, Antigravity, Sync JS Adblock fast-path (fix 92s YouTube stall) & Logcat code-editor viewer
- What changed: eliminated the 92-second `sendNativeMessage` IPC bottleneck on `m.youtube.com` by pushing simple `||host^` rules (`fastBlockedHosts`) over `orbitSaver` to `background.js` so first-party requests, media/font/stylesheet types, and host-rule blocks resolve synchronously in JS with zero blocking IPC; added real-time process `logcat` capture (`OrbitLogger.startLogcatCapture()`) in `MainActivity` + `OrbitLogger.kt` and upgraded `LogsScreen.kt` to an Android Studio / VS Code style dark monospace console with line numbers, level badges, wrap/horizontal-scroll toggle, and `.txt` export.
- Files: app/src/main/assets/reader/background.js, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/data/OrbitLogger.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/ui/LogsScreen.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: verify `m.youtube.com` loads in 1-2s with Brave Standard Ad Blocker enabled and check Logcat + App logs in Live Logs & Diagnostics.


## 2026-12-26, Antigravity, Fix Live Logs header layout, filter noisy logcat tags & block YouTube video ads
- What changed: fixed `LogsScreen.kt` top bar layout (split line-count/status and the 6 action buttons into 2 rows so text never squishes vertically); filtered noisy Android SurfaceView/OEM `logcat` tags in `OrbitLogger.kt`; added synchronous YouTube ad-URL blocking in `background.js` plus `youtube_adblock.js` content script (`manifest.json`) to hide YouTube promoted/overlay ads and auto-skip `.ad-showing` video ads when Brave Ad Blocker is enabled.
- Files: app/src/main/java/com/sekaiorbit/browser/ui/LogsScreen.kt, app/src/main/java/com/sekaiorbit/browser/data/OrbitLogger.kt, app/src/main/assets/reader/youtube_adblock.js, app/src/main/assets/reader/manifest.json, app/src/main/assets/reader/background.js, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: verify Live Logs UI and YouTube ad-free playback on phone.


## 2026-12-26, Antigravity, Brave adblock cosmetic CSS filtering & Shields toggles
- What changed: added `nativeCosmeticCss` (`engine.url_cosmetic_resources`) in `rust/orbit-adblock/src/lib.rs` (with Rust unit test) and `BraveAdblockBridge.getCosmeticCss`; wired `orbitAdblockCosmetic` message delegate in `GeckoEngineAdapter.kt`, `cosmetic_adblock.js` content script (`manifest.json`, `background.js`), and `cosmeticEnabled` gating for `youtube_adblock.js`; added `cosmeticFiltering` toggle in `AdblockRepository.kt` and `AdblockScreen.kt`, plus `Upgrade connections to HTTPS` and `Block scripts` toggles on the unified `Ad Blocker & Blockers` screen in `SettingsSheet.kt`.
- Files: rust/orbit-adblock/src/lib.rs, app/src/main/java/com/sekaiorbit/browser/security/BraveAdblockBridge.kt, app/src/main/java/com/sekaiorbit/browser/data/AdblockRepository.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/main/assets/reader/cosmetic_adblock.js, app/src/main/assets/reader/youtube_adblock.js, app/src/main/assets/reader/background.js, app/src/main/assets/reader/manifest.json, app/src/main/java/com/sekaiorbit/browser/ui/AdblockScreen.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, docs/WORK_LOG.md.
- Tested: pending GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: verify cosmetic element hiding across sites and Brave Shields toggles on phone.


## 2026-12-26, Antigravity (subagents + Head Reviewer), ClintGecko Step 0: Archive Brave adblock & Extension Options/Auto-Update
- What changed: archived Brave `adblock-rust` code (`rust/orbit-adblock`, `BraveAdblockBridge.kt`, `AdblockRepository.kt`, `AdblockRepositoryTest.kt`, `AdblockScreen.kt`, `cosmetic_adblock.js`, `youtube_adblock.js`) into `archive/brave-adblock/` and removed Rust/NDK build from `.github/workflows/android-ci.yml`; added Extension `optionsPageUrl` + `openExtensionOptions` + `updateAllExtensions` in `engine/` and `ExtensionsScreen.kt`, plus `autoUpdateExtensions` / `wifiOnlyExtensionUpdates` in `BrowserStorage.kt`.
- Files: archive/brave-adblock/*, .github/workflows/android-ci.yml, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/main/assets/reader/background.js, app/src/main/assets/reader/manifest.json, app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/ExtensionsScreen.kt, app/src/test/java/com/sekaiorbit/browser/data/BrowserStorageTest.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; CI skipped for intermediate step per owner workflow.
- Decisions made: none.
- Open problems / next step: proceed to Step 1 (Privacy & Security parity: DoH, GPC, WebRTC leak protection, Fingerprinting protection, App Lock, Incognito keyboard, Auto-clear clipboard).


## 2026-12-26, Antigravity (subagents + Head Reviewer), ClintGecko Step 1: Privacy & Security parity
- What changed: added `DohProvider` (Off/Cloudflare/Google/Quad9/Custom), Global Privacy Control (`globalPrivacyControl`), `fingerprintingProtection`, `webrtcLeakProtection`, Biometric/Screen-Lock `appLockEnabled` (`USE_BIOMETRIC` + `BiometricPrompt` + lock screen overlay), `incognitoKeyboard`, and `autoClearClipboard` across `BrowserStorage.kt`, `EngineAdapter.kt`, `GeckoEngineAdapter.kt`, `MainActivity.kt`, `BrowserApp.kt`, `SettingsSheet.kt`, and `AndroidManifest.xml`.
- Files: app/src/main/AndroidManifest.xml, app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/test/java/com/sekaiorbit/browser/data/BrowserStorageTest.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer verified + `USE_BIOMETRIC` fix applied; CI skipped for intermediate step per owner workflow.
- Decisions made: none.
- Open problems / next step: proceed to Step 2 (ADM — Advanced Download Manager).


## 2026-12-26, Antigravity (subagents + Head Reviewer), ClintGecko Step 2: ADM (Advanced Download Manager)
- What changed: added multi-threaded/multi-part download engine `AdmDownloadManager.kt` (up to 8 parallel HTTP `Range` parts, single-stream resume, speed limiter, scheduled start, custom SAF folder + `MediaStore.Downloads` output) with unit tests in `AdmDownloadTest.kt`; created `AdmScreen.kt` (`AdmSheetContent`, `AddAdmUrlDialog`, `AdmConfigCard`, `AdmTaskCard`) and wired ADM Queue + System Downloads tabs in `BrowserApp.kt`, `MainActivity.kt`, and `SettingsSheet.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/AdmDownloadManager.kt, app/src/test/java/com/sekaiorbit/browser/data/AdmDownloadTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/AdmScreen.kt, app/src/main/java/com/sekaiorbit/browser/MainActivity.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved after fixing `coroutineScope`, `ensureActive()`, SAF stream null-check, `release()`, and `stateLock`; CI skipped for intermediate step per owner workflow.
- Decisions made: none.
- Open problems / next step: proceed to Step 3 (Media Capture: video, audio, HLS/M3U8, DASH, subtitle stream detector).


## 2026-12-26, Antigravity (subagents + Head Reviewer), ClintGecko Step 3: Media Capture
- What changed: added passive non-blocking `webRequest` + DOM `<video>/<audio>/<source>/<track>` stream capture in `background.js` and `video.js`; exposed `CapturedMediaKind` (`VIDEO`, `AUDIO`, `STREAM`, `SUBTITLE`), `EngineCapturedMedia`, `capturedMedia`, and `clearCapturedMedia()` in `EngineAdapter.kt` and `GeckoEngineAdapter.kt` (with `classifyCapturedMedia` unit tests in `EnginePageStateTest.kt`); created `MediaCaptureScreen.kt` (`MediaCaptureSheetContent` with filters, ADM download, and external player launch) and wired `"Media (N)"` in `BrowserSheets.kt` and `BrowserApp.kt`.
- Files: app/src/main/assets/reader/background.js, app/src/main/assets/reader/video.js, app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/MediaCaptureScreen.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: `node --check` passed on `background.js` and `video.js`; Head Reviewer approved; CI skipped for intermediate step per owner workflow.
- Decisions made: none.
- Open problems / next step: proceed to Step 4 (Web Grabber).


## 2026-12-26, Antigravity (subagents + Head Reviewer), ClintGecko Step 4: Web Grabber
- What changed: added `WebGrabberRepository.kt` (depth 1–3 same-host BFS crawl, resource extraction for video/image/audio/docs/archives/subtitles, HEAD size probe) with unit tests in `WebGrabberRepositoryTest.kt`; created `GrabberScreen.kt` (`WebGrabberSheetContent` with depth chips, category/extension/search/min-size filters, preview dialog, and batch ADM download / add paused); wired `"Web Grabber"` in `BrowserSheets.kt` and `BrowserApp.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/WebGrabberRepository.kt, app/src/test/java/com/sekaiorbit/browser/data/WebGrabberRepositoryTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/GrabberScreen.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer verified after fixing `fetchHtml` chunked read loop and `DisposableEffect` cleanup; CI skipped for intermediate step per owner workflow.
- Decisions made: none.
- Open problems / next step: proceed to Step 5 (500-combo Theme Engine, Custom Palette Builder & 9 Launcher Icon Aliases).


## 2026-12-26, Antigravity (subagents + Head Reviewer), ClintGecko Step 5: 500-Combo Themes, Custom Palette & 9 Launcher Icons
- What changed: added 50 curated Material 3 accent colors × Light/Dark × 5 surface intensities (500 theme combinations), custom Light/Dark primary & surface palette builder with live preview, and 9 `<activity-alias>` launcher icon options (`PackageManager.setComponentEnabledSetting`) across `BrowserStorage.kt`, `BrowserStorageTest.kt`, `AndroidManifest.xml`, `Theme.kt`, `BrowserApp.kt`, and `SettingsSheet.kt`; updated `docs/ARCHITECTURE.md`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/test/java/com/sekaiorbit/browser/data/BrowserStorageTest.kt, app/src/main/AndroidManifest.xml, app/src/main/java/com/sekaiorbit/browser/ui/theme/Theme.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, docs/ARCHITECTURE.md, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; triggering full GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: verify final CI build and test all ClintGecko features on phone.


## 2026-12-26, Antigravity (subagents + Head Reviewer), ClintGecko Step 6: Extension Popups & Overflow Menu Extensions Panel
- What changed: wired `WebExtension.ActionDelegate` (`onBrowserAction`, `onPageAction`, `onTogglePopup`), `openExtensionPopup`, `closeExtensionPopup`, and `createExtensionPopupView` in `EngineAdapter.kt` and `GeckoEngineAdapter.kt` (with `EnginePageStateTest.kt` coverage); added a tappable Extensions strip with badge text in `OverflowMenuSheetContent` (`BrowserSheets.kt`) and an interactive `ModalBottomSheet` popup `GeckoView` host in `BrowserApp.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt, app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt, app/src/test/java/com/sekaiorbit/browser/engine/EnginePageStateTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer approved; CI skipped for intermediate step per owner workflow.
- Decisions made: none.
- Open problems / next step: proceed to Step 7 (Bookmark Folders & HTML Import/Export, Custom Search Engines, Per-Site Cookies Control, Tab Strip).


## 2026-12-26, Antigravity (subagents + Head Reviewer), ClintGecko Step 7: Tab Strip, Bookmark Folders + HTML Import/Export, Custom Search & Site Cookies
- What changed: added `BookmarkFolder`, `exportBookmarksHtml`, `importBookmarksHtml`, `CustomSearchEngine`, `showTabStrip`, and `SiteCookiePolicy` (`siteCookiePolicies`) in `BrowserStorage.kt` (with unit tests in `BrowserStorageTest.kt`); added `BrowserTabStrip`, folder chips + HTML import/export in `BookmarksSheetContent`, custom search engine manager in `SettingsSheet.kt`, and `Site Cookies` selector in `SiteInfoSheetContent`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/test/java/com/sekaiorbit/browser/data/BrowserStorageTest.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer verified after fixing duplicate `@OptIn`, `tab.state.title`, and `isSafeHttpUrl` on custom search templates; CI skipped for intermediate step per owner workflow.
- Decisions made: none.
- Open problems / next step: proceed to Step 8 (Long Screenshot, Web App Shortcuts, Encrypted Backups & Crash Report Screen).


## 2026-12-26, Antigravity (subagents + Head Reviewer), ClintGecko Step 8: Encrypted Backups, Add to Home Screen & Tab Crash Screen
- What changed: added AES-256-GCM + PBKDF2WithHmacSHA256 `BackupCrypto.kt` and password-encrypted export/restore in `BackupRepository.kt` (with unit tests in `BackupRepositoryTest.kt`) and `BackupRestoreScreen.kt`; added `"Add to Home"` pinned web shortcut (`ShortcutManager.requestPinShortcut` with `isSafeHttpUrl`) in `BrowserSheets.kt` and `BrowserApp.kt`; added `TabCrashedOverlay` (`Reload Tab` + `View Crash Logs`) in `BrowserApp.kt`.
- Files: app/src/main/java/com/sekaiorbit/browser/data/BackupCrypto.kt, app/src/main/java/com/sekaiorbit/browser/data/BackupRepository.kt, app/src/test/java/com/sekaiorbit/browser/data/BackupRepositoryTest.kt, app/src/main/java/com/sekaiorbit/browser/data/BrowserStorage.kt, app/src/main/java/com/sekaiorbit/browser/ui/BackupRestoreScreen.kt, app/src/main/java/com/sekaiorbit/browser/ui/SettingsSheet.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserSheets.kt, app/src/main/java/com/sekaiorbit/browser/ui/BrowserApp.kt, docs/WORK_LOG.md.
- Tested: Head Reviewer verified after removing duplicate password field in Auto backup section; triggering full GitHub Actions CI run on `main`.
- Decisions made: none.
- Open problems / next step: verify final CI build and test on phone.

## 2026-12-27, Antigravity, Clean Slate Archive & Milestone 0 Foundation (ClintGecko Clean-Room Replication)
- What changed: Archived entire previous `app/` and `docs/` snapshot into `archive/orbit-browser-v1/`. Replaced active `app/` with a clean-room foundation in fresh Kotlin/Compose code (`com.sekaiorbit.browser`, `play`/`full` flavors, `engine/` boundary for GeckoView), including `util/`, `ui/theme/` (50 accents × 2 modes × 5 `SurfaceIntensity`), `engine/` (`EngineAdapter`, `GeckoEngineAdapter`), `app/OrbitApplication`, `browser/MainActivity`, and `FoundationTest`.
- Files: `archive/orbit-browser-v1/**`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `CREDITS.md`, `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/sekaiorbit/browser/util/*`, `app/src/main/java/com/sekaiorbit/browser/ui/theme/*`, `app/src/main/java/com/sekaiorbit/browser/engine/*`, `app/src/main/java/com/sekaiorbit/browser/app/OrbitApplication.kt`, `app/src/main/java/com/sekaiorbit/browser/browser/MainActivity.kt`, `app/src/test/java/com/sekaiorbit/browser/FoundationTest.kt`, `docs/ARCHITECTURE.md`, `docs/WORK_LOG.md`
- Tested (how, result): Pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).

## 2026-12-27, Antigravity, Milestone 2 — Profiles, Multi-Tab Engine, Tab Groups, Tab Strip & Tab Menu
- What changed: Added `profiles/` (`BrowserProfile`, `WebProfiles`, `ActiveProfile`, `ProfileDatabase`), expanded `engine/` (`TabAudioState`, per-profile/incognito `contextId`, media mute/unmute, find-in-page, `clearData`), implemented `tabs/` (`BrowserTab`, `TabGroup`, `TabBarPlacement`, `InactiveTabsPolicy`, `TabDatabase`, `TabManager`, `TabSessionManager`, `TabThumbnailCache`, `OrbitTabStrip`, `TabMenuScreen`), wired multi-tab state into `browser/MainActivity.kt`, and added `TabManagerTest`.
- Files: `app/src/main/java/com/sekaiorbit/browser/profiles/*`, `app/src/main/java/com/sekaiorbit/browser/engine/*`, `app/src/main/java/com/sekaiorbit/browser/tabs/*`, `app/src/main/java/com/sekaiorbit/browser/browser/MainActivity.kt`, `app/src/test/java/com/sekaiorbit/browser/TabManagerTest.kt`, `docs/ARCHITECTURE.md`, `docs/WORK_LOG.md`
- Tested (how, result): Pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).

## 2026-12-27, Antigravity, Milestone 3 — Search Engines, Bookmarks, History, Home Page, Find Bar & Overflow Menu
- What changed: Added `BuiltInSearchEngine` and `CustomSearchEngine` (`SearchEngineStore`), `bookmarks/` (`Bookmark`, `BookmarkFolder`, `BookmarkDatabase`, `BookmarkManager`, `BookmarksImportExport`, `BookmarksScreen`), `history/` (`HistoryItem`, `HistoryManager`, `HistoryScreen`), `browser/home/` (`HomeTilesStore`, `OrbitHome`), `browser/find/FindBar`, `browser/menu/OverflowMenuSheet`, wired all overlays into `browser/MainActivity.kt`, and added `BookmarksHistoryTest`.
- Files: `app/src/main/java/com/sekaiorbit/browser/browser/BuiltInSearchEngine.kt`, `CustomSearchEngine.kt`, `home/*`, `find/*`, `menu/*`, `MainActivity.kt`, `app/src/main/java/com/sekaiorbit/browser/bookmarks/*`, `app/src/main/java/com/sekaiorbit/browser/history/*`, `app/src/test/java/com/sekaiorbit/browser/BookmarksHistoryTest.kt`, `docs/WORK_LOG.md`
- Tested (how, result): Pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).

## 2026-12-27, Antigravity, Milestone 4 — Multi-Segment Downloads, Web Grabber & Media Capture
- What changed: Added `downloads/` (`DownloadTask`, `DownloadStatus`, `OrbitDownloadManager` with 1–8 HTTP `Range` segments + single-stream resume + `MediaStore.Downloads` export + SQLite persistence, `DownloadsScreen`), `grabber/` (`GrabberRepository` BFS crawler + `GrabberScreen`), `mediacapture/` (`CapturedMediaItem`, `MediaCaptureScreen`), wired all three into `MainActivity`, and added `DownloadsAndGrabberTest`.
- Files: `app/src/main/java/com/sekaiorbit/browser/downloads/*`, `app/src/main/java/com/sekaiorbit/browser/grabber/*`, `app/src/main/java/com/sekaiorbit/browser/mediacapture/*`, `app/src/main/java/com/sekaiorbit/browser/browser/MainActivity.kt`, `app/src/test/java/com/sekaiorbit/browser/DownloadsAndGrabberTest.kt`, `docs/WORK_LOG.md`
- Tested (how, result): Pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).

## 2026-12-27, Antigravity, Milestones 5 & 6 — Website Blocker, Privacy/DoH/App Lock, Extensions, Encrypted Backup & Settings
- What changed: Fixed `URLEncoder` in `BuiltInSearchEngine`/`CustomSearchEngine` for JVM unit tests. Added `blocker/` (`WebsiteBlockerManager`, `WebsiteBlockerScreen`), `privacy/` (`PrivacyPrefs`, `PrivacyGuard` biometric lock), `extensions/` (`OrbitExtension`, `ExtensionsScreen` + `WebExtensionController` in `engine/`), `backup/` (`BackupCrypto`, `BackupRepository`, `BackupRestoreScreen`), `settings/` (`SettingsScreen`), `BlockerAndBackupTest`, and wired all overlays and App Lock into `MainActivity`.
- Files: `app/src/main/java/com/sekaiorbit/browser/blocker/*`, `privacy/*`, `extensions/*`, `backup/*`, `settings/*`, `engine/*`, `base/OrbitActivity.kt`, `ui/theme/OrbitComposeTheme.kt`, `browser/BuiltInSearchEngine.kt`, `browser/CustomSearchEngine.kt`, `browser/MainActivity.kt`, `app/src/test/java/com/sekaiorbit/browser/BlockerAndBackupTest.kt`, `docs/ARCHITECTURE.md`, `docs/WORK_LOG.md`
- Tested (how, result): Pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).

## 2026-12-27, Antigravity, ClintGecko Pixel-Accurate Home, Overflow Menu & Settings UI Parity
- What changed: Rewrote `OrbitHome.kt` (hero badge + radial glow, greeting, search pill with voice mic, 4 quick actions, `FAVORITES` card/grid, `RECENTLY VISITED` grouped card), `OverflowMenuSheet.kt` (top 5-icon nav pill, 2×4 rounded-square grid, pill chips, grouped action list with expandable Extensions, Settings/Customize footer), `SettingsScreen.kt` (Search settings pill, General/Protection/Downloads & data/Advanced/About grouped cards + dedicated sub-pages), and updated `MainActivity.kt` bottom toolbar (Search placeholder instead of `about:blank` + Media Capture icon).
- Files: `app/src/main/java/com/sekaiorbit/browser/browser/home/OrbitHome.kt`, `app/src/main/java/com/sekaiorbit/browser/browser/menu/OverflowMenuSheet.kt`, `app/src/main/java/com/sekaiorbit/browser/settings/SettingsScreen.kt`, `app/src/main/java/com/sekaiorbit/browser/browser/MainActivity.kt`, `docs/WORK_LOG.md`
- Tested (how, result): Pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).

## 2026-12-27, Antigravity, Milestone 7 — Built-in WebExtension, Ad/Tracker Request Blocking, Live Media Capture, Search Overlay, Context Menu & Profiles UI
- What changed: Added `assets/orbit-ext/` (`manifest.json`, `background.js` with `webRequest.onBeforeRequest` blocking + native port messaging, `content.js` with passive media scanning + contextmenu hit testing), wired `GeckoEngineAdapter` to `WebsiteBlockerManager` and live `capturedMedia` / `contextHit` flows, added `SearchOverlay.kt` (live DuckDuckGo autocomplete + bookmarks + history), `ContextMenuSheet.kt`, `ProfilesScreen.kt`, and `ShortcutManager.requestPinShortcut` in `MainActivity.kt`.
- Files: `app/src/main/assets/orbit-ext/*`, `engine/EngineAdapter.kt`, `engine/GeckoEngineAdapter.kt`, `blocker/WebsiteBlockerManager.kt`, `browser/SearchOverlay.kt`, `browser/sheets/ContextMenuSheet.kt`, `profiles/ProfilesScreen.kt`, `browser/MainActivity.kt`, `docs/WORK_LOG.md`
- Tested (how, result): `node --check` on JS assets + pending GitHub Actions CI run.

## 2026-12-27, Antigravity, Milestones 8 & 9 — Crash Handler, Parental Controls, App Icons, Custom Theme Store, FaviconCache, Site Info, Setup Wizard & Media Service
- What changed: Added `crash/CrashHandler.kt`, `parental/ParentalControls.kt`, `appicon/AppIconOption.kt` (9 launcher aliases in `AndroidManifest.xml`), `customtheme/CustomThemeStore.kt`, `setup/SetupScreen.kt`, `media/MediaPlaybackService.kt`, `browser/siteinfo/SiteInfoSheet.kt`, `ui/FaviconCache.kt`, wired favicons into `OrbitHome.kt`, wired SiteInfo & SetupScreen into `MainActivity.kt`, wired Accessibility/Data Saver/Performance/Parental/Debug/AppIcon sub-pages into `SettingsScreen.kt`, and added `ParentalAndCrashTest`.
- Files: `app/src/main/java/com/sekaiorbit/browser/crash/*`, `parental/*`, `appicon/*`, `customtheme/*`, `setup/*`, `media/*`, `browser/siteinfo/*`, `ui/FaviconCache.kt`, `AndroidManifest.xml`, `app/OrbitApplication.kt`, `browser/home/OrbitHome.kt`, `browser/MainActivity.kt`, `settings/SettingsScreen.kt`, `app/src/test/java/com/sekaiorbit/browser/ParentalAndCrashTest.kt`, `docs/WORK_LOG.md`
- Tested (how, result): Pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).

## 2026-12-27, Antigravity, ClintGecko 1-to-1 Settings Panes (Browser, Look & Feel, Privacy & Security) & Gap Report
- What changed: Created `SettingsComponents.kt`, `BrowserSettingsScreen.kt` (Search, Homepage, Tabs, Web content, Tools, Content Blocker, Incognito, Advanced), `LookAndFeelScreen.kt` (Language, Appearance, Dark Reader HEX Copy Card, Address bar, Tabs, Menu, Full screen, Navigation), `PrivacySettingsScreen.kt` (Tracking protection, Security & DNS, App security, Clear on exit), and wired all three into `SettingsScreen.kt` and `MainActivity.kt`.
- Files: `app/src/main/java/com/sekaiorbit/browser/settings/SettingsComponents.kt`, `BrowserSettingsScreen.kt`, `LookAndFeelScreen.kt`, `PrivacySettingsScreen.kt`, `SettingsScreen.kt`, `browser/MainActivity.kt`, `docs/WORK_LOG.md`
- Tested (how, result): Pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).

## 2026-12-27, Antigravity, Complete ClintGecko Parity — Remaining Settings Panes & 6 Packages
- What changed: Added `RemainingSettingsPanes.kt` (`SiteSettingsPane`, `AccessibilityPane`, `DownloadSettingsPane`, `DataSaverPane`, `HomepageSettingsPane`), `CustomThemeEditorScreen.kt` (`colorpicker-compose`), `ParentalGateDialog.kt`, `ReaderModeScreen.kt`, `CookiesControlSheet.kt`, `customtab/CustomTabActivity.kt`, `lucky/LuckySearch.kt`, `shortcuts/ShortcutsManager.kt`, `translation/TranslationManager.kt`, flavor-split `update/UpdateChecker.kt`, and `widget/OrbitWidgets.kt` + `orbit_search_widget_info.xml`. Wired all into `SettingsScreen.kt`, `AndroidManifest.xml`, and `MainActivity.kt`.
- Files: `app/src/main/java/com/sekaiorbit/browser/settings/RemainingSettingsPanes.kt`, `SettingsScreen.kt`, `customtheme/CustomThemeEditorScreen.kt`, `parental/ParentalGateDialog.kt`, `browser/reader/ReaderModeScreen.kt`, `browser/cookiescontrol/CookiesControlSheet.kt`, `customtab/CustomTabActivity.kt`, `lucky/LuckySearch.kt`, `shortcuts/ShortcutsManager.kt`, `translation/TranslationManager.kt`, `app/src/play/.../update/UpdateChecker.kt`, `app/src/full/.../update/UpdateChecker.kt`, `widget/OrbitWidgets.kt`, `res/xml/orbit_search_widget_info.xml`, `AndroidManifest.xml`, `browser/MainActivity.kt`, `docs/ARCHITECTURE.md`, `docs/WORK_LOG.md`
- Tested (how, result): Pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).

## 2026-12-27, Antigravity, Complete ClintGecko 100% Deep Parity Pass
- What changed: Added `BlockerCategory` (Ads & Trackers, Malware, Adult, Gambling, Social) to `WebsiteBlockerManager` & `WebsiteBlockerScreen`, `OrbitVideoPlayerActivity` (Media3 ExoPlayer with speed + Fit/Zoom/Stretch), `WebAppActivity` (frameless shortcuts), `DownloadsWidgetReceiver` + `orbit_downloads_widget_info.xml`, DOM `extractReader` in `orbit-ext/content.js` & `background.js` & `GeckoEngineAdapter`, live Settings Search filtering in `SettingsScreen`, and wired `addressBarAtTop`, `showHomeBtn`, `homeBtnRight`, `ReaderModeScreen`, `CookiesControlSheet`, and `TranslationManager` in `MainActivity.kt`.
- Files: `app/src/main/java/com/sekaiorbit/browser/blocker/*`, `media/OrbitVideoPlayerActivity.kt`, `mediacapture/MediaCaptureScreen.kt`, `browser/WebAppActivity.kt`, `browser/MainActivity.kt`, `browser/menu/OverflowMenuSheet.kt`, `engine/*`, `settings/SettingsScreen.kt`, `widget/OrbitWidgets.kt`, `res/xml/orbit_downloads_widget_info.xml`, `AndroidManifest.xml`, `assets/orbit-ext/*`, `docs/WORK_LOG.md`
- Tested (how, result): `node --check` on JS assets + pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).

## 2026-12-28, OpenCode, M1 rotation restoration fix
- What changed: `TabSessionManager.restoreSession()` restores tabs with a `pendingUrl`, but only `onSelectTab` consumed it, so the active tab came back on the home screen after rotation. Added `TabRestoreHelper` to resolve and consume a pending URL once, and called `resumePendingUrl(...)` in `MainActivity.onCreate()` (after session restore / incoming intent) and from `onSelectTab`. Added `TabRestoreHelperTest`.
- Files: `app/src/main/java/com/sekaiorbit/browser/tabs/TabRestoreHelper.kt`, `app/src/main/java/com/sekaiorbit/browser/browser/MainActivity.kt`, `app/src/test/java/com/sekaiorbit/browser/TabRestoreHelperTest.kt`, `docs/WORK_LOG.md`
- Tested (how, result): Unit tests added for pending-URL consumption and blank URL handling. Local JDK/Gradle/Android SDK are not installed in this environment, so `gradle testPlayDebugUnitTest testFullDebugUnitTest` must run in GitHub Actions CI.
- Decisions made: none.
- Open problems / next step: Owner checks on a phone: load a test page, rotate the device, confirm the same page and tab count return; verify back, forward, reload and the loading bar. Then proceed to M2 pipeline verification.

## 2026-12-30, Antigravity, M3 PermissionDelegate, PromptDelegate, and file picker
- What changed: Added `EnginePromptRequest`, `AndroidPermissionRequest`, and `FilePickerRequest` to `EngineAdapter`; wired `GeckoSession.PermissionDelegate` (`onAndroidPermissionsRequest`, `onContentPermissionRequest`, `onMediaPermissionRequest`) and `GeckoSession.PromptDelegate` (`onAlertPrompt`, `onButtonPrompt`, `onTextPrompt`, `onFilePrompt`) in `GeckoEngineAdapter`; wired `RequestMultiplePermissions`, `OpenDocument`/`OpenMultipleDocuments`, and Material 3 prompt dialogs in `MainActivity`.
- Files: `app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt`, `app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt`, `app/src/main/java/com/sekaiorbit/browser/browser/MainActivity.kt`, `app/src/test/java/com/sekaiorbit/browser/TabRestoreHelperTest.kt`, `app/src/test/java/com/sekaiorbit/browser/TabManagerTest.kt`, `app/src/test/java/com/sekaiorbit/browser/EngineContractsTest.kt`, `docs/WORK_LOG.md`
- Tested (how, result): Added `EngineContractsTest`; pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).
- Decisions made: none.
- Open problems / next step: Verify camera/mic/location, JS alert/confirm/prompt, and `<input type="file">` on a phone; proceed to M4 web downloads.

## 2026-12-30, Antigravity, M4 Web downloads, corruption/race fixes, notifications & FileProvider
- What changed: Added `EngineDownloadRequest`, `downloadRequest`, and `dismissDownloadRequest()` to `EngineAdapter`; wired `ContentDelegate.onExternalResponse` in `GeckoEngineAdapter` (sanitized URLs, header filename guessing, response body closing); hardened `OrbitDownloadManager` (`getInstance` singleton, `ConcurrentHashMap`, HTTP status + `206` validation with single-stream fallback, `ensureActive()` cancellation guard, start/complete/fail notifications); added `FileProvider` (`file_paths.xml`, `AndroidManifest.xml`) and safe file opening in `DownloadsScreen`; wired download confirmation dialog in `MainActivity`.
- Files: `app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt`, `app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt`, `app/src/main/java/com/sekaiorbit/browser/downloads/OrbitDownloadManager.kt`, `app/src/main/java/com/sekaiorbit/browser/downloads/DownloadsScreen.kt`, `app/src/main/java/com/sekaiorbit/browser/browser/MainActivity.kt`, `app/src/main/res/xml/file_paths.xml`, `app/src/main/AndroidManifest.xml`, `app/src/test/java/com/sekaiorbit/browser/TabRestoreHelperTest.kt`, `app/src/test/java/com/sekaiorbit/browser/TabManagerTest.kt`, `app/src/test/java/com/sekaiorbit/browser/DownloadsAndGrabberTest.kt`, `docs/WORK_LOG.md`
- Tested (how, result): Updated `DownloadsAndGrabberTest`; pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).
- Decisions made: none.
- Open problems / next step: Verify web download prompt, notification, and file opening on a phone; proceed to Settings & Privacy wiring.

## 2026-12-30, Antigravity, Wire HTTPS-Only, ETP, GPC, JS, Clear-on-Exit, and Custom Theme
- What changed: Wired `https_only` (`GeckoRuntimeSettings.HTTPS_ONLY`), `etp_level` (`ContentBlocking.EtpLevel`), `fingerprintingProtection` (`ContentBlocking.AntiTracking`), `javascript_enabled`, and `setGlobalPrivacyControl` / `setGlobalPrivacyControlEnabled` in `GeckoEngineAdapter.applyPrivacyConfig`; added `clearDataByFlags` and `clear_on_exit` handling in `MainActivity.onDestroy`; wired `CustomThemeStore` palette overrides into `OrbitComposeTheme`.
- Files: `app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt`, `app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt`, `app/src/main/java/com/sekaiorbit/browser/ui/theme/OrbitComposeTheme.kt`, `app/src/main/java/com/sekaiorbit/browser/browser/MainActivity.kt`, `docs/WORK_LOG.md`
- Tested (how, result): Pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).
- Decisions made: none.
- Open problems / next step: Verify HTTPS-Only, ETP, JS toggle, Clear-on-Exit, and Custom Theme on a phone; proceed to M6 add-on prompt & AMO check.

## 2026-12-30, Antigravity, M6 WebExtension install permission prompt & AMO host restriction
- What changed: Added `UrlSafety.isMozillaAddonUrl` (restricting add-on installs to HTTPS `addons.mozilla.org`); added `EngineExtensionInstallPrompt` and `WebExtensionController.PromptDelegate.onInstallPromptRequest` in `GeckoEngineAdapter`; wired `.xpi` responses in `onExternalResponse` and rendered the extension permission + incognito-allowance dialog in `MainActivity`.
- Files: `app/src/main/java/com/sekaiorbit/browser/util/UrlSafety.kt`, `app/src/test/java/com/sekaiorbit/browser/UrlSafetyTest.kt`, `app/src/main/java/com/sekaiorbit/browser/engine/EngineAdapter.kt`, `app/src/main/java/com/sekaiorbit/browser/engine/GeckoEngineAdapter.kt`, `app/src/main/java/com/sekaiorbit/browser/browser/MainActivity.kt`, `docs/WORK_LOG.md`
- Tested (how, result): Added `UrlSafetyTest.onlyHttpsMozillaAddonsUrlsAreAllowedForAddons`; pending GitHub Actions CI run (`testPlayDebugUnitTest`, `testFullDebugUnitTest`, `assemblePlayRelease`, `assembleFullRelease`).
- Decisions made: none.
- Open problems / next step: Verify uBlock Origin install prompt on a phone; fix M2 `geckoview-update.yml` workflow.

## 2026-12-30, Antigravity, M2 Fix GeckoView update workflow version parser and beta PR target
- What changed: Fixed `geckoview-update.yml` version extraction so it only matches `geckoview = "..."` in `gradle/libs.versions.toml` (preventing multi-line `$GITHUB_OUTPUT` failure), removed `git push -f`, and targeted `beta` as the PR base branch (creating `beta` if absent).
- Files: `.github/workflows/geckoview-update.yml`, `docs/WORK_LOG.md`
- Tested (how, result): Verified `grep -E '^geckoview = "' gradle/libs.versions.toml` matches a single line; pending GitHub Actions run.
- Decisions made: none.
- Open problems / next step: Push `main` to GitHub and verify the Android CI workflow builds and signs both `play` and `full` release APKs.
