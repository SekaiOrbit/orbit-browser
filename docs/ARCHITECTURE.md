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
Version 0.1 core (M0–M5) implemented on `main`:
- `branding/AppBranding.kt`: app name and package ID.
- `engine/EngineAdapter.kt`, `engine/GeckoEngineAdapter.kt`: GeckoView wrapper (`GeckoRuntime`, multi-tab `GeckoSession`s, navigation, permissions, prompts, downloads, context menu, privacy settings, engine version).
- `security/UrlInputResolver.kt`, `security/ExternalLinkValidator.kt`: URL/search resolution and untrusted external link validation.
- `data/DownloadRepository.kt`, `data/BrowserStorage.kt`: `DownloadManager` downloads and persistent bookmarks, history, and privacy settings.
- `ui/theme/Theme.kt`, `ui/BrowserApp.kt`, `ui/HomePage.kt`, `ui/BrowserSheets.kt`, `ui/SettingsSheet.kt`, `MainActivity.kt`: Material You UI with native Home/New Tab page, wide pill address bar with Home button and omnibar suggestions, 2-column grid tab switcher with Undo, tiered bottom-sheet overflow menu, full-screen Settings Hub + sub-pages, prompt/permission dialogs, downloads, bookmarks, history, and About/Credits.
