# Building Xiaomi Companion

Full build setup lives here so the README stays short. Release process and
versioning: [RELEASING.md](RELEASING.md). Protocol details:
[PROTOCOL.md](PROTOCOL.md).

## Requirements

- JDK 17 (JDK 21 also works with Gradle 8.13); set `JAVA_HOME`
- Android SDK Platform 37.2 (`platforms;android-37.2`)
- Android SDK Build-Tools 36.0.0 (`build-tools;36.0.0`)
- Android Studio (recommended) or the Android command-line tools
- For on-device testing: Android 8.0 (API 26)+ and paired Xiaomi / REDMI earbuds

## Quick start

```bash
git clone https://github.com/VinceSuck/xiaomi-companion.git
cd xiaomi-companion

# Point Gradle at your Android SDK (or create local.properties, see below)
export ANDROID_HOME="$HOME/Android/Sdk"

# Build, test and lint
./gradlew testDebugUnitTest lintDebug assembleDebug

# Install on a USB-connected phone
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Windows: use `gradlew.bat testDebugUnitTest lintDebug assembleDebug`.
The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## SDK setup

**Android Studio:** Settings → Languages & Frameworks → Android SDK → install
_Android 17 (API 37.2)_ plus _Android SDK Build-Tools 36.0.0_ and _Platform-Tools_.

**Command line only:**

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
sdkmanager "platform-tools" "platforms;android-37.2" "build-tools;36.0.0"
yes | sdkmanager --licenses
```

**Point Gradle at the SDK** via `ANDROID_HOME`/`ANDROID_SDK_ROOT`, or create a
git-ignored `local.properties` in the project root (never commit it):

```properties
# macOS / Linux
sdk.dir=/home/you/Android/Sdk
# Windows (escape backslashes or use forward slashes)
sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk
```

## Commands

| Goal | Command |
|---|---|
| Unit tests | `./gradlew testDebugUnitTest` |
| Lint | `./gradlew lintDebug` |
| Debug APK | `./gradlew assembleDebug` |
| All checks (matches CI) | `./gradlew testDebugUnitTest lintDebug assembleDebug` |

Gradle downloads its own distribution and dependencies on first build, so an
internet connection is required once. Troubleshooting for common build errors
is in the README troubleshooting table.

## Signed release builds

Create a keystore and put its details in `signing/keystore.properties`
(git-ignored):

```properties
storeFile=signing/xiaomi-companion-release.jks
storePassword=...
keyAlias=xiaomi-companion
keyPassword=...
```

`app/build.gradle.kts` also accepts `RELEASE_STORE_FILE`,
`RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`
environment variables (used by CI). Then:

```bash
./gradlew clean testDebugUnitTest lintRelease assembleRelease
```

The signed APK is written to `app/build/outputs/apk/release/`. Keep keystores
and passwords out of version control — `.gitignore` covers `*.jks`,
`*.keystore`, `signing/` and `release-signing/`. For tagged releases, prefer
the automated workflow in [RELEASING.md](RELEASING.md) over building by hand.

## Tech stack

| Component | Version / Choice |
|---|---|
| Language | Kotlin 2.5.0 (AGP 9 built-in Kotlin) |
| UI | Jetpack Compose + Material 3 (app), RemoteViews + XML drawables (widget) |
| Compose BOM | 2024.10.01 |
| Android Gradle Plugin | 9.5.3 |
| Gradle wrapper | 9.9.4 |
| Compile / Target SDK | 37.2 / 35 (target kept at 35 deliberately; bump only with on-device behaviour testing) |
| Min SDK | 26 (Android 8.0) |
| Bluetooth transport | Classic Bluetooth RFCOMM (SPP), UUID `0000fd2d-0000-1000-8000-00805f9b34fb` |
| Application ID | `io.github.vincesuck.xiaomicompanion` (since v1.1.3) |
