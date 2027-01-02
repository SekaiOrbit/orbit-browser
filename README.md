# Orbit Browser

Orbit Browser is a customizable, privacy-focused Android browser powered by **Mozilla GeckoView** (`com.sekaiorbit.browser`), built with Kotlin and Jetpack Compose (Material 3).

It is a fork of [ClintGecko](https://github.com/jhaiian/ClintGecko) and is licensed under the **GNU General Public License v3.0 (GPL-3.0)**.

## Features
- **Mozilla GeckoView Engine:** Modern Firefox rendering engine with Enhanced Tracking Protection, HTTPS-Only mode, DNS-over-HTTPS, and per-tab/per-profile isolation.
- **Firefox Add-ons:** Install and manage `.xpi` extensions from Mozilla Add-ons (`addons.mozilla.org`), including extension popups and auto-updates.
- **Advanced Download Manager (ADM):** Multi-segment HTTP downloads, pause/resume, speed limits, torrent/magnet support, and background notifications.
- **Media Capture & Grabber:** Detect playable streams on pages, scan pages for media/documents/archives, and play videos in the built-in player.
- **Content & Website Blocker:** Native C++ domain blocker with category lists and custom rules.
- **Customization & Privacy:** 500+ theme combinations, custom color themes, multi-profile support, incognito tabs, biometric app lock, parental controls, and encrypted backups (`.orbitbackup`).

## Build & Tech Details
- **Package ID:** `com.sekaiorbit.browser`
- **Minimum SDK:** Android 10 (API `29`)
- **Target / Compile SDK:** API `37`
- **ABI:** `arm64-v8a` (configured in CI)
- **CI Builds:** Signed `arm64-v8a` release APKs are built via GitHub Actions (`.github/workflows/buildarm64.yml`).

See [APP_INFO.md](APP_INFO.md) for full build and signing configuration details, and [LICENSE](LICENSE) for license terms.
