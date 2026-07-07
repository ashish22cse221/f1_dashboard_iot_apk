# Apex Dash BLE Protocol

Apex Dash uses a compact BLE contract between the Android app and the ESP32 firmware.

## Device Identity

```text
BLE device name: apexdash
```

## UUIDs

| Purpose | UUID |
| --- | --- |
| Service | `6E400001-B5A3-F393-E0A9-E50E24DCCA9E` |
| Write page/frame | `6E400002-B5A3-F393-E0A9-E50E24DCCA9E` |
| Status notify/read | `6E400003-B5A3-F393-E0A9-E50E24DCCA9E` |

## Compact Frame Format

The Android app sends compact UTF-8 JSON frames.

```json
{
  "p": "drivers",
  "t": "DRIVERS",
  "s": "CURRENT SEASON",
  "r": [
    ["P1 NOR", "100"],
    ["P2 PIA", "92"],
    ["P3 VER", "88"]
  ]
}
```

Field meaning:

| Field | Meaning |
| --- | --- |
| `p` | Short page code |
| `t` | OLED title |
| `s` | OLED subtitle |
| `r` | Display rows as left/right text pairs |

## Page Codes

| Code | Meaning |
| --- | --- |
| `winner` | Latest winner |
| `podium` | Previous podium |
| `next` | Next race |
| `drivers` | Driver standings |
| `teams` | Constructor standings |
| `calendar` | Race calendar |
| `qualifying` | Qualifying result |
| `history` | Historical winners |

## Status Responses

The ESP32 sends simple status messages through the status characteristic.

Examples:

```text
ready:apexdash
connected:apexdash
ok:drivers
error:bad_command
```

## Size Strategy

The Android app limits text and removes extra rows if needed so the payload stays small for BLE transfer. The firmware renders up to four rows on the 128x64 OLED display.
