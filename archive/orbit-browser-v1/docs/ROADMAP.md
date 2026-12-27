# Roadmap

Rule: finish and phone-test each milestone before starting the next. The owner checks each "done means" on a real phone and sends a screenshot.

| # | Milestone | Done means |
|---|---|---|
| M0 | Foundation: repos, license files, AGENTS.md, protected `main`, signing key, empty app | The automatic build produces a signed APK that installs and opens a blank screen |
| M1 | Browsing core, in three sub-steps: 1a a page loads (scroll, zoom, video); 1b address bar, search, back, forward, reload, loading bar; 1c tabs (new, close, switch, count) | Each sub-step works on the test pages; tabs survive rotation |
| M2 | Update pipeline: check Mozilla, pull request into `beta`, tests and app check, automatic beta release, manual promotion to stable | A real engine update goes through every step |
| M3 | Permissions and safe links: camera, mic, location prompts, alerts, file picker, links from other apps, dangerous schemes blocked | All test pages behave; bad link types are blocked |
| M4 | Downloads: start, notification, finish, open | A file downloads and appears |
| M5 | Menus and storage: main menu, long-press menu, settings, history, bookmarks | Restart keeps data |
| M6 | Add-ons: install from Mozilla's store with a permission prompt | uBlock Origin installs and works |

Version 0.1 is M0 to M5. After M6 the owner decides the feature list.

## Fixed test pages (use the same ones every time)
A news site, a video site, a login page, a heavy web app, and a file download link.
