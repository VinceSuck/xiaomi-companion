<h1 align="center">Xiaomi Companion</h1>

<p align="center">
  <img src="docs/images/banner.png" alt="Xiaomi Companion — open-source Xiaomi Earbuds companion app and widget" width="100%">
</p>

<p align="center">
  <a href="#features"><img src="https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+"></a>
  <a href="#features"><img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin"></a>
  <a href="#features"><img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"></a>
  <a href="#frosted-glass-widget"><img src="https://img.shields.io/badge/Blur-One%20UI%20Home-000000?style=for-the-badge&logo=samsung&logoColor=white" alt="One UI Home blur"></a>
  <a href="https://github.com/VinceSuck/xiaomi-companion"><img src="https://img.shields.io/badge/Version-1.0.0-8AB4F8?style=for-the-badge" alt="Version 1.0.0"></a>
  <a href="#author"><img src="https://img.shields.io/badge/AI--coded-DeepSeek%20V4.1%20Flash-7C3AED?style=for-the-badge&logo=opencode&logoColor=white" alt="AI-coded with DeepSeek V4.1 Flash"></a>
</p>

<p align="center">
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.redmi.buds.widget%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FVinceSuck%2Fxiaomi-companion%22%2C%22author%22%3A%22VinceSuck%22%2C%22name%22%3A%22Xiaomi%20Companion%22%7D">
    <img src="docs/images/obtainium-badge.png" alt="Add Xiaomi Companion to Obtainium" height="80">
  </a>
</p>

<p align="center">
  <strong>An open-source version of the Xiaomi Earbuds app — battery, ANC and Transparency control right on your home screen.</strong><br>
  A native Android app and frosted-glass home-screen widget that talk directly to Xiaomi / REDMI earbuds over Classic Bluetooth RFCOMM (SPP) — no proprietary Xiaomi Earbuds app required.
</p>

<p align="center">
  <em>Vibe-coded with AI — designed, implemented, tested and polished with <strong>DeepSeek V4.1 Flash</strong> in OpenCode.</em>
</p>

<p align="center">
  <img src="docs/images/widget.png" alt="Frosted-glass Xiaomi Companion widget on a Samsung One UI home screen" width="620">
  &nbsp;&nbsp;
  <img src="docs/images/icon.png" alt="Minimal black-and-white app icon" width="150">
</p>

---

## Features

Xiaomi Companion replaces the official Xiaomi Earbuds app for everyday battery and noise-control tasks, while remaining completely open source and offline.

### Battery monitoring

- Left earbud, right earbud and charging case percentages.
- Per-component charging flags and a single representative widget percentage based on the lowest available reading.
- Battery state refreshes over the live RFCOMM connection and via unsolicited earbud notifications.

### Noise control

- Switch between **ANC**, **Transparency** and **Off** from the app or directly from the home-screen widget.
- Active noise mode is highlighted with a brighter blue ring and full-white label.
- Commands are verified by querying the earbuds' reported run info after each change.

### Frosted-glass widget

- Resizable home-screen widget with a header, earbuds illustration, battery indicator and three large circular mode controls.
- On Samsung One UI Home (One UI 7+), the widget hooks into the launcher's native wallpaper blur and uses a light warm-neutral glass tint.
- Unsupported launchers fall back to a layered translucent glass gradient with the same sheen, hairline border and rounded corners.
- Per-widget device selection: each widget instance can target a different paired Bluetooth device and remembers the choice.
- Tapping the header, battery, earbuds or empty background opens the app; the three mode buttons send ANC commands.
- Header and controls stay pinned to opposite edges as the widget is resized taller.

### Equalizer and touch controls

- **Equalizer presets** (Balanced, Treble boost, Bass boost, Voice, Volume boost, Custom) read and applied over the control channel on supported models.
- **Per-side touch controls** for single tap, double tap, triple tap and long press, read from the earbuds and editable from the app.
- **Device settings** such as dual-device connection, auto answer, adaptive sound, adaptive ANC, personalized ANC and in-ear detection appear only when the connected earbuds report them.
- **Noise control strength** (Balanced, Light, Deep, Adaptive) for ANC and Transparency when the model supports `CONFIG_SOUND_CONTROL`.
- **Device information** now includes firmware version and live in-ear wear status.
- Model profiles match the advertised Bluetooth name and control which settings are queried; unknown Xiaomi / REDMI devices still get battery and noise control.

### Supported earbuds

- Verified on **REDMI Buds 8 Lite** over Classic Bluetooth RFCOMM (SPP), including mutual SAFER+ authentication and all three noise modes.
- Other Xiaomi / REDMI earbuds using the same protocol may work with model-specific feature profiles; compatibility reports and packet captures are welcome.
- Pure Kotlin protocol layer covered by JUnit tests for framing, TLVs, battery parsing, SAFER+ test vectors, ANC mode mapping, config parsing and device profile matching.

### Upcoming features

- Broader Xiaomi / REDMI earbud compatibility testing and device profiles.
- Additional widget layouts and customization options.
- Custom 10-band equalizer editing.
- F-Droid publication and additional release channels.

---

## Connect to your earbuds

1. Pair your earbuds in the phone's system Bluetooth settings.
2. Open **Xiaomi Companion** and grant the Bluetooth / nearby-devices permission.
3. Select the paired earbuds from the list, then tap **Connect**.
4. Allow notifications so the persistent service-status notification is shown.
5. Use the **ANC / Transparency / Off** buttons in the app.
6. Long-press the home screen, add the **Xiaomi Companion** widget, and choose the device in the configuration screen.
7. Tap the widget's mode buttons to switch noise control. Tap anywhere else on the widget to open the app.
8. Swiping the app away leaves the foreground service connected. Stop it from the notification's **Disconnect** action or the app's **Background service** card to release the control socket.

**Widget buttons**

- **ANC** — enable Active Noise Cancellation
- **Transparency** — enable Transparency mode
- **Off** — disable noise control
- **Header / battery / earbuds / background** — open the app

**Architecture**

```mermaid
flowchart LR
    subgraph UI["App & Widget"]
        A["MainActivity<br/>Jetpack Compose"]
        B["WidgetConfigurationActivity"]
        C["BudsWidgetProvider<br/>RemoteViews widget"]
    end

    subgraph Core["Core"]
        D["BudsBluetoothManager<br/>RFCOMM session"]
        E["XiaomiProtocol<br/>framing · SAFER+ · TLVs"]
        F["BudsConnectionService<br/>foreground connection"]
    end

    G[("REDMI Buds 8 Lite<br/>Classic Bluetooth SPP")]

    A --> D
    B --> C
    C -->|"ANC commands"| D
    F <--> D
    D --> E
    E <-->|"RFCOMM · UUID 0000fd2d"| G
```

- The protocol layer is pure Kotlin with no Android dependencies, so it is unit-tested without a device.
- `BudsBluetoothManager` owns the RFCOMM socket and serializes requests and responses.
- `BudsConnectionService` keeps the control channel alive in the background and can be stopped from its notification or from the app.
- The widget is pure `RemoteViews` (no Compose), because Android widgets cannot host Compose UI. Its visuals use XML shapes, layer-lists and vector drawables.

**Permissions**

| Permission | Why |
|---|---|
| `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN` (Android 12+) | Connect to and identify bonded earbuds; requested at runtime |
| `BLUETOOTH`, `BLUETOOTH_ADMIN`, location (Android 8–11) | Platform requirements for Bluetooth device discovery/listing |
| `POST_NOTIFICATIONS` (Android 13+) | Persistent background-service status notification |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Keep the connection service alive (Android 14+ connected-device type) |

**Bluetooth protocol**

The app talks to Xiaomi / REDMI earbuds over **Classic Bluetooth RFCOMM (SPP)**, not BLE/GATT. Service UUID: `0000fd2d-0000-1000-8000-00805f9b34fb`.

Frames use the reverse-engineered Redmi Buds protocol:

```text
FE DC BA | type | opcode | lengthHi lengthLo | [00 if response] | seq | payload... | EF
```

`length` counts the sequence byte plus the optional `00` response pad, so a complete frame is always `length + 8` bytes. Types are `C4` phone request, `04` response, `C0` earbuds request and `C7` earbuds notify.

- **Authentication** — custom Android Bluetooth SAFER+ challenge/response (128-bit key, 8 rounds) on `AUTH_CHALLENGE` (`0x50`) and `AUTH_CONFIRM` (`0x51`); both sides challenge each other before any device query is sent.
- **`GET_DEVICE_INFO` (`0x02`)** — firmware, VID/PID and battery TLV (`0x07`)
- **`GET_DEVICE_RUN_INFO` (`0x09`)** — current noise mode TLV (`0x09`), wear state (`0x0A`)
- **`ANC` (`0x08`)** — payload `02 04 mode` with mode `00` Off, `01` ANC, `02` Transparency; subcommand `02 06 value` controls in-ear detection
- **`GET_CONFIG` (`0xF3`)** and **`SET_CONFIG` (`0xF2`)** — read/write config values such as equalizer preset (`0x07`), gestures (`0x02`), dual connection (`0x04`), auto answer (`0x03`) and adaptive sound/ANC (`0x29`, `0x25`, `0x3B`)
- **`REPORT_STATUS` (`0x0E`)** and **`NOTIFY_CONFIG` (`0xF4`)** — unsolicited state pushes; each is ACKed with a response frame using the same sequence number.

Battery bytes are ordered left, right, case; bit 7 is the charging flag, bits 0–6 are the percentage and `0xFF` means unknown. ANC commands are verified by querying `GET_DEVICE_RUN_INFO` and checking the reported mode.

**Coexistence with the Xiaomi Earbuds app**

The Xiaomi control socket can only be held by one app at a time. While the background service is active it intentionally keeps the socket connected (even after the app is swiped away) so battery and ANC state stay live. Stop the service from its persistent notification or from the app to release the socket for the official Xiaomi Earbuds app. If the service is not running, a widget tap releases the socket a couple of seconds after the action. If another controller currently owns the socket, connection fails with a clear message asking you to close it and retry.

**Troubleshooting**

| Problem | Fix |
|---|---|
| `SDK location not found` | Set `ANDROID_HOME` or create `local.properties` with `sdk.dir=...` |
| `Failed to install the following Android SDK packages` | Run `sdkmanager "platforms;android-35" "build-tools;35.0.0"` and accept licenses |
| `./gradlew: Permission denied` | Run `chmod +x gradlew` |
| `Unsupported class file major version` | Use JDK 17 and set `JAVA_HOME` |
| Build stuck downloading Gradle | Check network/proxy; the wrapper needs `services.gradle.org` once |
| App cannot list paired devices | Grant Bluetooth / nearby-devices permission, or pair the buds first in system settings |
| Widget shows “Tap to connect” | Tap any mode button to reconnect, or open the app / start the background service; the widget releases the control socket while idle |
| No persistent service notification | Allow notifications for the app (Android 13+); check the Background service card in the app |
| Control channel cannot be opened | Close the Xiaomi Earbuds app (or any other controller), make sure the buds are not connected to another phone, then retry |
| Authentication times out | Close apps holding the control socket, keep the buds nearby and awake, then retry |

---

## Installation links

- Latest signed build: [GitHub Releases](https://github.com/VinceSuck/xiaomi-companion/releases/latest)
- Package metadata and F-Droid submission notes: [`docs/FDROID.md`](docs/FDROID.md)
- Changelog: [`CHANGELOG.md`](CHANGELOG.md)

### Installing with Obtainium

[Obtainium](https://github.com/ImranR98/Obtainium) installs and updates apps directly from GitHub Releases. Tap the Obtainium button at the top of this page on an Android phone with Obtainium installed, or add the repository manually:

```text
https://github.com/VinceSuck/xiaomi-companion
```

Obtainium will track new `v*` GitHub Releases and offer updates automatically.

### Installing on Android

Download the latest `xiaomi-companion.apk` from the [GitHub Releases page](https://github.com/VinceSuck/xiaomi-companion/releases/latest).

Each release includes:

- `xiaomi-companion.apk` — signed APK for sideloading
- `xiaomi-companion.apk.sha256` — SHA-256 checksum

Verify the APK checksum before installing:

```bash
sha256sum -c xiaomi-companion.apk.sha256
```

Install the APK from your file manager or browser, allowing installation from unknown sources for that app when prompted. The app requires **Android 8.0 (API 26) or newer**.

> Release builds use the project's release signing key. If you previously installed a debug build, uninstall it first because Android will reject an update signed with a different key.

### Installing from source

**Requirements**

- JDK 17 (JDK 21 also works with Gradle 8.13)
- Android SDK Platform 35 (`platforms;android-35`)
- Android SDK Build-Tools 35.0.0 (`build-tools;35.0.0`)
- Android Studio (recommended) or Android command-line tools
- An Android device running Android 8.0 (API 26) or newer
- Paired Xiaomi / REDMI earbuds for real-device testing (verified with REDMI Buds 8 Lite)

**Quick start**

```bash
git clone https://github.com/VinceSuck/xiaomi-companion.git
cd xiaomi-companion

# Point Gradle at your Android SDK (or create local.properties)
export ANDROID_HOME="$HOME/Android/Sdk"

# Build, test and lint
./gradlew testDebugUnitTest lintDebug assembleDebug

# Install on a USB-connected phone
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Windows users can run `gradlew.bat testDebugUnitTest lintDebug assembleDebug`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

<details>
<summary><strong>Full step-by-step setup for Windows, macOS and Linux</strong></summary>

**1. Install JDK 17**

Install a JDK 17 distribution (for example Eclipse Temurin or the JDK bundled with Android Studio) and make sure `JAVA_HOME` points to it.

```bash
# macOS / Linux example
export JAVA_HOME=/path/to/jdk-17
export PATH="$JAVA_HOME/bin:$PATH"

# Windows (PowerShell) example
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

Verify with `java -version`.

**2. Install the Android SDK**

Option A — Android Studio:

1. Install Android Studio.
2. Open **Settings → Languages & Frameworks → Android SDK**.
3. On the **SDK Platforms** tab, install **Android 15 (API 35)**.
4. On the **SDK Tools** tab, install **Android SDK Build-Tools 35.0.0** and **Android SDK Platform-Tools**.

Option B — Command-line tools only:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"

sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
yes | sdkmanager --licenses
```

On Windows, `ANDROID_HOME` might look like `C:\Users\<you>\AppData\Local\Android\Sdk`.

**3. Point Gradle at the SDK**

Gradle finds the SDK through `ANDROID_HOME` (or `ANDROID_SDK_ROOT`). You can also create a local `local.properties` file in the project root (git-ignored and must not be committed):

```properties
# macOS / Linux
sdk.dir=/home/you/Android/Sdk

# Windows (escape backslashes or use forward slashes)
sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk
```

**4. Build**

```bash
# macOS / Linux
chmod +x gradlew          # only needed if execute permission was lost
./gradlew assembleDebug

# Windows
gradlew.bat assembleDebug
```

Gradle downloads its own distribution and dependencies on the first build, so an internet connection is required once.

**5. Run tests and lint**

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
```

**6. Install on a phone**

Via USB debugging:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or copy `app-debug.apk` to the phone and open it from a file manager, allowing installation from unknown sources for that file manager.

</details>

**Building a signed release APK**

Create a keystore and put its details in `signing/keystore.properties` (git-ignored):

```properties
storeFile=signing/xiaomi-companion-release.jks
storePassword=...
keyAlias=xiaomi-companion
keyPassword=...
```

`app/build.gradle.kts` also accepts `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` environment variables for CI. Then run:

```bash
./gradlew clean testDebugUnitTest lintRelease assembleRelease
```

The signed APK is written to `app/build/outputs/apk/release/`. Keep keystores and passwords out of version control — `.gitignore` ignores `*.jks`, `*.keystore`, `signing/` and `release-signing/`.

**Continuous integration and releases**

- `.github/workflows/ci.yml` runs unit tests, lint and a debug build on every push and pull request.
- Pushing a `v*` tag triggers `.github/workflows/release.yml`, which builds a signed APK and publishes it to GitHub Releases with a SHA-256 checksum for Obtainium and manual installs. Configure repository secrets `ANDROID_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` first.
- Add `docs/releases/<tag>.md` before tagging for custom release notes; otherwise GitHub generates notes automatically.
- F-Droid metadata lives in `fastlane/metadata/android/en-US/`, with submission steps in [`docs/FDROID.md`](docs/FDROID.md).

**Tech stack**

| Component | Version / Choice |
|---|---|
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material 3 (app), RemoteViews + XML drawables (widget) |
| Compose BOM | 2024.10.01 |
| Android Gradle Plugin | 8.7.0 |
| Gradle wrapper | 8.13 |
| Compile / Target SDK | 35 (Android 15) |
| Min SDK | 26 (Android 8.0) |
| Bluetooth transport | Classic Bluetooth RFCOMM (SPP), UUID `0000fd2d-0000-1000-8000-00805f9b34fb` |
| App version | 1.0.0 (`versionCode 10000`) |

---

## Widget and launcher icon

**Widget appearance, blur and sizing**

| Aspect | Implementation |
|---|---|
| **Real blur** | Android `RemoteViews` has no backdrop-blur API. One UI Home exposes an undocumented integration for third-party widgets: the root view uses `@android:id/background` with a semi-transparent color, and the provider declares Samsung's `widgetStyle="colorful"` and a real `widgetSize`. The launcher blurs the wallpaper crop behind the widget and uses the view's alpha (`84`, warm-neutral charcoal) as the tint. |
| **Fallback** | On launchers without that support (including stock Android and Xiaomi HyperOS) the same root view draws a layered translucent neutral-charcoal gradient, with a top glass sheen, subtle 1dp hairline border and 24dp rounded corners. |
| **Why not Miuix/Compose** | Miuix's blur/glass components are Compose-based (and use platform blur APIs on API 33+). `RemoteViews` cannot host Compose UI, so the visual language is reproduced with RemoteViews-safe `LinearLayout` / `ImageView` / `TextView` and XML shape, layer-list and vector drawables instead. |
| **Sizing** | Resizable home-screen widget (`minWidth=250dp`, `minHeight=130dp`) that works across grid sizes. The header and controls stay pinned to opposite edges with a flexible spacer as the widget grows. |
| **State and interaction** | Three 52dp circular mode buttons with 11sp labels; the active mode gets a brighter blue ring/fill and full-white label. Tapping a button or its label sends the ANC command; tapping the header, battery, earbuds or background opens the app. |

**Launcher icon**

The launcher icon is a minimalist black-and-white design: a full-black background with a clean white charging-case silhouette, a single seam cut and a small LED cutout.

| Layer | Resource |
|---|---|
| Adaptive icon definition | `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml` (108dp canvas, case inside the 66dp safe area) |
| Background | `drawable-*/ic_launcher_background.png` — full-bleed solid black |
| Foreground | `drawable-*/ic_launcher_foreground.png` — white case on transparent canvas |
| Monochrome | `drawable/ic_launcher_monochrome.xml` — Android 13+ themed icon silhouette |
| Legacy fallbacks | `mipmap-*/ic_launcher*.png` — square/round icons for older launchers |
| Editable sources | `assets/ic_launcher_*.svg` and 512px previews in `assets/` |

<table>
  <tr>
    <td width="65%" align="center">
      <img src="docs/images/widget.png" alt="Widget on One UI Home" width="100%">
      <br>
      <sub>Frosted-glass home-screen widget with native One UI wallpaper blur.</sub>
    </td>
    <td width="35%" align="center">
      <img src="docs/images/icon.png" alt="Adaptive launcher icon" width="150">
      <br>
      <sub>Minimal black and white launcher icon.</sub>
    </td>
  </tr>
</table>

---

## Author

<table>
  <tr>
    <td align="center" width="220">
      <a href="https://github.com/VinceSuck">
        <img src="https://github.com/VinceSuck.png" width="100" alt="VinceSuck"><br>
        <strong>VinceSuck</strong>
      </a><br>
      <sub>Creator · Maintainer · Hardware testing</sub>
    </td>
    <td align="center" width="220">
      <strong>DeepSeek V4.1 Flash</strong><br>
      <sub>AI pair programmer · OpenCode</sub><br>
      <sub>Design · implementation · tests · docs</sub>
    </td>
  </tr>
</table>

This project is proudly **vibe-coded with AI**. The Android app, frosted-glass widget, adaptive icon, tests and documentation were built collaboratively between [VinceSuck](https://github.com/VinceSuck) and **DeepSeek V4.1 Flash** running inside [OpenCode](https://opencode.ai).

AI assisted with:

- reverse-engineering and implementing the REDMI Buds RFCOMM/SAFER+ protocol
- Kotlin, Jetpack Compose and RemoteViews implementation
- One UI Home blur integration and widget design
- adaptive launcher icon design and all visual/README assets
- unit tests, lint fixes, build verification and on-device testing
- writing and polishing this documentation

---

## Licence

This project is licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE) for the full text.

This project is for educational and interoperability purposes. Protocol research is based on community work such as Gadgetbridge (AGPL-3.0), XiaomayEarbudsWin (MIT), BudsLink and PairFree, whose own licenses are respected. This project is not affiliated with Xiaomi, Redmi or Samsung.

---

## Attributions

- **Protocol references:** Gadgetbridge's `redmibuds` implementation (AGPL-3.0, protocol reference only), [Apechi/XiaomayEarbudsWin](https://github.com/Apechi/XiaomayEarbudsWin) (MIT; framing/auth/protocol cross-check) and [BudsLink](https://maniacx.github.io/BudsLink/redmi) (device compatibility/testing reports).
- **SAFER+ implementation:** ported from the MIT-licensed XiaomayEarbudsWin implementation and checked against its published test vectors in `XiaomiProtocolTest`.
- **Hardware verification:** on REDMI Buds 8 Lite the mutual SAFER+ handshake and the Off, ANC and Transparency commands were each confirmed by parsing the earbuds' subsequent `GET_DEVICE_RUN_INFO` response and `REPORT_STATUS` / `NOTIFY_CONFIG` notifications. The app tries the insecure RFCOMM socket first because it connected immediately on Samsung/Android while the secure variant could time out.
- **Open-source stack:** Kotlin, Jetpack Compose, AndroidX, Gradle and the Android Open Source Project.
- **AI tooling:** DeepSeek V4.1 Flash and OpenCode.

---

<p align="center">
  <sub>Vibe-coded with Kotlin, Jetpack Compose, DeepSeek V4.1 Flash and an unhealthy amount of Bluetooth logs.</sub>
</p>
