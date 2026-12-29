# Publishing Xiaomi Companion on F-Droid

Xiaomi Companion is a good F-Droid candidate: GPL-3.0 licensed, no Google Play
Services dependency, no internet permission, and a reproducible Gradle build.

## What is already in this repository

- `fastlane/metadata/android/en-US/` contains the store listing:
  - `title.txt`, `short_description.txt`, `full_description.txt`
  - `changelogs/10000.txt` (filename matches `versionCode`)
  - `images/icon.png`, `images/featureGraphic.png` and phone screenshots
- Signed release builds are produced by `.github/workflows/release.yml` when a
  `v*` tag is pushed.
- The release APK and AAB are attached to GitHub Releases with SHA-256 checksums.

## Submission steps

1. **Publish a tagged release first** (for example `v1.0.0`) and confirm the GitHub
   Actions release workflow succeeds.
2. **Review the listing text and screenshots** in `fastlane/metadata/android/en-US/`.
   Update the changelog file when `versionCode` changes.
3. **Open a Request for Packaging (RFP)** or submit a merge request to
   [`fdroiddata`](https://gitlab.com/fdroid/fdroiddata) with a metadata file based
   on the template below.
4. **Respond to review comments.** F-Droid maintainers build from source using
   their own signing key, so the repository's release keystore is not needed for
   F-Droid distribution.

## Metadata template (`metadata/com.xiaomi.companion.yml` or current app ID)

> Use the existing application ID `com.redmi.buds.widget` in the filename to match
> the APK, for example `metadata/com.redmi.buds.widget.yml`.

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
  - versionName: 1.0.0
    versionCode: 10000
    commit: v1.0.0
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 1.0.0
CurrentVersionCode: 10000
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
