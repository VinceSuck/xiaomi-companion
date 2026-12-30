# Xiaomi Companion architecture & Bluetooth protocol

Extracted from the README so the protocol notes have one home. The code in
`protocol/XiaomiProtocol.kt` is the ground truth; this page explains it.

## Architecture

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

    G[("Xiaomi / REDMI earbuds<br/>Classic Bluetooth SPP")]

    A --> D
    B --> C
    C -->|"ANC commands"| D
    F <--> D
    D --> E
    E <-->|"RFCOMM · UUID 0000fd2d"| G
```

- The protocol layer (`XiaomiProtocol.kt`) is pure Kotlin with no Android
  dependencies, so it is unit-tested without a device.
- `BudsBluetoothManager` owns the RFCOMM socket and serializes requests and
  responses. Package: `io.github.vincesuck.xiaomicompanion.bluetooth`.
- `BudsConnectionService` keeps the control channel alive in the background
  and can be stopped from its notification or from the app.
- The widget is pure `RemoteViews` (no Compose), because Android widgets
  cannot host Compose UI. Its visuals use XML shapes, layer-lists and vector
  drawables.

## Permissions

| Permission | Why |
|---|---|
| `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN` (Android 12+) | Connect to and identify bonded earbuds; requested at runtime |
| `BLUETOOTH`, `BLUETOOTH_ADMIN`, location (Android 8–11) | Platform requirements for Bluetooth device discovery/listing |
| `POST_NOTIFICATIONS` (Android 13+) | Persistent background-service status notification |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Keep the connection service alive (Android 14+ connected-device type) |

## Bluetooth protocol

The app talks to Xiaomi / REDMI earbuds over **Classic Bluetooth RFCOMM (SPP)**,
not BLE/GATT. Service UUID: `0000fd2d-0000-1000-8000-00805f9b34fb`.

Frames use the reverse-engineered Redmi Buds protocol:

```text
FE DC BA | type | opcode | lengthHi lengthLo | [00 if response] | seq | payload... | EF
```

`length` counts the sequence byte plus the optional `00` response pad, so a
complete frame is always `length + 8` bytes. Types are `C4` phone request,
`04` response, `C0` earbuds request and `C7` earbuds notify.

- **Authentication** — custom Android Bluetooth SAFER+ challenge/response
  (128-bit key, 8 rounds) on `AUTH_CHALLENGE` (`0x50`) and `AUTH_CONFIRM`
  (`0x51`); both sides challenge each other before any device query is sent.
- **`GET_DEVICE_INFO` (`0x02`)** — firmware, VID/PID and battery TLV (`0x07`)
- **`GET_DEVICE_RUN_INFO` (`0x09`)** — current noise mode TLV (`0x09`), wear state (`0x0A`)
- **`ANC` (`0x08`)** — payload `02 04 mode` with mode `00` Off, `01` ANC,
  `02` Transparency; subcommand `02 06 value` controls in-ear detection
- **`GET_CONFIG` (`0xF3`)** and **`SET_CONFIG` (`0xF2`)** — read/write config
  values such as equalizer preset (`0x07`), gestures (`0x02`), dual connection
  (`0x04`), auto answer (`0x03`) and adaptive sound/ANC (`0x29`, `0x25`, `0x3B`)
- **`REPORT_STATUS` (`0x0E`)** and **`NOTIFY_CONFIG` (`0xF4`)** — unsolicited
  state pushes; each is ACKed with a response frame using the same sequence number.

Battery bytes are ordered left, right, case; bit 7 is the charging flag,
bits 0–6 are the percentage and `0xFF` means unknown. ANC commands are
verified by querying `GET_DEVICE_RUN_INFO` and checking the reported mode.

## Coexistence with the Xiaomi Earbuds app

The Xiaomi control socket can only be held by one app at a time. While the
background service is active it intentionally keeps the socket connected (even
after the app is swiped away) so battery and ANC state stay live. Stop the
service from its persistent notification or from the app to release the socket
for the official Xiaomi Earbuds app. If the service is not running, a widget
tap releases the socket a couple of seconds after the action. If another
controller currently owns the socket, connection fails with a clear message
asking you to close it and retry.

## Widget appearance notes

| Aspect | Implementation |
|---|---|
| **Real blur** | Android `RemoteViews` has no backdrop-blur API. One UI Home exposes an undocumented integration for third-party widgets: the root view uses `@android:id/background` with a semi-transparent color, and the provider declares Samsung's `widgetStyle="colorful"` and a real `widgetSize`. The launcher blurs the wallpaper crop behind the widget and uses the view's alpha (`84`, warm-neutral charcoal) as the tint. |
| **Fallback** | On launchers without that support (including stock Android and Xiaomi HyperOS) the same root view draws a layered translucent neutral-charcoal gradient, with a top glass sheen, subtle 1dp hairline border and 24dp rounded corners. |
| **Why not Miuix/Compose** | Miuix's blur/glass components are Compose-based (and use platform blur APIs on API 33+). `RemoteViews` cannot host Compose UI, so the visual language is reproduced with RemoteViews-safe `LinearLayout` / `ImageView` / `TextView` and XML shape, layer-list and vector drawables instead. |
| **Sizing** | Resizable home-screen widget (`minWidth=250dp`, `minHeight=130dp`) that works across grid sizes. The header and controls stay pinned to opposite edges with a flexible spacer as the widget grows. |
| **State and interaction** | Three 52dp circular mode buttons with 11sp labels; the active mode gets a brighter blue ring/fill and full-white label. Tapping a button or its label sends the ANC command; tapping the header, battery, earbuds or background opens the app. |

**Launcher icon:** minimalist black-and-white design — full-black background,
white charging-case silhouette, seam and LED cutouts. Adaptive icon in
`mipmap-anydpi/ic_launcher*.xml`, foreground/background in `drawable-*/`,
monochrome layer in `drawable/ic_launcher_monochrome.xml`, editable sources
under `assets/`.
