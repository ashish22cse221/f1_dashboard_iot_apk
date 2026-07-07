# ESP32 Hardware Upload Guide

This guide covers the ESP32 firmware side of Apex Dash.

## Firmware Location

```text
F1SmartDashboard_Arduino/F1SmartDashboard_Arduino.ino
```

Keep `partitions.csv` in the same folder as the sketch.

## Required Arduino Setup

Install:

- Arduino IDE
- ESP32 board package
- U8g2 by oliver
- ArduinoJson by Benoit Blanchon, version 7

Recommended board selection:

```text
ESP32 Dev Module
```

## OLED Configuration

The firmware starts with these display settings:

```cpp
#define USE_SH1106 1
#define OLED_ADDRESS 0x3C
#define OLED_SDA 21
#define OLED_SCL 22
```

Change only what matches your display:

- Set `USE_SH1106` to `0` for SSD1306 displays.
- Try `OLED_ADDRESS 0x3D` if the screen stays blank.
- Change SDA/SCL only if your wiring uses different pins.

## Upload Steps

1. Connect the ESP32 with USB.
2. Open the sketch in Arduino IDE.
3. Select the ESP32 board.
4. Select the correct COM port.
5. Click Upload.
6. Open Serial Monitor at `115200` baud.
7. Confirm BLE advertising has started.

Expected serial output:

```text
BLE: advertising as 'apexdash'.
Setup complete. BLE advertising as 'apexdash'.
```

Expected OLED output:

```text
APEXDASH READY
BLE ADVERTISING...
```

## Runtime Behavior

The ESP32:

- Advertises as `apexdash`.
- Waits for the Android app to connect over BLE.
- Receives compact JSON frames from the Android app.
- Renders page title, subtitle, and rows on the OLED.
- Saves page data in ESP32 preferences.
- Shows cached data when available.
- Restarts BLE advertising after disconnect.

## Display Pages

The firmware supports these page codes:

```text
winner
podium
next
drivers
teams
calendar
qualifying
history
```

The Android app usually sends complete compact frames, so the ESP32 does not need to fetch F1 data itself.
