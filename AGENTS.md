# AGENTS.md: read this first

You are working on Orbit Browser, an Android-only browser. The owner is not a developer and builds with AI help. Everything must work on a real phone, step by step.

## Read order (every session)
1. This file
2. `docs/DECISIONS.md` (what is decided and why)
3. `docs/ARCHITECTURE.md` (how the project is built right now)
4. `docs/ROADMAP.md` (current milestone and its "done means")
5. The last 5 entries of `docs/WORK_LOG.md`

## Fixed decisions (do not change without the owner's explicit approval)
- Engine: Mozilla **GeckoView only**, as a Maven dependency. **Do not add Mozilla Android Components** (`mozilla.components.*`).
- Only files inside the `engine/` package may import `org.mozilla.geckoview.*`. Everything else talks to the engine through our own `EngineAdapter` interface.
- Language and UI: Kotlin, Jetpack Compose, Material 3 (Expressive). Pin UI library versions separately from the engine version.
- `minSdk` 29 (Android 10). Do not add code for older Android versions.
- Package ID: `com.sekaiorbit.browser`. Android only. No multiplatform code.
- Two build flavors from day one: `play` and `full`. The `play` flavor has no self-updater, no YouTube-specific hooks, and no restricted permissions (`QUERY_ALL_PACKAGES`, `REQUEST_INSTALL_PACKAGES`).
- No analytics, no telemetry, no tracking SDKs.
- Free tools only. Nothing that costs money.

## Licensing rules
- Every new dependency: state its license in the pull request and add it to `CREDITS.md`. **No GPL or AGPL dependencies.** If unsure, stop and ask.
- Never copy code from other browsers (Firefox, Nira, ClintGecko, Petal, Brave, etc.), and never paste their code into prompts. Study behavior, write fresh code.
- The owner's paid assets (themes, icons) live in a separate assets repository. Never put paid assets in this repository.

## Git and release rules
- For now, all our own changes go directly on the `main` branch (no extra branches).
- Branch/PR rules (`beta` branch as auto-merge target for engine update pull requests) will apply only when the M2 auto-update engine pipeline is set up, and only for that pipeline unless the owner says otherwise.
- Security releases from Mozilla: the owner tests the beta the same day and merges to `main` within 24 to 48 hours.
- Small commits. Every commit must build.
- Never put keys, tokens or passwords in the repository. Never read or print secrets. Do not change workflow permissions or branch protection without approval.

## Working rules
- One small task per request. Say which files you will change before changing them.
- Every feature comes with at least a basic test, plus a one-line "done means" the owner can check on a phone.
- Treat links and intents from other apps as untrusted. Block `javascript:`, `file:` and `intent:` schemes coming from outside.
- Add-ons: only signed add-ons from Mozilla's store by default.
- Do not invent facts about Android, GeckoView or Mozilla APIs. If you are not sure, say so and point to the official documentation.

## Definition of done
1. It builds and the tests pass.
2. The owner can check it on a phone (describe how).
3. `docs/ARCHITECTURE.md` is updated if structure changed.
4. `docs/DECISIONS.md` is updated if a decision was made.
5. A new entry is added to `docs/WORK_LOG.md`.
