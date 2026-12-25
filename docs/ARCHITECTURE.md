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
M0 scaffolded: Gradle project (`app` module) with `play` and `full` flavors, `branding/AppBranding.kt`, `engine/EngineAdapter.kt`, `engine/GeckoEngineAdapter.kt` (GeckoView wired to `MainActivity` and Compose `BrowserApp`), `EngineBoundaryTest`, and GitHub Actions CI.
