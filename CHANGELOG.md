# Changelog

All notable changes to Xiaomi Companion are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions use
[Semantic Versioning](https://semver.org/).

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

[1.0.0]: https://github.com/VinceSuck/xiaomi-companion/releases/tag/v1.0.0
