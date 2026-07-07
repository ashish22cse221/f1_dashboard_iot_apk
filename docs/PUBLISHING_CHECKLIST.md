# Publishing Checklist

Use this checklist before uploading Apex Dash to GitHub, a portfolio, a project report, or a hackathon submission.

## Repository Presentation

- [ ] Keep `README.md` at the repository root.
- [ ] Keep all screenshots and device images in the `images/` folder.
- [ ] Confirm app screenshots appear in this order: `images/SS1.jpg`, `images/SS2.jpg`, `images/SS3.jpg`, `images/SS4.jpg`.
- [ ] Confirm device images appear in this order: `images/1.webp`, `images/2.webp`, `images/3.webp`.
- [ ] Add a short GitHub repository description, for example:

```text
Android + ESP32 Formula 1 smart dashboard with BLE OLED display control.
```

## Suggested GitHub Topics

```text
android
kotlin
jetpack-compose
esp32
arduino
bluetooth-low-energy
oled
formula-1
iot
dashboard
```

## Project Summary for Publishing Platforms

Apex Dash is an Android and ESP32 based Formula 1 smart dashboard. The Android app fetches live F1 data from the Jolpica API, displays it in a racing-inspired Jetpack Compose interface, and sends compact BLE frames to an ESP32 with a 128x64 OLED display. The hardware dashboard can show race schedules, driver standings, constructor standings, qualifying results, and latest winner data.

## Recommended Upload Flow

1. Upload the full repository to GitHub.
2. Confirm images render correctly in the GitHub README.
3. Add the repository description and topics.
4. Add release notes if you publish the APK.
5. Attach `ApexDash.apk` to a GitHub Release if you want a cleaner download flow.
6. Mention hardware requirements in the release or project description.
7. Add a demo video link if available.

## Release Title Suggestion

```text
Apex Dash v1.0.0 - Android + ESP32 F1 Smart Dashboard
```

## Release Notes Draft

```text
Initial release of Apex Dash.

Includes:
- Native Android F1 dashboard built with Kotlin and Jetpack Compose
- Jolpica F1 API integration
- BLE connection to ESP32 device named apexdash
- OLED page rendering for next race, standings, calendar, qualifying, and latest winner
- Ready-to-install APK
- ESP32 Arduino firmware
```
