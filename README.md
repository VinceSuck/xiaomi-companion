# REDMI Buds 8 Lite Widget

A native Android app and 4×2 home-screen widget for monitoring and controlling
**REDMI Buds 8 Lite** earbuds over Classic Bluetooth RFCOMM (SPP), without
opening the official Xiaomi Earbuds app.

## Features

- **Battery monitoring** – left earbud, right earbud and charging case levels,
  including per-component charging flags.
- **Noise control** – switch between **ANC**, **Transparency** and **Off** from
  the app or directly from the home-screen widget.
- **Device selection** – pick any paired Bluetooth device; the selected device
  is remembered for both the app and each widget instance.
- **Background connection service** – a foreground service keeps the RFCOMM
  session alive after the app is swiped away from recents, with a persistent
  notification showing whether the service is active and whether the earbuds
  are connected.
- **Widget configuration** – the 4×2 widget lets each instance target a
  different paired device and highlights the active noise mode. It uses a
  frosted-glass card with large rounded corners, a subtle top sheen and
  hairline edge: brand/status header, earbuds illustration, battery icon with
  a single representative percentage (the lowest available reading) and three
  large circular ANC / Transparency / Off controls with labels. The header
  stays anchored at the top and the controls at the bottom when the widget is
  resized taller.
- **Frosted-glass background** – on Samsung One UI Home (One UI 7+) the
  widget hooks into the launcher's native wallpaper blur, so the wallpaper
  behind the card is really blurred and tinted with a light warm-neutral
  charcoal glass color that adapts to light and dark wallpapers. Launchers without a
  third-party widget backdrop-blur API fall back to a layered translucent
  glass gradient with the same sheen and border; no fake blurred bitmap is
  used.
- **Open app from widget** – tap the widget header/body (anywhere except the
  three mode buttons) to open the app.
- **Diagnostics** – shows connection state, device info (name, vendor ID,
  product ID) and human-readable errors.
- **Unit-tested protocol layer** – frame encoding/decoding, TLV parsing, battery
  parsing and ANC mode mapping are pure Kotlin and covered by JUnit tests.

## Requirements

- **JDK 17** (JDK 21 also works with Gradle 8.13)
- **Android SDK Platform 35** (`platforms;android-35`)
- **Android SDK Build-Tools 35.0.0** (`build-tools;35.0.0`)
- **Android Studio** (recommended) or the Android command-line tools
- An Android device running **Android 8.0 (API 26) or newer**
- A paired **REDMI Buds 8 Lite** for real-device testing

The project uses:

| Component | Version |
|-----------|---------|
| Gradle wrapper | 8.13 |
| Android Gradle Plugin | 8.7.0 |
| Kotlin | 2.0.21 |
| Compose BOM | 2024.10.01 |
| Compile / Target SDK | 35 |
| Min SDK | 26 |

## Project Structure

```
.
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── kotlin/com/redmi/buds/widget/
│       │   │   ├── MainActivity.kt
│       │   │   ├── WidgetConfigurationActivity.kt
│       │   │   ├── bluetooth/BudsBluetoothManager.kt
│       │   │   ├── device/AncMode.kt
│       │   │   ├── device/BatteryInfo.kt
│       │   │   ├── preferences/WidgetPreferences.kt
│       │   │   ├── protocol/XiaomiProtocol.kt
│       │   │   ├── ui/...
│       │   │   └── widget/BudsWidgetProvider.kt
│       │   └── res/...
│       └── test/kotlin/...            # JUnit protocol/device tests
├── FeasibilityReport.md               # Phase 1 protocol research
├── gradle/wrapper/                    # Gradle wrapper (committed)
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Building the APK from Any PC

The steps below work on **Windows**, **macOS** and **Linux**.

### 1. Install JDK 17

Install a JDK 17 distribution (for example Eclipse Temurin or the JDK bundled
with Android Studio) and make sure `JAVA_HOME` points to it.

```bash
# macOS / Linux example
export JAVA_HOME=/path/to/jdk-17
export PATH="$JAVA_HOME/bin:$PATH"

# Windows (PowerShell) example
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

Verify with:

```bash
java -version
```

### 2. Install the Android SDK

**Option A – Android Studio (easiest):**

1. Install Android Studio.
2. Open **Settings → Languages & Frameworks → Android SDK**.
3. On the **SDK Platforms** tab, install **Android 15 (API 35)**.
4. On the **SDK Tools** tab, install **Android SDK Build-Tools 35.0.0** and
   **Android SDK Platform-Tools**.

**Option B – Command-line tools only:**

```bash
# Example paths; adjust to your installation location
export ANDROID_HOME="$HOME/Android/Sdk"

sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
yes | sdkmanager --licenses
```

On Windows, `ANDROID_HOME` might look like `C:\Users\<you>\AppData\Local\Android\Sdk`.

### 3. Point Gradle at the SDK

Gradle finds the SDK through `ANDROID_HOME` (or `ANDROID_SDK_ROOT`). You can
also create a local `local.properties` file in the project root (this file is
git-ignored and **must not be committed**):

```properties
# macOS / Linux
sdk.dir=/home/you/Android/Sdk

# Windows (escape backslashes or use forward slashes)
sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk
```

### 4. Clone and build

```bash
git clone https://github.com/VinceSuck/redmi-buds-widget.git
cd redmi-buds-widget
```

**macOS / Linux:**

```bash
chmod +x gradlew          # only needed if execute permission was lost
./gradlew assembleDebug
```

**Windows (PowerShell / CMD):**

```bat
gradlew.bat assembleDebug
```

Gradle downloads its own distribution and dependencies on the first build, so
an internet connection is required once.

The debug APK is written to:

```
app/build/outputs/apk/debug/app-debug.apk
```

### 5. Run tests and lint (optional but recommended)

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
```

### 6. Install on a phone

Via USB debugging:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or copy `app-debug.apk` to the phone and open it from a file manager, allowing
installation from unknown sources for that file manager.

### Building a release APK (optional)

Create a signing keystore and configure signing in `app/build.gradle.kts` (or
build through Android Studio **Build → Generate Signed App Bundle / APK**). Keep
keystores and passwords out of version control — `.gitignore` already ignores
`*.jks` and `*.keystore`.

## Usage

1. Pair the REDMI Buds 8 Lite in the phone's system Bluetooth settings.
2. Open **Redmi Buds Widget** and grant the Bluetooth / nearby-devices
   permission.
3. Select the paired earbuds from the list, then tap **Connect**.
4. Allow notifications so the persistent service-status notification is shown.
5. Use the ANC / Transparency / Off buttons in the app.
6. Long-press the home screen, add the **REDMI Buds Widget** (4×2), and choose
   the device in the configuration screen.
7. Tap the widget's mode buttons to switch noise control. Tap anywhere else on
   the widget to open the app.
8. Swiping the app away leaves the foreground service connected. Stop it from
   the notification's **Disconnect** action or the app's **Background service**
   card to release the control socket.

### Widget buttons

- **ANC** – enable Active Noise Cancellation
- **Transparency** – enable Transparency mode
- **Off** – disable noise control
- **Header / battery / background** – open the app

## Widget Appearance, Blur and Sizing

| Aspect | Implementation |
|--------|----------------|
| Real blur | Android `RemoteViews` has no backdrop-blur API. One UI Home exposes an undocumented integration for third-party widgets: the root view uses `@android:id/background` with a semi-transparent color, and the provider declares Samsung's `widgetStyle="colorful"` and a real `widgetSize`. The launcher then blurs the wallpaper crop behind the widget and uses the view's alpha (`84`, warm-neutral charcoal) as the tint. |
| Fallback | On launchers without that support (including stock Android and Xiaomi HyperOS) the same root view draws a layered translucent neutral-charcoal gradient, with a top glass sheen, subtle 1dp hairline border and 24dp rounded corners. |
| Why not Miuix/Compose | Miuix's blur/glass components are Compose-based (and use platform blur APIs on API 33+). `RemoteViews` cannot host Compose UI, so the visual language is reproduced with RemoteViews-safe `LinearLayout`/`ImageView`/`TextView` and XML shape/layer-list/vector drawables instead. |
| Sizing | Default 4×2 (`minWidth=250dp`, `minHeight=130dp`, target cells 4×2), resizeable horizontally and vertically. The content is compact at 4×2 and keeps the header/controls pinned to opposite edges with a flexible spacer as height grows. |
| State and interaction | Three 52dp circular mode buttons with 11sp labels; the active mode gets a brighter blue ring/fill and full-white label. Tapping a button or its label sends the ANC command; tapping the header, battery, earbuds or background opens the app. |

## Launcher Icon

The launcher icon is the **Ocean Glass** design on a black background: subtle
monochrome charcoal glass shapes and a soft halo behind a soft-shaded white charging
case and front LED. Layers live in `assets/` and are rendered to density-specific PNGs:

- `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml` provide the adaptive
  icon (108dp canvas, case centered in the 66dp safe area).
- `drawable-*/ic_launcher_background.png` is the full-bleed black flowing background.
- `drawable-*/ic_launcher_foreground.png` is the white case on a transparent canvas.
- `drawable/ic_launcher_monochrome.xml` is the Android 13+ themed-icon silhouette.
- `mipmap-*/ic_launcher*.png` are legacy square/round fallbacks for older launchers.

`assets/ic_launcher_512.png`, `ic_launcher_round_512.png` and
`ic_launcher_square_512.png` are the full-size previews; the SVGs in `assets/` are
the editable sources.

## Bluetooth Protocol Notes

The app talks to the REDMI Buds 8 Lite over **Classic Bluetooth RFCOMM (SPP)**,
not BLE/GATT. Service UUID: `0000fd2d-0000-1000-8000-00805f9b34fb`.

Frames use the reverse-engineered Redmi Buds protocol:

```
FE DC BA | type | opcode | lengthHi lengthLo | [00 if response] | seq | payload... | EF
```

`length` counts the sequence byte plus the optional `00` response pad, so a
complete frame is always `length + 8` bytes. Types are `C4` phone request,
`04` response, `C0` earbuds request and `C7` earbuds notify.

- **Authentication** – custom Android Bluetooth SAFER+ challenge/response
  (128-bit key, 8 rounds) on `AUTH_CHALLENGE` (`0x50`) and `AUTH_CONFIRM`
  (`0x51`); both sides challenge each other before any device query is sent.
- `GET_DEVICE_INFO` (`0x02`) – firmware, VID/PID and battery TLV (`0x07`)
- `GET_DEVICE_RUN_INFO` (`0x09`) – current noise mode TLV (`0x09`), wear state
  (`0x0A`)
- `ANC` (`0x08`) – payload `02 04 mode` with mode `00` Off, `01` ANC,
  `02` Transparency
- `REPORT_STATUS` (`0x0E`) and `NOTIFY_CONFIG` (`0xF4`) – unsolicited state
  pushes; each is ACKed with a response frame using the same sequence number.

Battery bytes are ordered left, right, case; bit 7 is the charging flag, bits
0–6 are the percentage and `0xFF` means unknown. ANC commands are verified by
querying `GET_DEVICE_RUN_INFO` and checking the reported mode.

### Coexistence with the Xiaomi Earbuds app

The Xiaomi control socket can only be held by one app at a time. While the
background service is active it intentionally keeps the socket connected (even
after the app is swiped away) so battery and ANC state stay live. Stop the
service from its persistent notification or from the app to release the socket
for the official Xiaomi Earbuds app. If the service is not running, a widget
tap releases the socket a couple of seconds after the action. If another
controller currently owns the socket, connection fails with a clear message
asking you to close it and retry.

Protocol references: Gadgetbridge's `redmibuds` implementation (AGPL-3.0,
protocol reference only), [Apechi/XiaomayEarbudsWin](https://github.com/Apechi/XiaomayEarbudsWin)
(MIT; framing/auth/protocol cross-check) and [BudsLink](https://maniacx.github.io/BudsLink/redmi)
(device compatibility/testing reports). The SAFER+ implementation is ported
from the MIT-licensed XiaomayEarbudsWin implementation and checked against its
published test vectors in `XiaomiProtocolTest`.

**Hardware verification:** On REDMI Buds 8 Lite the mutual SAFER+ handshake
and the Off, ANC and Transparency commands were each confirmed by parsing the
earbuds' subsequent `GET_DEVICE_RUN_INFO` response and `REPORT_STATUS` /
`NOTIFY_CONFIG` notifications. The app tries the insecure RFCOMM socket first
because it connected immediately on Samsung/Android while the secure variant
could time out.

## Permissions

- **Android 12+**: `BLUETOOTH_CONNECT` and `BLUETOOTH_SCAN` (requested at
  runtime).
- **Android 8–11**: `BLUETOOTH`, `BLUETOOTH_ADMIN` and location permission
  (required by the platform for Bluetooth device discovery/listing).
- **Android 13+**: `POST_NOTIFICATIONS` (for the persistent background-service
  status notification), plus foreground-service permissions on Android 14+.
- **All versions**: `FOREGROUND_SERVICE` and
  `FOREGROUND_SERVICE_CONNECTED_DEVICE`.

## Troubleshooting

| Problem | Fix |
|---------|-----|
| `SDK location not found` | Set `ANDROID_HOME` or create `local.properties` with `sdk.dir=...` |
| `Failed to install the following Android SDK packages` | Run `sdkmanager "platforms;android-35" "build-tools;35.0.0"` and accept licenses |
| `./gradlew: Permission denied` | Run `chmod +x gradlew` |
| `Unsupported class file major version` | Use JDK 17 and set `JAVA_HOME` |
| Build stuck downloading Gradle | Check your network/proxy; the wrapper needs `services.gradle.org` once |
| App cannot list paired devices | Grant Bluetooth / nearby-devices permission, or pair the buds first in system settings |
| Widget shows “Tap to connect” | Tap any mode button to reconnect, or open the app / start the background service; the widget releases the control socket while idle |
| No persistent service notification | Allow notifications for the app (Android 13+); check the Background service card in the app |
| Control channel cannot be opened | Close the Xiaomi Earbuds app (or any other controller), make sure the buds are not connected to another phone, then retry |
| Authentication times out | Close apps holding the control socket, keep the buds nearby and awake, then retry |

## License / Disclaimer

This project is for educational and interoperability purposes. Protocol
research is based on community work such as Gadgetbridge (AGPL-3.0),
XiaomayEarbudsWin (MIT), BudsLink and PairFree. This project is not affiliated
with Xiaomi or Redmi.
