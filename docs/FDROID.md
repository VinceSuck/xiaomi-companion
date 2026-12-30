# Publishing Xiaomi Companion on F-Droid

Xiaomi Companion is a good F-Droid candidate: GPL-3.0 licensed, no Google Play
Services dependency, no internet permission, and a reproducible Gradle build.

## What is already in this repository

- `fastlane/metadata/android/en-US/` contains the store listing:
  - `title.txt`, `short_description.txt`, `full_description.txt`
  - `changelogs/<versionCode>.txt` (one file per release; see `docs/RELEASING.md`)
  - `images/icon.png`, `images/featureGraphic.png` and phone screenshots
- Signed release builds are produced by `.github/workflows/release.yml` when a
  `vX.Y.Z` tag is pushed.
- The release APK is attached to GitHub Releases as `xiaomi-companion.apk`
  with a SHA-256 checksum.

## Submission steps

1. **Publish a tagged release first** (for example `v1.1.3`) and confirm the GitHub
   Actions release workflow succeeds.
2. **Review the listing text and screenshots** in `fastlane/metadata/android/en-US/`.
   Update the changelog file when `versionCode` changes.
3. **Open a Request for Packaging (RFP)** or submit a merge request to
   [`fdroiddata`](https://gitlab.com/fdroid/fdroiddata) with a metadata file based
   on the template below.
4. **Respond to review comments.** F-Droid maintainers build from source using
   their own signing key, so the repository's release keystore is not needed for
   F-Droid distribution.

## Metadata template

> The application ID is `io.github.vincesuck.xiaomicompanion` (since v1.1.3),
> so the F-Droid metadata file must be
> `metadata/io.github.vincesuck.xiaomicompanion.yml` to match the APK.

```yaml
Categories:
  - Connectivity
License: GPL-3.0-only
AuthorName: VinceSuck
WebSite: https://github.com/VinceSuck/xiaomi-companion
SourceCode: https://github.com/VinceSuck/xiaomi-companion
IssueTracker: https://github.com/VinceSuck/xiaomi-companion/issues
Changelog: https://github.com/VinceSuck/xiaomi-companion/releases

AutoName: Xiaomi Companion

RepoType: git
Repo: https://github.com/VinceSuck/xiaomi-companion.git

Builds:
  - versionName: 1.1.3
    versionCode: 10103
    commit: v1.1.3
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 1.1.3
CurrentVersionCode: 10103
```

## Notes for reviewers

- **Device access:** Classic Bluetooth RFCOMM (SPP) to Xiaomi / REDMI earbuds;
  no network access.
- **Permissions:** Bluetooth / nearby-devices, location on older Android versions
  (platform requirement for Bluetooth listing), notifications and connected-device
  foreground service.
- **Signing:** release signing is configured through ignored `signing/keystore.properties`
  or CI secrets; no keys or passwords are committed.
- **Anti-features:** none expected (no ads, no tracking, no non-free network service).
