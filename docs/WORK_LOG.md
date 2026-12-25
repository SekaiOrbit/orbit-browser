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
- Tested: pending GitHub Actions CI run (`gradle testPlayDebugUnitTest testFullDebugUnitTest assemblePlayDebug assembleFullDebug`).
- Decisions made: none.
- Open problems / next step: verify CI passes, install the debug APK on a phone to confirm a blank screen opens, then start M1a (load a test page).
