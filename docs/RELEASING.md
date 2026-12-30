# Releasing Xiaomi Companion

One canonical process. If a step here disagrees with a workflow file, the
workflow file wins — fix this document in the same change.

## Naming scheme (canonical)

| Thing | Scheme | Example |
|---|---|---|
| Product | Xiaomi Companion | — |
| Repository | `VinceSuck/xiaomi-companion` | — |
| Gradle project | `xiaomi-companion` (`settings.gradle.kts`) | — |
| `applicationId` / Kotlin package | `io.github.vincesuck.xiaomicompanion` | stable since v1.1.3; do not rename casually — it is a new app install |
| Version | Semantic Versioning, `MAJOR.MINOR.PATCH` | `1.1.3` |
| Git tag | `v` + versionName, exactly | `v1.1.3` |
| `versionCode` | derived: `major*10000 + minor*100 + patch` | `1.1.3` → `10103` |
| Release title | the tag | `v1.1.3` |
| Release assets | `xiaomi-companion.apk`, `xiaomi-companion.apk.sha256` | never `app-release.apk` |
| Release notes | `docs/releases/<tag>.md` | `docs/releases/v1.1.3.md` |
| Changelog | `CHANGELOG.md` (Keep a Changelog) | entry per version, dated on release day |
| F-Droid changelog | `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` | `10103.txt` |

`appVersionName` in `app/build.gradle.kts` is the single source of truth.
`versionCode` is computed from it there — never edit them separately.

## Release checklist

1. Land all changes on `main` (CI green).
2. In `app/build.gradle.kts`, set `appVersionName` to the new version.
3. Update `CHANGELOG.md`: move `## [Unreleased]` notes into
   `## [X.Y.Z] - YYYY-MM-DD`, add compare/release links at the bottom.
4. Write `docs/releases/vX.Y.Z.md` (highlights + install steps; keep it short,
   link the changelog instead of duplicating it).
5. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
6. Update `CITATION.cff` (`version`, `date-released`) and the README version
   badge / tech-stack table.
7. Commit as `chore(release): vX.Y.Z`, push `main`.
8. Tag and push: `git tag vX.Y.Z && git push origin vX.Y.Z`.
   The Release workflow verifies tag == `appVersionName`, requires the
   release-notes file, builds a signed APK, and publishes the GitHub Release.
   Do **not** upload APKs by hand — manual uploads are how asset names drifted
   in v1.1.1/v1.1.2.
9. Verify the GitHub Release: title is the tag, assets are
   `xiaomi-companion.apk` + `.sha256`, checksum verifies.

## Versioning rules

- **Patch** (`1.1.4`): fixes, docs/build tidy-ups with no new user features.
- **Minor** (`1.2.0`): new features, new device/settings support.
- **Major** (`2.0.0`): breaking changes (e.g. package/applicationId changes).
- Pre-1.0-style drift is over: every tag from v1.1.3 on ships with
  `versionName` == tag-without-`v`. Releases before that (v1.1.0–v1.1.2)
  shipped mismatched internal versions (`1.0.0`/`1.0.1`); they are kept as
  published history and their assets/titles were normalised on GitHub.

## Signing

Release signing uses the `signing/` keystore locally (git-ignored,
see `docs/BUILDING.md`) or the repository secrets
`ANDROID_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`
in CI. Never commit keystores or passwords.
