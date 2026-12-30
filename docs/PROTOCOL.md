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
| **Sizing** | Size-aware RemoteViews: the 4x2 layout (`widget_layout`, header pinned top, controls pinned bottom via a weighted spacer), a 2x2 square layout (`widget_layout_2x2`: header + battery, centered case icon, bottom buttons) and a 2x1 wide/short layout (`widget_layout_2x1`: icon + battery + connection-status dot on top, icon-only mode buttons below). `BudsWidgetProvider` picks the bucket from the launcher options (`WidgetLayouts.forSize`) and re-renders on resize; minimum resize 150x80dp, default picker size stays 4x2. All layouts share view IDs and the glass background/blur behaviour. |
| **State and interaction** | Three 52dp circular mode buttons with 11sp labels; the active mode gets a brighter blue ring/fill and full-white label. Tapping a button or its label sends the ANC command; tapping the header, battery, earbuds or background opens the app. |

**Launcher icon:** minimalist black-and-white design — full-black background,
white charging-case silhouette, seam and LED cutouts. Adaptive icon in
`mipmap-anydpi/ic_launcher*.xml`, foreground/background in `drawable-*/`,
monochrome layer in `drawable/ic_launcher_monochrome.xml`, editable sources
under `assets/`.

## Research findings from other projects (Dec 2026)

Cross-checked against Gadgetbridge (hardware-tested device pages), the
official Xiaomi Earbuds app decompilation research in PairFree, the
hardware-verified Komimi (Redmi Buds 6 Lite) and redmi-buds-linux
(6 Play / 6 Lite) protocol notes, XiaomayEarbudsWin, and BudsLink:

- **No-ANC models:** official Xiaomi FAQs state REDMI Buds 4 Active,
  6 Active and 8 Active have no ANC hardware (ENC for calls only).
  Their profiles now set `anc = false`, and the app hides the noise
  control selector for them. (This was the root cause of the original
  "Buds 4 Active ANC modes don't work" report.)
- **Per-model EQ presets:** preset 0 = Balanced on most models, but the
  Buds 8 family uses 21. REDMI Buds 6 Lite offers 0/1/5/6/10 only;
  6 Play/6 Active offer 0/1/5/6/7. Preset lists now live in the device
  profile (`EqPresets`).
- **Custom 10-band EQ (config 0x37):** report layout and write/reset
  encodings implemented (frequency u16 BE + signed gain byte per band).
  Verified by Gadgetbridge on 6 Lite / 8 Active; ignored by 6 Play
  firmware, so it stays off there.
- **Find my earbuds (config 0x09 `[state, side]`), low latency (0x2F),
  long-press noise cycle (0x0A bitmasks), in-case/worn bitmap (0x0C),
  serial number (0x27):** implemented from the app-code/hardware
  findings above; in-case bits are also pushed via NOTIFY_CONFIG.
- **Gesture actions 7 (game mode) and 9 (take photo)** are accepted by
  the firmware (9 verified on 6 Play hardware); added to the pickers.
- **Transport probe list:** the official app tries the FD2D UUID, then
  standard SPP, then the XiaoAI UUID. All three are now tried.
- **Not implemented (researched, deferred):** BLE/GATT transport
  (service AF00 — unverified by everyone so far), spatial audio /
  head tracking (config 0x1D bits), voice detection
  (SET_TARGET_INFO type 2 — no hardware verification found),
  adaptive volume (0x48), virtual surround (0x24), ear-tip fit test,
  personal spatial audio measurement, recording/translation, and all
  OTA/reboot/log opcodes (never sent by design).

New device profiles added from these sources: REDMI Buds 3 / 3 Lite /
4 / 4 Lite / 4 Pro / 5 Pro Gaming / 6 Pro / 8, Xiaomi Buds
3 / 3 Pro / 3T Pro / 4 / 4 Pro / 5 / 5 Pro / 6 / 6 Pro,
Xiaomi OpenWear Stereo, POCO Buds Pro, POCO Pods. Rows marked
"inferred" in PairFree's research were only used where corroborated
by Gadgetbridge, hardware captures, or official specs.
