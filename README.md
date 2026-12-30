<h1 align="center">Xiaomi Companion</h1>

<p align="center">
  <img src="docs/images/banner.png" alt="Xiaomi Companion — open-source Xiaomi Earbuds companion app and widget" width="100%">
</p>

<p align="center">
  <a href="#features"><img src="https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+"></a>
  <a href="docs/BUILDING.md"><img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin"></a>
  <a href="docs/BUILDING.md"><img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"></a>
  <a href="https://github.com/VinceSuck/xiaomi-companion/releases/tag/v1.1.3"><img src="https://img.shields.io/badge/Version-1.1.3-8AB4F8?style=for-the-badge" alt="Version 1.1.3"></a>
  <a href="#author"><img src="https://img.shields.io/badge/AI--coded-DeepSeek%20V4.1%20Flash-7C3AED?style=for-the-badge&logo=opencode&logoColor=white" alt="AI-coded with DeepSeek V4.1 Flash"></a>
</p>

<p align="center">
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.vincesuck.xiaomicompanion%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FVinceSuck%2Fxiaomi-companion%22%2C%22author%22%3A%22VinceSuck%22%2C%22name%22%3A%22Xiaomi%20Companion%22%7D">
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

- **Battery monitoring** — left earbud, right earbud and charging case percentages, with per-component charging flags and live updates over the RFCOMM connection.
- **Noise control** — switch between **ANC**, **Transparency** and **Off** from the app or directly from the home-screen widget. Commands are verified by querying the earbuds' reported run info after each change.
- **Frosted-glass widget** — size-aware widget (4x2 full, 2x2 square, and 2x1 wide/short layouts chosen automatically on resize) with header, battery indicator and three circular mode controls. On Samsung One UI Home (One UI 7+) it uses native wallpaper blur; other launchers get a translucent glass fallback. Per-widget device selection.
- **Equalizer & touch controls** — per-model EQ presets, custom 10-band EQ on supported models, and per-side tap/long-press gesture editing (including which noise modes a long press cycles through).
- **Find my earbuds & low latency** — ring a bud from the app, and a game-mode low-latency toggle where the model supports it.
- **Device settings** — dual-device connection, auto answer, adaptive sound/ANC, personalized ANC, in-ear detection and noise-control strength, shown only when the connected earbuds report them.
- **Device profiles** — model profiles matched from the advertised Bluetooth name control which settings are queried; unknown Xiaomi / REDMI devices still get battery and noise control.

### Supported earbuds

- Verified on **REDMI Buds 8 Lite** over Classic Bluetooth RFCOMM (SPP), including mutual SAFER+ authentication and all three noise modes.
- Profiles exist for REDMI Buds 3–8 families (incl. Pro/Lite/Play), Xiaomi Buds 3–6, OpenWear Stereo and POCO Buds/Pods — see `device/DeviceProfile.kt`. Models without ANC hardware (e.g. REDMI Buds 4 Active / 6 Active / 8 Active, per Xiaomi's official FAQs) correctly hide noise control. Feature sets follow Gadgetbridge's hardware-tested lists and other projects' protocol research; see "Research findings" in [docs/PROTOCOL.md](docs/PROTOCOL.md).
- Compatibility reports are welcome: use the *Device compatibility* issue template.
- Pure Kotlin protocol layer covered by JUnit tests for framing, TLVs, battery parsing, SAFER+ test vectors, ANC mode mapping, config parsing and device profile matching.

---

## Installation

> **Upgrading from v1.1.2 or older?** The application ID changed in v1.1.3
> (`com.redmi.buds.widget` → `io.github.vincesuck.xiaomicompanion`). Android
> treats this as a new app: uninstall the old build first, then install the
> new APK and re-add the widget.

- **Latest release:** [GitHub Releases](https://github.com/VinceSuck/xiaomi-companion/releases/latest) — download `xiaomi-companion.apk`.
- **Checksum:** every release includes `xiaomi-companion.apk.sha256`. Verify with `sha256sum -c xiaomi-companion.apk.sha256` before installing.
- **Obtainium:** tap the badge at the top of this page, or add `https://github.com/VinceSuck/xiaomi-companion` manually. Obtainium tracks `v*` releases automatically. (If you tracked the old application ID, remove and re-add the app.)
- Requires **Android 8.0 (API 26) or newer**. Release builds are signed with the project release key; uninstall any debug build first, as Android rejects updates signed with a different key.
- F-Droid metadata and submission notes: [`docs/FDROID.md`](docs/FDROID.md). Changelog: [`CHANGELOG.md`](CHANGELOG.md).

## Quick start

1. Pair your earbuds in the phone's system Bluetooth settings.
2. Open **Xiaomi Companion** and grant the Bluetooth / nearby-devices permission.
3. Select the paired earbuds, then tap **Connect**.
4. Allow notifications so the persistent service-status notification is shown.
5. Use the **ANC / Transparency / Off** buttons in the app.
6. Long-press the home screen, add the **Xiaomi Companion** widget, and choose the device in the configuration screen.
7. Tap the widget's mode buttons to switch noise control; tap anywhere else to open the app.
8. Swiping the app away leaves the foreground service connected. Stop it from the notification's **Disconnect** action or the app's **Background service** card to release the control socket for the official Xiaomi Earbuds app.

---

## Building from source

```bash
git clone https://github.com/VinceSuck/xiaomi-companion.git
cd xiaomi-companion
export ANDROID_HOME="$HOME/Android/Sdk"   # or create local.properties
./gradlew testDebugUnitTest lintDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requirements (JDK 17, Android SDK 35), full setup, signed-release builds and
the tech-stack table: **[docs/BUILDING.md](docs/BUILDING.md)**.
How releases are versioned, tagged and published: **[docs/RELEASING.md](docs/RELEASING.md)**.

## Architecture & protocol

App/widget UI → `BudsBluetoothManager` (RFCOMM session) → `XiaomiProtocol`
(framing · SAFER+ · TLVs) → earbuds over RFCOMM SPP
(UUID `0000fd2d-0000-1000-8000-00805f9b34fb`); `BudsConnectionService` keeps
the channel alive in the background. The widget is pure `RemoteViews` because
Android widgets cannot host Compose UI.

Details — frame format, opcodes, permissions, widget blur, coexistence with
the official app: **[docs/PROTOCOL.md](docs/PROTOCOL.md)**. The original
feasibility research is archived in
[`docs/history/feasibility-report.md`](docs/history/feasibility-report.md).

## Troubleshooting

| Problem | Fix |
|---|---|
| `SDK location not found` | Set `ANDROID_HOME` or create `local.properties` with `sdk.dir=...` (see [docs/BUILDING.md](docs/BUILDING.md)) |
| `Failed to install the following Android SDK packages` | Run `sdkmanager "platforms;android-37.2" "build-tools;36.0.0"` and accept licenses |
| `./gradlew: Permission denied` | Run `chmod +x gradlew` |
| `Unsupported class file major version` | Use JDK 17 and set `JAVA_HOME` |
| App cannot list paired devices | Grant Bluetooth / nearby-devices permission, or pair the buds first in system settings |
| Widget shows “Tap to connect” | Tap any mode button to reconnect, or open the app / start the background service |
| No persistent service notification | Allow notifications for the app (Android 13+) |
| Control channel cannot be opened | Close the Xiaomi Earbuds app (or any other controller), make sure the buds are not connected to another phone, then retry |
| Authentication times out | Close apps holding the control socket, keep the buds nearby and awake, then retry |

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for setup, the testing checklist and
the PR process. Security reports: [SECURITY.md](SECURITY.md) (please don't
open a public issue). Code of conduct: [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).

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

This project is proudly **vibe-coded with AI**, collaboratively between
[VinceSuck](https://github.com/VinceSuck) and **DeepSeek V4.1 Flash** in
[OpenCode](https://opencode.ai) — protocol reverse-engineering, Kotlin/Compose
and RemoteViews implementation, icon and widget design, tests and docs.

## Licence

GNU General Public License v3.0 — see [LICENSE](LICENSE). For educational and
interoperability purposes; protocol research is based on community work such
as Gadgetbridge (AGPL-3.0), XiaomayEarbudsWin (MIT), BudsLink and PairFree,
whose own licences are respected. Not affiliated with Xiaomi, Redmi or Samsung.

## Attributions

- **Protocol references:** Gadgetbridge's `redmibuds` implementation (AGPL-3.0, reference only), [Apechi/XiaomayEarbudsWin](https://github.com/Apechi/XiaomayEarbudsWin) (MIT) and [BudsLink](https://maniacx.github.io/BudsLink/redmi) (compatibility reports).
- **SAFER+:** ported from the MIT-licensed XiaomayEarbudsWin implementation, checked against its published test vectors in `XiaomiProtocolTest`.
- **Hardware verification:** REDMI Buds 8 Lite — mutual SAFER+ handshake and Off/ANC/Transparency commands confirmed against device responses. The app tries the insecure RFCOMM socket first because it connected immediately on Samsung/Android while the secure variant could time out.
- **Stack:** Kotlin, Jetpack Compose, AndroidX, Gradle. **AI tooling:** DeepSeek V4.1 Flash + OpenCode.

---

<p align="center">
  <sub>Vibe-coded with Kotlin, Jetpack Compose, DeepSeek V4.1 Flash and an unhealthy amount of Bluetooth logs.</sub>
</p>
