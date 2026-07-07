# Project Description

## Title

Apex Dash - Android and ESP32 Formula 1 Smart Dashboard

## Short Description

Apex Dash is a smart Formula 1 dashboard that combines a native Android app with an ESP32-powered OLED display. The app fetches live and cached F1 data from the Jolpica API, then sends compact BLE frames to the ESP32 so race information can be displayed on a small physical dashboard.

## Abstract

Apex Dash is designed as a compact connected dashboard for Formula 1 fans and embedded systems learners. The project includes a Kotlin-based Android application and an Arduino/C++ firmware build for ESP32. The Android app provides a modern Jetpack Compose interface for race schedules, driver standings, constructor standings, latest winner data, qualifying results, and system settings. It also handles Bluetooth permissions, BLE scanning, connection management, data refresh, and offline cache.

The ESP32 firmware receives OLED-ready JSON frames over BLE, renders the selected page on a 128x64 I2C OLED display, and stores the most recent page data locally. This creates a smooth app-to-device workflow where the phone handles internet data and the ESP32 focuses on fast, reliable display output.

## Problem Statement

Formula 1 data is usually consumed through websites or mobile apps, but those interfaces are not designed for a dedicated hardware display. This project solves that by creating a small physical dashboard that can sit on a desk and show selected F1 information directly from a connected Android app.

## Objectives

- Build a native Android app for Formula 1 data visualization.
- Use a clean racing-inspired interface suitable for phones and tablets.
- Fetch current-season data from a public F1 API.
- Add local caching so the app remains useful without fresh network data.
- Connect Android to ESP32 using Bluetooth Low Energy.
- Display selected F1 pages on a 128x64 OLED module.
- Keep the hardware protocol compact and easy to extend.

## Technologies Used

| Area | Technology |
| --- | --- |
| Android app | Kotlin, Jetpack Compose, Material 3 |
| Data source | Jolpica F1 API |
| Embedded firmware | Arduino/C++ |
| Hardware | ESP32, 128x64 I2C OLED |
| Display library | U8g2 |
| JSON handling | ArduinoJson and Android JSON APIs |
| Communication | Bluetooth Low Energy |

## Key Modules

### Android App

The Android app is located in:

```text
ApexDashAndroid/
```

It includes:

- Home dashboard
- Standings and F1 data pages
- Garage screen for BLE control
- Settings screen
- Jolpica API repository
- BLE manager
- Compact OLED frame builder

### ESP32 Firmware

The firmware is located in:

```text
F1SmartDashboard_Arduino/
```

It includes:

- BLE advertising as `apexdash`
- BLE write characteristic for incoming frames
- BLE status characteristic for acknowledgements
- OLED rendering using U8g2
- Cached page storage using ESP32 preferences
- Page rotation support

## App Screenshot Flow

The app screenshots should be presented in this order:

1. `images/SS1.jpg` - Main dashboard
2. `images/SS2.jpg` - F1 data and standings
3. `images/SS3.jpg` - ESP32 Garage and BLE control
4. `images/SS4.jpg` - App settings

## Device Image Flow

The device images should be presented in this order:

1. `images/1.webp` - ESP32 and OLED hardware
2. `images/2.webp` - OLED ready screen and BLE advertising
3. `images/3.webp` - OLED showing live F1 winner data

## Final Outcome

The final system works as a complete app-plus-hardware dashboard. The Android app gives users a clean interface for exploring F1 data, while the ESP32 turns selected pages into a physical OLED display experience. The project is suitable for GitHub, portfolio showcases, embedded systems demonstrations, IoT coursework, and hackathon presentations.
