# Changelog

All notable changes to Xiaomi Companion are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions use
[Semantic Versioning](https://semver.org/). Release process and naming:
[docs/RELEASING.md](docs/RELEASING.md).

## [Unreleased]

### Added

- Device profiles for many more models (REDMI Buds 3/3 Lite/4/4 Lite/4 Pro/
  5 Pro Gaming/6 Pro/8, Xiaomi Buds 3–6 lines, OpenWear Stereo, POCO Buds/Pods),
  based on Gadgetbridge's hardware-tested lists, Komimi/redmi-buds-linux
  protocol notes, PairFree's app research, and official Xiaomi specs/FAQs.
- Find-my-earbuds ringing (config 0x09), low-latency/game-mode toggle (0x2F),
  long-press noise-cycle editor (0x0A), custom 10-band EQ read/write/reset
  (0x37), serial number (0x27) and in-case/worn status (0x0C, also via
  NOTIFY_CONFIG) in device information.
- Gesture actions "Game mode" and "Take photo" (record audio on long press).

### Changed

- Home-screen widget is now size-aware: the existing 4x2 layout plus new
  2x2 (square: header, centered earbuds icon, bottom mode buttons) and
  2x1 (wide/short: status row with a connection-status dot — green
  connected, amber connecting, grey disconnected — and icon-only mode
  buttons) layouts, selected by widget size and re-rendered on resize.
  Minimum resize is now 150x80dp; supported cell sizes include 2x1 and 2x2.
- Replaced the widget's earbud illustration (floating grey buds over a
  case) with a clean minimal charging-case icon (stems peeking over the
  lid seam, LED dot), matching the launcher icon.

### Fixed

- REDMI Buds 4 Active / 6 Active / 8 Active (and other no-ANC models) are
  now marked `anc = false` per Xiaomi's official FAQs — the app hides the
  noise-control selector instead of sending modes the hardware ignores.
  This corrects the v1.1.2 Buds 4 Active change.
- EQ preset lists are per-model now (Buds 8 family uses 21 for Balanced;
  most others use 0; 6 Lite/6 Play have their verified subsets).
- Connection tries the official app's full UUID probe list (FD2D, standard
  SPP, XiaoAI) before the legacy RFCOMM channel fallback.

## [1.1.3] - 2026-12-30

Tidy-up release (no new earbud features). Historical note: v1.1.0–v1.1.2
shipped mismatched internal versions (`1.0.0`/`1.0.1`); from this release
the tag, `versionName` and derived `versionCode` always agree.

### Changed (breaking)

- Application ID / Kotlin package renamed from `com.redmi.buds.widget` to
  `io.github.vincesuck.xiaomicompanion`. This is a new Android app identity:
  uninstall the old build before installing v1.1.3; widget placements and
  per-widget device selections must be set up again.
- Gradle project renamed `RedmiBudsWidget` → `xiaomi-companion`; theme and
  preference file names aligned with the product name.

### Added

- `docs/RELEASING.md` — canonical version/naming/release scheme.
- Release workflow now fails if the git tag does not match `appVersionName`
  or if `docs/releases/<tag>.md` is missing; release titles/assets are
  canonical (`vX.Y.Z`, `xiaomi-companion.apk` + SHA-256).
- GitHub PR template, bug/device-compatibility issue templates, Dependabot.
- Extracted `docs/BUILDING.md` and `docs/PROTOCOL.md` from the README;
  archived the outdated feasibility report to `docs/history/`.

### Fixed

- `.gitignore` now covers built APKs/AABs/checksums and `dist/` (stray
  release artifacts were sitting untracked at the repository root).
- Lint cleanups: removed unused `earbud_illustration` drawable, dropped the
  redundant `mipmap-anydpi-v26` qualifier and legacy launcher bitmaps
  (minSdk 26 always uses the adaptive icon), API-level guards in the
  connection service. Remaining lint warnings: outdated AndroidX
  dependencies (deferred) and a false-positive `UselessLeaf` on the widget
  spacer, which carries `layout_weight` and must stay.

## [1.1.2] - 2026-12-30

### Fixed

- Redmi Buds 4 Active: noise-control modes (ANC / Transparency / Off) now
  work correctly — the device profile now explicitly enables `anc` and
  `transparency` instead of relying on defaults.

### Release engineering

- Shipped manually; internal `versionName` was `1.0.1` (`versionCode 10001`)
  despite the `v1.1.2` tag. Release assets were later normalised on GitHub
  to `xiaomi-companion.apk` + SHA-256 (see 1.1.3 notes).

## [1.1.1] - 2026-12-30

### Changed

- Version bump for v1.1.0 release artifacts.

### Release engineering

- Shipped with internal `versionName 1.0.0` (`versionCode 10000`) despite
  the `v1.1.1` tag, and with a manually uploaded `app-release.apk` asset.
  Both were later normalised on GitHub (see 1.1.3 notes).

## [1.1.0] - 2026-12-30

### Added

- Equalizer preset selection backed by `GET_CONFIG` / `SET_CONFIG`.
- Per-side touch-control (gesture) editor for single, double, triple and long press.
- Device setting toggles for dual-device connection, auto answer, adaptive sound,
  adaptive ANC, personalized ANC and in-ear detection when reported by the earbuds.
- Noise-control strength selector for ANC and Transparency when reported by the earbuds.
- Firmware version and live in-ear wear status in device information.
- Device profiles matched from the advertised Bluetooth name to choose which
  settings are queried; unknown Xiaomi / REDMI models fall back safely.
- New device profiles: Redmi Buds 6 Lite, Redmi Buds 5.
- Unit tests for config payloads, gesture merging and profile matching.

### Release engineering

- Shipped with internal `versionName 1.0.0` (`versionCode 10000`) despite
  the `v1.1.0` tag. Signed release build configuration, GitHub Actions CI
  and tag-driven release workflow were added in this cycle.

## [1.0.0] - 2026-12-29

First public major release.

### Added

- Native Android app for battery monitoring and ANC / Transparency / Off control.
- Classic Bluetooth RFCOMM (SPP) protocol implementation with mutual SAFER+
  authentication and TLV parsing.
- Frosted-glass home-screen widget with One UI Home native wallpaper blur and a
  translucent fallback for other launchers.
- Per-widget paired-device selection and active-mode highlighting.
- Persistent foreground connection service with status notification.
- Tap-to-open-app interaction and diagnostics screen.
- Minimal black-and-white adaptive launcher icon with Android 13+ monochrome layer.
- Unit tests for protocol framing, SAFER+ vectors, battery parsing and ANC modes.

### Changed

- Rebranded the app and repository to **Xiaomi Companion** as an open-source
  alternative to the Xiaomi Earbuds app.

### Release engineering

- GPL-3.0 license, contributor credits and AI-assisted development disclosure.
- Signed release build configuration, GitHub Actions CI and tag-driven release workflow.
- F-Droid metadata and store-listing assets.

[Unreleased]: https://github.com/VinceSuck/xiaomi-companion/compare/v1.1.3...HEAD
[1.1.3]: https://github.com/VinceSuck/xiaomi-companion/compare/v1.1.2...v1.1.3
[1.1.2]: https://github.com/VinceSuck/xiaomi-companion/compare/v1.1.1...v1.1.2
[1.1.1]: https://github.com/VinceSuck/xiaomi-companion/compare/v1.1.0...v1.1.1
[1.1.0]: https://github.com/VinceSuck/xiaomi-companion/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/VinceSuck/xiaomi-companion/releases/tag/v1.0.0
