# Apex Dash - F1 Smart Dashboard

![Platform](https://img.shields.io/badge/platform-Android%20%2B%20ESP32-red)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-111111)
![Hardware](https://img.shields.io/badge/hardware-ESP32%20OLED-00bcd4)
![Protocol](https://img.shields.io/badge/protocol-BLE%20UART-3b82f6)

Apex Dash is a Formula 1 smart dashboard ecosystem that connects a native Android companion app with an ESP32-powered 128x64 OLED display. The Android app fetches live F1 data from the Jolpica API, presents it in a racing-inspired dashboard, and pushes compact display frames to the ESP32 over Bluetooth Low Energy.

The result is a portable mini F1 information display that can show the next race, standings, constructors, calendar, qualifying data, and latest winner directly on the OLED.

---

## Project Poster

![Apex Dash Poster](images/poster.png)

---

## Project Preview

### App Screenshots

The app screenshots are shown in the exact workflow order: dashboard, data view, hardware control, and settings.

<table>
  <tr>
    <td align="center"><b>1. Dashboard</b></td>
    <td align="center"><b>2. Standings / Data</b></td>
  </tr>
  <tr>
    <td><img src="images/SS1.jpg" alt="Apex Dash home dashboard screen" width="360"></td>
    <td><img src="images/SS2.jpg" alt="Apex Dash standings and next race screen" width="360"></td>
  </tr>
  <tr>
    <td align="center"><b>3. Garage / BLE Control</b></td>
    <td align="center"><b>4. Settings</b></td>
  </tr>
  <tr>
    <td><img src="images/SS3.jpg" alt="Apex Dash ESP32 OLED control screen" width="360"></td>
    <td><img src="images/SS4.jpg" alt="Apex Dash settings screen" width="360"></td>
  </tr>
</table>

---

### Device Flow

The device images follow the build and usage flow: hardware assembly, boot/advertising, then live OLED data.

<table>
  <tr>
    <td align="center"><b>1. ESP32 + OLED Hardware</b></td>
    <td align="center"><b>2. BLE Advertising State</b></td>
    <td align="center"><b>3. Live F1 Data on OLED</b></td>
  </tr>
  <tr>
    <td><img src="images/1.webp" alt="ESP32 connected with OLED display module" width="300"></td>
    <td><img src="images/2.webp" alt="ApexDash OLED ready and BLE advertising" width="300"></td>
    <td><img src="images/3.webp" alt="ApexDash OLED showing latest F1 winner data" width="300"></td>
  </tr>
</table>

---

### System Flowchart

![System Flowchart](images/flowchart.png)

---

## What It Does

- Shows a polished Formula 1 dashboard on Android.
- Fetches race data, driver standings, constructor standings, qualifying data, calendar data, and latest winner information from Jolpica.
- Saves cached F1 data so the app can still open with useful information when offline.
- Scans for the ESP32 BLE device named `apexdash`.
- Sends compact OLED-ready JSON frames from the app to the ESP32.
- Displays received F1 data on a 128x64 OLED screen.
- Keeps the ESP32 firmware focused on BLE display rendering, page caching, and OLED output.

## System Architecture

```text
Jolpica F1 API
      |
      v
Android App - Kotlin + Jetpack Compose
      |
      | BLE compact JSON frame
      v
ESP32 Firmware - Arduino/C++
      |
      v
128x64 I2C OLED Display
```

## Repository Structure

```text
F1SmartDashboard/
|-- ApexDashAndroid/              # Native Android app
|-- F1SmartDashboard_Arduino/     # ESP32 OLED firmware
|-- docs/                         # Publishing and setup documents
|-- ApexDash.apk                  # Ready-to-install Android APK
`-- images/
    |-- poster.png                # Project poster
    |-- flowchart.png             # System flowchart
    |-- SS1.jpg                   # App screenshot 1
    |-- SS2.jpg                   # App screenshot 2
    |-- SS3.jpg                   # App screenshot 3
    |-- SS4.jpg                   # App screenshot 4
    |-- 1.webp                    # Device image 1
    |-- 2.webp                    # Device image 2
    `-- 3.webp                    # Device image 3
```

## Core Features

| Feature | Description |
| --- | --- |
| F1 companion app | Native Android experience built with Kotlin and Jetpack Compose. |
| Live racing data | Pulls current-season F1 data from the Jolpica API. |
| Offline cache | Stores the last successful API responses for faster startup and offline fallback. |
| BLE OLED control | Connects to the ESP32 device named `apexdash` and sends display commands. |
| OLED page system | Supports next race, drivers, constructors, latest winner, calendar, and qualifying pages. |
| Compact payloads | Reduces data into small UTF-8 JSON frames suitable for BLE transfer. |
| Configurable refresh | App refresh interval can be set to 5, 15, 30, or 60 minutes. |

## Hardware Used

- ESP32 development board
- 128x64 I2C OLED display, SH1106 by default
- USB cable for flashing and power
- Android phone with Bluetooth Low Energy support

Default OLED pins in the firmware:

| OLED Pin | ESP32 Pin |
| --- | --- |
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO 21 |
| SCL | GPIO 22 |

## BLE Contract

```text
Device name: apexdash
Service:     6E400001-B5A3-F393-E0A9-E50E24DCCA9E
Write:       6E400002-B5A3-F393-E0A9-E50E24DCCA9E
Status:      6E400003-B5A3-F393-E0A9-E50E24DCCA9E
```

Example OLED frame:

```json
{
  "p": "drivers",
  "t": "DRIVERS",
  "s": "CURRENT SEASON",
  "r": [
    ["P1 NOR", "100"],
    ["P2 PIA", "92"]
  ]
}
```

## Step-by-Step Workflow

1. Wire the ESP32 to the OLED display.
2. Install the Arduino libraries listed in the firmware documentation.
3. Upload `F1SmartDashboard_Arduino/F1SmartDashboard_Arduino.ino` to the ESP32.
4. Power the ESP32 and confirm the OLED shows `APEXDASH READY`.
5. Install `ApexDash.apk` on an Android device, or build the app from source.
6. Open the app and allow Bluetooth permissions.
7. Go to Garage and tap `Find & Connect ApexDash`.
8. Open Standings or Garage and send a page to the OLED.
9. The OLED displays the selected F1 page and keeps cached data available.

Full instructions are available in [docs/SETUP_AND_WORKFLOW.md](docs/SETUP_AND_WORKFLOW.md).

## Build the Android App

Open `ApexDashAndroid` in Android Studio, let Gradle sync, and run the `app` configuration.

Terminal build:

```powershell
cd ApexDashAndroid
.\gradlew.bat :app:assembleDebug
```

Generated APK:

```text
ApexDashAndroid/app/build/outputs/apk/debug/app-debug.apk
```

This repository also includes a ready APK at:

```text
ApexDash.apk
```

## Upload the ESP32 Firmware

Open the Arduino sketch:

```text
F1SmartDashboard_Arduino/F1SmartDashboard_Arduino.ino
```

Required libraries:

- U8g2 by oliver
- ArduinoJson by Benoit Blanchon, version 7
- ESP32 board package

Recommended board:

```text
ESP32 Dev Module
```

More details are available in [docs/HARDWARE_UPLOAD.md](docs/HARDWARE_UPLOAD.md).

## Documentation

- [Project Description](docs/PROJECT_DESCRIPTION.md)
- [Setup and Workflow](docs/SETUP_AND_WORKFLOW.md)
- [Hardware Upload Guide](docs/HARDWARE_UPLOAD.md)
- [BLE Protocol](docs/BLE_PROTOCOL.md)
- [Publishing Checklist](docs/PUBLISHING_CHECKLIST.md)

## Credits

Built as a complete Android + ESP32 Formula 1 dashboard project using Kotlin, Jetpack Compose, Arduino/C++, BLE, and the Jolpica F1 API.
