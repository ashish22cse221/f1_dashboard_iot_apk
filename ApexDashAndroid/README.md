# Apex Dash Android

Native Android controller and F1 companion for the `apexdash` ESP32 OLED.

## Included

- Responsive Jetpack Compose UI for phones and tablets
- Animated landing dashboard inspired by the supplied racing UI references
- Jolpica next race, calendar, driver standings, constructor standings,
  latest podium, winner, and qualifying data
- 1080 × 1920 Instagram Story podium export with share-sheet support
- Current-season podium history with per-race story exports
- Full-screen launch video on every fresh app launch
- Two-track background soundtrack at 30% volume with a persistent mute setting
- Cinematic race and standings artwork using the bundled `bg` and `fg` images
- Saved JSON cache for startup without internet
- Configurable 5/15/30/60-minute foreground refresh interval
- BLE scan and connection to the device named `apexdash`
- OLED page commands from both the data pages and Garage screen
- Android 12+ Bluetooth runtime-permission handling

## BLE contract

```text
Device:  apexdash
Service: 6E400001-B5A3-F393-E0A9-E50E24DCCA9E
Write:   6E400002-B5A3-F393-E0A9-E50E24DCCA9E
Status:  6E400003-B5A3-F393-E0A9-E50E24DCCA9E
```

The app writes compact UTF-8 OLED frames containing a page code, title,
subtitle, and up to four rows, for example:

```json
{"p":"drivers","t":"DRIVERS","s":"CURRENT","r":[["P1 NOR","100"]]}
```

This allows the ESP32 to keep Wi-Fi disabled while the app is connected. The
app gets the data from Jolpica, reduces it to a sub-175-byte BLE frame, and
sends the complete display content to the OLED.

## Build

Open this folder in Android Studio, allow Gradle sync, and run the `app`
configuration. From a terminal:

```powershell
.\gradlew.bat :app:assembleDebug
```

The APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The checked-in wrapper uses Gradle 8.13. The project targets Android API 36 and
supports Android 8.0/API 26 and newer.

## Device behavior

The ESP32 waits ten seconds for the app. When connected, Android owns the data
and sends complete OLED frames over BLE while ESP32 Wi-Fi remains off. Without
the app, the firmware enters Wi-Fi fallback, fetches Jolpica itself, and rotates
cached pages every five seconds. BLE advertising remains active so app mode can
take over at any time.
