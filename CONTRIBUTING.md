# Contributing to Xiaomi Companion

Thanks for helping improve Xiaomi Companion! Bug reports, device compatibility
reports, protocol captures, documentation fixes and pull requests are welcome.

## Before You Start

- Search existing [issues](https://github.com/VinceSuck/xiaomi-companion/issues)
  to avoid duplicates.
- For security issues, follow [SECURITY.md](SECURITY.md) instead of opening a
  public issue.
- By participating, you agree to follow our
  [Code of Conduct](CODE_OF_CONDUCT.md).

## Development Setup

1. Install **JDK 17** and the **Android SDK Platform 35** with
   **Build-Tools 35.0.0**.
2. Point Gradle at your SDK (`ANDROID_HOME` or `local.properties`).
3. Clone the repository (see `docs/BUILDING.md` for full setup):

   ```bash
   git clone https://github.com/VinceSuck/xiaomi-companion.git
   cd xiaomi-companion
   ```

4. Run the checks:

   ```bash
   ./gradlew testDebugUnitTest lintDebug assembleDebug
   ```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Making Changes

- Keep changes focused and consistent with the existing Kotlin and Compose style.
- Keep the protocol layer (`protocol/XiaomiProtocol.kt`) pure Kotlin and add JUnit
  tests for new frames, TLVs or parsers.
- Do not modify the widget's `RemoteViews`-safe structure or the Bluetooth protocol
  unless your change specifically targets them.
- Never commit signing keys, passwords, `local.properties` or other secrets.
- Update `CHANGELOG.md` (under `## [Unreleased]`) when behavior changes, and
  the relevant doc when setup/process changes (`docs/BUILDING.md`,
  `docs/PROTOCOL.md`, `docs/RELEASING.md`). Keep the README a summary —
  detail belongs in `docs/`.

## Testing Checklist

Before opening a pull request, please confirm:

- [ ] `./gradlew testDebugUnitTest lintDebug assembleDebug` passes.
- [ ] New protocol or battery logic has unit test coverage.
- [ ] Widget changes are tested on a real launcher (ideally One UI Home and one
      fallback launcher).
- [ ] No unrelated files or debug logging were left behind.
- [ ] The Bluetooth protocol and background-service behavior still work on a
      supported device when applicable.

## Pull Request Process

1. Fork the repository and create a branch from `main`.
2. Make your change with clear, descriptive commits.
3. Open a pull request describing what changed, why, and how you tested it.
4. Include the device/Android version used for hardware testing, or state clearly
   that hardware testing was not possible.
5. Be responsive to review feedback.

## Reporting Device Compatibility

Other Xiaomi / REDMI earbuds may use the same protocol. When reporting a new
device, include the model, firmware version, Android version, what works
(battery, ANC, Transparency) and relevant logs or packet captures if available.

## AI-Assisted Contributions

AI-assisted development is welcome, but contributors are responsible for
reviewing, testing and understanding all submitted code. Please disclose
substantial AI assistance in the pull request description.
