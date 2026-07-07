# Apex Dash Setup and Workflow

This document explains the complete workflow for running the Apex Dash project from hardware setup to Android app usage.

## 1. Prepare the Hardware

Required parts:

- ESP32 development board
- 128x64 I2C OLED display
- USB cable
- Jumper wires, if the OLED is not directly soldered
- Android phone with Bluetooth Low Energy support

Default wiring:

| OLED Pin | ESP32 Pin |
| --- | --- |
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO 21 |
| SCL | GPIO 22 |

The firmware is configured for SH1106 OLED modules by default. If your OLED uses SSD1306, set `USE_SH1106` to `0` in the Arduino sketch.

## 2. Upload the ESP32 Firmware

1. Open Arduino IDE.
2. Install the ESP32 board package.
3. Install the required libraries:
   - U8g2 by oliver
   - ArduinoJson by Benoit Blanchon, version 7
4. Open `F1SmartDashboard_Arduino/F1SmartDashboard_Arduino.ino`.
5. Select `ESP32 Dev Module`.
6. Select the correct COM port.
7. Upload the sketch.
8. After upload, the OLED should show the ApexDash startup screen.

Expected boot message:

```text
APEXDASH READY
BLE ADVERTISING...
```

## 3. Install or Build the Android App

Option A: Install the included APK.

```text
ApexDash.apk
```

Option B: Build from source.

```powershell
cd ApexDashAndroid
.\gradlew.bat :app:assembleDebug
```

The generated debug APK will be available at:

```text
ApexDashAndroid/app/build/outputs/apk/debug/app-debug.apk
```

## 4. Connect the App to the ESP32

1. Power on the ESP32.
2. Open Apex Dash on Android.
3. Allow Bluetooth permissions when prompted.
4. Open the Garage tab.
5. Tap `Find & Connect ApexDash`.
6. Wait for the app status to show the OLED link is ready.

The app scans for a BLE device named:

```text
apexdash
```

## 5. Send F1 Pages to the OLED

After connection, you can send OLED pages from the app.

Supported page types:

| App Page | OLED Command |
| --- | --- |
| Next Grand Prix | `next_race` |
| Driver standings | `driver_standings` |
| Constructor standings | `constructor_standings` |
| Latest winner | `latest_winner` |
| Race calendar | `race_calendar` |
| Qualifying | `qualifying_result` |

The Android app converts each page into a compact JSON frame and writes it to the ESP32 BLE characteristic. The ESP32 renders that frame on the OLED and stores the latest page data in local preferences.

## 6. Recommended Demo Flow

Use this flow when recording a demo video or publishing the project:

1. Show the hardware powered off.
2. Connect the ESP32 over USB.
3. Show the OLED booting into `APEXDASH READY`.
4. Open the Android app.
5. Show the main dashboard screen.
6. Open Garage and connect to `apexdash`.
7. Open Standings and tap `Show on OLED`.
8. Show the OLED updating with F1 data.
9. Switch between pages such as latest winner, drivers, constructors, and next race.
10. End with both the app and device visible together.

## 7. Troubleshooting

| Problem | Fix |
| --- | --- |
| OLED is blank | Check VCC, GND, SDA, SCL wiring and try OLED address `0x3D`. |
| Display text appears wrong | Confirm whether your OLED is SH1106 or SSD1306. |
| App cannot find device | Make sure the ESP32 is powered and advertising as `apexdash`. |
| Bluetooth permission error | Allow Bluetooth permissions in Android app settings. |
| No F1 data loads | Check internet connection. Cached data is used if available. |
| OLED does not update | Reconnect from Garage and send the page again. |
