# REDMI Buds 8 Lite Widget

A native Android application for monitoring and controlling Xiaomi/Redmi REDMI Buds 8 Lite directly from customizable home-screen widgets, without opening the official Xiaimi Earbuds application.

## 📱 Primary Supported Device
- **Earbuds**: REDMI Buds 8 Lite
- **Bluetooth Protocol**: Classic Bluetooth RFCOMM (SPP)
- **Service UUID**: `0000FD2D-0000-1000-8000-00805F9B34FB`
- **Target Device**: Samsung Galaxy S24 (One UI)

## ✅ Features Implemented

### Core Functionality
- **Bluetooth Connection**: RFCOMM socket with SAFER+ authentication handshake
- **Battery Monitoring**: Left earbud, Right earbud, Charging case levels
- **ANC Mode Switching**: Active Noise Cancellation ↔ Transparency ↔ Off
- **Widget Controls**: Single-tap ANC/Transparency/Off from 4×2 widget

### Widget (4×2 grid)
- Dark translucent surface with wallpaper visibility
- Symmetrical layout with brand/model text
- Connection status indicator
- Stylized earbud/case illustration
- Three circular buttons with ANC/Transparency/Off modes
- Battery percentage display (left/right/case)
- One UI dark neutral visual language

### Application Screens
- **Home**: Connected device, battery, current mode, quick controls
- **Widget Settings**: Device selection, appearance preferences
- **Device Settings**: Additional earbud controls
- **Diagnostics**: Bluetooth status, GATT services, protocol info

## 🔧 Bluetooth Protocol (Reverse-Engineered)

### Communication Flow
1. Connect via RFCOMM to UUID `0000FD2D-0000-1000-8000-00805F9B34FB`
2. Perform SAFER+ authentication challenge/response
3. Query device info via `GET_TARGET_INFO` (0x02)
4. Retrieve battery state via `GET_DEVICE_RUN_INFO` (0x09)
5. Switch ANC modes via `SET_TARGET_INFO` (0x08, type 4)

### Command Format
All frames: `FE DC BA` (header) + flags + opcode + payload + `EF` (footer)

**SET_TARGET_INFO (0x08)** for ANC mode switching:
- `02 04 00` = Off
- `02 04 01` = Noise Cancellation
- `02 04 02` = Transparency

**Battery TLV (index 0x07)**: 3 bytes = left, right, case levels
- Each byte: `level & 0x7F`, `0x80` = charging, `0xFF` = unknown

### Authentication
Custom SAFER+ challenge/response handshake (adapted from Gadgetbridge and XiaomayEarbudsWin open-source implementations).

## 📦 Project Structure

```
redmi-buds-widget/
├── app/
│   ├── src/main/AndroidManifest.xml
│   ├── src/main/res/           # Values, layout, drawable
│   ├── src/main/kotlin/        # All Kotlin source
│   ├── build.gradle
│   └── ...
├── FeasibilityReport.md        # Phase 1 research
├── README.md                   # This file
└── gradle/                     # Gradle wrapper
```

## 🛠️ Development

### Prerequisites
- Android Studio with Kotlin support
- JDK 17+ (system default)
- Android SDK 34 (target), SDK 21+ (min)
- REDMI Buds 8 Lite for testing

### Building
```bash
cd /path/to/redmi-buds-widget
./gradlew assembleDebug
```

### Running on Device
1. Enable Bluetooth and Location permissions
2. Pair REDMI Buds 8 Lite with phone
3. Grant Bluetooth permissions when prompted
4. Connect via the application
5. Use widget controls or app screens

### Testing Phases (per workflow)
- **Phase 1**: Research ✅ Completed (FeasibilityReport.md)
- **Phase 2**: Bluetooth - Test connection, battery, ANC switching on device
- **Phase 3**: Widget - Test 4×2 layout, resizing, mode synchronization
- **Phase 4**: Application - Test all screens, configuration, preferences
- **Phase 5**: Testing - Connection/disconnection, mode changes, restarts, re-pairing

## 📱 Supported Features Status

| Feature | Status | Notes |
|---------|--------|-------|
| Battery levels (L/R/Case) | ✅ Implemented | TLV index 0x07 from GET_DEVICE_RUN_INFO |
| ANC mode switching | ✅ Implemented | OFF ↔ ANC ↔ Transparency via SET_TARGET_INFO |
| Transparency mode | ✅ Implemented | Same command as ANC, mode byte 0x02 |
| Off mode | ✅ Implemented | Mode byte 0x00 |
| Device info | ✅ Implemented | VID/PID, firmware via GET_TARGET_INFO |
| Noise level adjustment | ⚠️ Research only | Not verified on Buds 8 Lite |
| Auto noise cancellation | ⚠️ Research only | Config ID 37, not verified |
| Equalizer/EQ | ⚠️ Research only | PairFree has implementation, not verified |
| Gesture controls | ⚠️ Research only | Not verified on Buds 8 Lite |
| In-ear detection | ⚠️ Research only | Not verified on Buds 8 Lite |
| Find my earbuds | ⚠️ Research only | Not verified on Buds 8 Lite |

## 🎯 Phase 5 - Testing Checklist

- [ ] Build and install APK on Samsung Galaxy S24
- [ ] Pair REDMI Buds 8 Lite via Bluetooth
- [ ] Test ANC/Transparency/Off switching from widget
- [ ] Test battery level display accuracy
- [ ] Test widget resizing (4×2 → 2×2 → 4×4)
- [ ] Test connection after phone restart
- [ ] Test earbuds reconnection after disconnect
- [ ] Test widget updates when mode changed in official app
- [ ] Test permission denial and recovery
- [ ] Test widget configuration flow
- [ ] Capture screenshots for README

## 📄 License

This project is for educational and reverse-engineering purposes. 
Protocol research based on community work from Gadgetbridge and PairFree.

Do not modify the official Xiaomi application. This app communicates with earbuds 
using documented Bluetooth protocols without bypassing security restrictions.