# Decisions

Status: LOCKED = decided by the owner. OPEN = still to decide. VERIFY = decided, but a fact behind it still needs checking.

## Locked
| # | Decision | Reason |
|---|---|---|
| D1 | Engine is Mozilla GeckoView, raw (no Mozilla Android Components) | Fewer files depend on engine changes, which makes automatic engine updates safer. Mozilla's components are built mainly for Firefox itself. |
| D2 | Chromium is not used | Building it needs far more disk and time than free GitHub runners offer, and monthly patch maintenance is not realistic for this project. |
| D3 | Android only (this repo). Desktop and iOS are out of scope | GeckoView exists only on Android. Other platforms would need different engines. |
| D4 | Built from scratch, not forked from another browser | Cleanest license position and full control. Other browsers are references for ideas only. |
| D5 | UI: Kotlin, Jetpack Compose, Material 3 Expressive | Current Android standard. Material 3 1.5.0 is stable on Android; pin versions because some Expressive APIs are still experimental. |
| D6 | Minimum Android 10 (API 29) | GeckoView supports Android 8+, but older versions would need a second download path and more testing, and get no OS security patches. Revisit later if users ask. |
| D7 | Package ID `com.sekaiorbit.browser` | Chosen by the owner. On Google Play the ID cannot be changed after first upload. |
| D8 | Name: Orbit Browser (working title) | See O1. |
| D9 | Everything free. The only possible exception is the one-time Google Play fee, decided later | Owner's budget rule. |
| D10 | Updates: automation checks Mozilla for new versions, opens a pull request into the `beta` branch, runs tests and an app check, merges only if clean, releases a beta. The owner tests, merges `beta` into `main`, and the stable release is built from `main` | Beta first, human approval before stable. |
| D11 | Security fast-track for Mozilla security releases (stable within 24 to 48 hours) | The app ships its own engine copy, so users are only as safe as the latest release. |
| D12 | Security baseline for users and owner accounts (see SECURITY.md) | Owner requirement. |
| D13 | Proxy and VPN: a manual proxy screen plus a provider list with one-tap install of the provider's own extension. Each provider must be tested first | No free VPN servers exist, so users bring their own account. |
| D14 | Extensions: Firefox add-ons from Mozilla's store. Chrome extension coverage is limited and accepted | GeckoView runs Firefox add-ons only. |
| D15 | Code license direction: personal license, public repo, credits kept, anyone may modify for personal use only, no selling, no distribution. Name and logo reserved | Owner's choice. This is "source-available", not open source. |
| D16 | No outside contributions for now, only credits. Contributor terms are added before any outside code is accepted | Keeps licensing simple at the start. |
| D17 | Monetization: sell only extras (themes, icons). No features behind a paywall. Paid items are separate files in a separate assets repository | Owner's choice. |
| D18 | Design for Google Play from the start (play and full flavors), publish later | Owner's choice. |
| D19 | AI working rules: all agents read the docs first and log their work | See AGENTS.md. |
| D20 | Milestones are M0 to M6 (see ROADMAP.md) | Owner approved, with first page, navigation and tabs combined. |
| D21 | Work directly on `main` for now (no other branches). Branch/PR rules apply only to the M2 auto-update engine pipeline when set up | Owner's workflow preference for fast iteration until M2. |

## Open
| # | Item | Notes |
|---|---|---|
| O1 | Name conflict risk for "Orbit Browser" | Several Android browsers already use "Orbit". See below. A rename is cheap now and expensive later. |
| O2 | Exact license text | Review source-available templates (for example PolyForm Noncommercial and PolyForm Strict). Neither matches exactly. Get the final text checked. Also needs end-user terms for the built app, so people can use the app freely even at work. |
| O3 | Contributor agreement (CLA) | Needed before accepting any outside code. |
| O4 | How the update check works: Dependabot (does it read Mozilla's version strings?) or a small scheduled script | Decide in M2 by testing. |
| O5 | Does Dependabot's security-alert behavior work with a custom target branch | Check at setup. |
| O6 | Can a free GitHub runner run an Android emulator for the automatic app check | Check at setup. |
| O7 | Google Play: yes or no, and when | Costs a one-time fee and needs 12 testers for 14 days for new personal accounts, per Google's current rules at time of writing. Re-check before applying. |
| O8 | Features after version 0.1 (VPN list, reader mode, dark mode, themes, open-in-app fix) | Decided later, after M6. |

## O1 detail: existing apps called Orbit (found 2026-12-25)
- Android app "Orbit Browser" by Kodakala Nagachandu (about 2.2K installs, released Jan 2026).
- Android app "Orbit Web Browser" (package `com.orbitweb.browser`, WebView-based, with built-in VPN and ad blocking).
- Android app "Orbit Browser: Fast & Private" (package `com.smartbrowse.browser`).
- iOS apps "Orbit Web Browser" and "Slayken Orbit".
A reserved-name policy will be weak if the name is crowded. Keep all branding in one place so a rename is a small change.
