# Architecture

Status: PLANNED. No code exists yet. Update this file in the same change as any structural change.

## Layers
```
UI (Jetpack Compose, Material 3 Expressive)
  -> ViewModels (state and logic, no Android UI classes)
    -> EngineAdapter (our own interface)
      -> engine/ package (the only code that touches GeckoView)
        -> Mozilla GeckoView (Maven dependency)
    -> data/ (history, bookmarks, settings storage)
    -> security/ (link checks, scheme blocking, permission rules)
```

## Planned package layout (single Gradle module `app` to start)
- `ui/` screens and Compose components (browser, tab switcher, menus, settings)
- `engine/` GeckoView wrapper: sessions (one per tab), runtime, delegates for navigation, permissions, prompts, downloads
- `data/` storage
- `security/` untrusted input handling
- `branding/` app name, logo, colors in one place, so a rename is easy

## Rules that shape the structure
- Only `engine/` may import `org.mozilla.geckoview.*`.
- No Mozilla Android Components.
- Build flavors: `play` and `full`. Flavor-specific code lives in `src/play` and `src/full`.
- Versions live in `gradle/libs.versions.toml`. The GeckoView version is separate from UI library versions.

## Build and release flow
- `main`: stable. Protected. Owner merges by hand.
- `beta`: target of automatic engine-update pull requests. Beta builds are released from here.
- CI: build, unit tests, app check (launch and load a page). Details are finished in M2.

## Current state
ClintGecko-parity feature set (M0–M6 + ADM + Media Capture + Web Grabber + 500-combo Themes) implemented on `main`:
- `branding/AppBranding.kt`: app name and package ID.
- `engine/EngineAdapter.kt`, `engine/GeckoEngineAdapter.kt`: GeckoView wrapper (`GeckoRuntime`, multi-tab `GeckoSession`s, navigation, permissions, prompts, downloads, context menu, DoH/GPC/ETP privacy policy, extension options/auto-update, media capture stream detection, background `MediaSession`, engine version).
- `security/UrlInputResolver.kt`, `security/ExternalLinkValidator.kt`, `security/DomainBlocker.kt`: URL/search resolution, untrusted external link validation, and domain blocking.
- `data/AdmDownloadManager.kt`, `data/DownloadRepository.kt`, `data/WebGrabberRepository.kt`, `data/BrowserStorage.kt`, `data/WebsiteBlockerRepository.kt`, `data/BackupRepository.kt`, `data/FaviconCache.kt`, `data/OrbitLogger.kt`: multi-part ADM downloads, system downloads, depth 1–3 Web Grabber crawler, persistent bookmarks/history/settings, backups, favicons, and live logcat/app diagnostics.
- `ui/theme/Theme.kt`, `ui/BrowserApp.kt`, `ui/HomePage.kt`, `ui/TabsScreen.kt`, `ui/BrowserSheets.kt`, `ui/SettingsSheet.kt`, `ui/AdmScreen.kt`, `ui/MediaCaptureScreen.kt`, `ui/GrabberScreen.kt`, `ui/ExtensionsScreen.kt`, `ui/LogsScreen.kt`, `MainActivity.kt`: Material You UI with 500 theme combinations + custom palette builder + 9 launcher icon aliases, Biometric App Lock, ADM, Media Capture, Web Grabber, Extensions + Options/Auto-update, and Live Logs.
- `archive/brave-adblock/`: archived Brave `adblock-rust` bridge and UI (separated from active build).
