# Changelog

All notable changes to Xiaomi Companion are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions use
[Semantic Versioning](https://semver.org/).

## [1.1.1] - 2027-01-02

### Patch

- Version bump for v1.1.0 release artifacts.

## [1.1.0] - 2027-01-02

### Added

- Equalizer preset selection backed by `GET_CONFIG` / `SET_CONFIG`.
- 10-band custom equalizer editing (supported on models with full equalizer).
- Per-side touch-control (gesture) editor for single, double, triple and long press.
- Device setting toggles for dual-device connection, auto answer, adaptive sound,
  adaptive ANC, personalized ANC and in-ear detection when reported by the earbuds.
- Noise-control strength selector for ANC and Transparency when reported by the earbuds.
- Firmware version and live in-ear wear status in device information.
- Device profiles matched from the advertised Bluetooth name to choose which
  settings are queried; unknown Xiaomi / REDMI models fall back safely.
- New device profiles: Redmi Buds 6 Lite, Redmi Buds 5.
- Unit tests for config payloads, gesture merging and profile matching.

### Changed

- Updated DeviceProfiles to include Redmi Buds 6 Lite and Redmi Buds 5.
- EqualizerCard now shows "Tap to change EQ preset" when connected.
- Noise strength selector added to device settings screen.

### Release engineering

- Signed release build configuration, GitHub Actions CI and tag-driven release workflow.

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