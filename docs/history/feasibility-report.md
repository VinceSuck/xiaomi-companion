# REDMI Buds 8 Lite - Technical Feasibility Report

> **Note:** This was the initial feasibility research. The framing, SAFER+
> authentication and opcodes below have since been corrected against the
> community implementations; see `docs/PROTOCOL.md`
> (archived from the README) and `XiaomiProtocol.kt` for the protocol actually implemented.

## 1. Communication Protocol

### Transport Layer
- **Classic Bluetooth RFCOMM (SPP)**, NOT BLE
- Service UUID: `0000FD2D-0000-1000-8000-00805F9B34FB`
- The official app also probes plain SPP UUID `00001101-0000-1000-8000-008584d01810`

### Authentication
- Custom SAFER+ challenge/response handshake required
- Must send authentication challenge before any other commands
- Implemented in Gadgetbridge and XiaomayEarbudsWin

### Frame Format
All frames follow: `FE DC BA` (header) + flags + opcode + payload + `EF` (footer)
- Flags: bit 7 = command, bit 6 = wants answer, low 4 bits = app ID
- Payload: sequence number + data
- Status byte in responses: 0 = success

## 2. Discoverable Features

### ✅ Battery Information
- **Left earbud battery**: Yes
- **Right earbud battery**: Yes  
- **Charging case battery**: Yes
- Source: GET_DEVICE_RUN_INFO response, TLV index 0x07 (3 bytes)
- Format: each byte = `level & 0x7f`, 0x80 = charging, 0xff = unknown

### ✅ Noise Control Modes
- ** ANC mode**: Yes
- **Transparency mode**: Yes
- **Off mode**: Yes
- Command: SET_TARGET_INFO (0x08), type 4
  - `02 04 00` = off
  - `02 04 01` = noise cancellation
  - `02 04 02` = transparency

### ✅ Device Information
- **Firmware version**: Likely available via GET_TARGET_INFO
- **Connection status**: Yes
- **Device name**: Yes

### ⚠️ Noise Level Adjustment
- May be available via SET_DEVICE_CONFIG (0xF2), config ID 11
- Second byte = noise level (0=balanced, 1=light, 2=deep, 4=wind)
- Transparency level (0=regular, 1=enhance voice, 2=enhance ambient, 3=enhance voice+)
- **NOT YET VERIFIED on REDMI Buds 8 Lite** - may not support granular levels

### ⚠️ Automatic Noise Cancellation
- Config ID 37, one byte: 00 off, 01 on
- **NOT YET VERIFIED on REDMI Buds 8 Lite**

### ⚠️ Equalizer / Sound Effects
- May be available but not verified for REDMI Buds 8 Lite
- PairFree has equalizer preset support for Redmi Buds series

### ⚠️ Gesture Controls
- Available on Redmi Buds series but **NOT YET VERIFIED** on REDMI Buds 8 Lite

### ⚠️ In-Ear Detection
- Available on Redmi Buds series but **NOT YET VERIFIED** on REDMI Buds 8 Lite

### ⚠️ Find My Earbuds
- Available on Redmi Buds series but **NOT YET VERIFIED** on REDMI Buds 8 Lite

### ⚠️ Virtual Surround/Spatial Audio
- Config ID 36, one byte 0 or 1
- **NOT YET VERIFIED** on REDMI Buds 8 Lite

## 3. Technical Implementation Approach

### Bluetooth Connection
- Use Android's `BluetoothSocket` via RFCOMM
- Connect to UUID `0000FD2D-0000-1000-8000-00805F9B34FB`
- Must perform authentication handshake first

### Communication Flow
1. **Connect** via RFCOMM socket
2. **Authenticate** - send challenge, receive response
3. **GET_TARGET_INFO** - discover device info
4. **GET_DEVICE_RUN_INFO** - get battery and noise state
5. **SET_TARGET_INFO** - switch ANC modes
6. **GET_DEVICE_CONFIG** / **SET_DEVICE_CONFIG** - optional config changes

### Battery Retrieval
```kotlin
// TLV index 0x07, 3 bytes: left, right, case
// Each byte: level & 0x7f, 0x80 = charging, 0xff = unknown
```

### ANC Mode Switching
```kotlin
// SET_TARGET_INFO with type 4
// Mode 0 = off, 1 = ANC, 2 = transparency
val frame = buildXiaomiFrame(
    flags = 0x80 or 0x40,  // command + wants answer
    opcode = 0x08,
    payload = sequenceNumber.toByte() + 0x04.toByte() + modeByte
)
```

## 4. Risks and Limitations

### Unknowns
- **Authentication challenge/response** exact implementation may vary between firmware versions
- **Battery charging status** interpretation (0x80 meaning)
- **Firmware version** specifics for REDMI Buds 8 Lite
- Some features may be disabled by firmware version

### Confirmed Working (from community)
- Basic battery retrieval
- ANC/Transparency/Off switching
- Device info retrieval

### Requires Testing on Actual Device
- Exact authentication protocol
- Noise level granularity
- Auto noise cancellation
- Equalizer support
- Gesture controls

## 5. Recommended Implementation Priority

1. **Core connectivity** - RFCOMM connection with authentication
2. **Battery display** - Left/Right/Case battery levels
3. **ANC mode switching** - Single tap ANC/Transparency/Off
4. **Widget UI** - 4×2 One UI compatible widget
5. **Additional features** - Equalizer, gesture controls, in-ear detection (if time permits)

## 6. Dependencies and Libraries

### Existing Open Source Implementations
- **Gadgetbridge** (AGPL) - RedmiBudsProtocol.java - Reference implementation
- **XiaomayEarbudsWin** - Windows desktop controller, protocol notes
- **PairFree** - Android app with full Xiaomi protocol implementation

### Android APIs Needed
- `BluetoothDevice.createRfcommSocketToServiceRecord(UUID)`
- `BluetoothAdapter.getRemoteDevice(MAC address)`
- Standard Bluetooth permissions
- No special system permissions needed (unlike some device implementations)

## 7. Feasibility Conclusion

**HIGHLY FEASIBLE** to build a functional widget and control app for REDMI Buds 8 Lite.

All core features (battery, ANC switching) are confirmed working via reverse-engineered protocol. The main authentication handshake is the only non-trivial part, but it's already implemented in Gadgetbridge and XiaomayEarbudsWin, so we can adapt those implementations.

The widget design (4×2 One UI style) is aesthetically feasible. The main challenge is implementing the Bluetooth protocol correctly while maintaining battery efficiency and connection stability.

**No fundamental barriers exist** - this is a realistic implementation project.