# Security

## Reporting a problem
Use GitHub's private vulnerability reporting for this repository (Security tab, "Report a vulnerability"). Please do not post security problems in public issues. Contact details to be added before the first public release.

## Baseline for users
- HTTPS-only mode and tracker blocking on by default.
- No analytics or telemetry.
- Minimal Android permissions. No "see all installed apps" permission in the Play build.
- Links from other apps are untrusted. Dangerous schemes (`javascript:`, `file:`, `intent:`) are blocked when they come from outside.
- Add-ons: signed add-ons from Mozilla's store by default. Unsigned add-ons only in an obvious developer mode with a warning.
- Passwords use Android's autofill and credential system. No custom password vault.
- Downloaded files are never opened automatically.
- The About screen shows the engine version.

## Releases
- Mozilla security releases get a fast track: owner tests the beta the same day, stable within 24 to 48 hours.
- Each release publishes a checksum and the signing certificate fingerprint.

## Owner and pipeline protection
- Two-step login (authenticator app) on GitHub, email and any Google account.
- Signing key: created once, never in the repository, encrypted backups in two places.
- `main` protected: build must pass, no force-push.
- Workflows get read-only access by default. External actions are pinned to exact versions.
- Only Mozilla engine updates are auto-merged, and only into `beta`. Other dependency updates wait about a week and need approval.
- AI tools never get access to secrets or direct push access to `main`.
