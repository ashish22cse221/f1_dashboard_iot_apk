/*
  F1 Smart Dashboard - ESP32 + 128x64 I2C OLED
  BLE-ONLY mode: all data is pushed by the Android app as compact frames.
  No Wi-Fi, no HTTP fetching, no WebServer required.

  Required Arduino libraries:
    - U8g2 by oliver
    - ArduinoJson by Benoit Blanchon (version 7)

  Board: ESP32 Dev Module

  Flash layout:
    Keep partitions.csv in this same sketch folder.

  App control:
    BLE device name: apexdash
    Write compact OLED frame OR page-selection JSON to characteristic:
      6E400002-B5A3-F393-E0A9-E50E24DCCA9E

    Compact frame (app pushes rendered data directly):
      {"p":"drivers","t":"DRIVER STANDINGS","s":"CURRENT SEASON",
       "r":[["P1 NOR","379 PTS"],["P2 PIA","317 PTS"],...]}

    Page-selection (app tells ESP32 which page to show from cache):
      {"page":"driver_standings","season":"current"}
      or just the page code: "drivers"

  Status notifications are sent back on:
    6E400003-B5A3-F393-E0A9-E50E24DCCA9E
*/

#include <Arduino.h>
#include <ArduinoJson.h>
#include <BLE2902.h>
#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <Preferences.h>
#include <U8g2lib.h>
#include <Wire.h>
#include <freertos/FreeRTOS.h>
#include <freertos/queue.h>

// ======================== EDIT THESE VALUES ========================
// Most 1.3-inch 128x64 OLED modules use SH1106.
#define USE_SH1106 1       // Set to 0 for an SSD1306 OLED
#define OLED_ADDRESS 0x3C  // Try 0x3D if the display remains blank
#define OLED_SDA 21
#define OLED_SCL 22
// ==================================================================

const unsigned long PAGE_ROTATION_MS  = 5000UL;  // cycle pages every 5 s
const unsigned long APP_WAIT_SECS     = 10UL;     // startup BLE-wait display

const char *BLE_DEVICE_NAME  = "apexdash";
const char *BLE_SERVICE_UUID = "6E400001-B5A3-F393-E0A9-E50E24DCCA9E";
const char *BLE_PAGE_UUID    = "6E400002-B5A3-F393-E0A9-E50E24DCCA9E";
const char *BLE_STATUS_UUID  = "6E400003-B5A3-F393-E0A9-E50E24DCCA9E";

#if USE_SH1106
U8G2_SH1106_128X64_NONAME_F_HW_I2C oled(U8G2_R0, U8X8_PIN_NONE);
#else
U8G2_SSD1306_128X64_NONAME_F_HW_I2C oled(U8G2_R0, U8X8_PIN_NONE);
#endif

Preferences preferences;
BLEServer          *bleServer                = nullptr;
BLECharacteristic  *bleStatusCharacteristic  = nullptr;
volatile bool       bleConnected             = false;
bool                prevBleConnected         = false;

// ---------------------------------------------------------------------------
// Row data structure (used by page state and NVS helpers)
// ---------------------------------------------------------------------------
struct Row {
  String left;
  String right;
};

// ---------------------------------------------------------------------------
// Page identifiers
// ---------------------------------------------------------------------------
enum class Page : uint8_t {
  LATEST_WINNER         = 0,
  PREVIOUS_PODIUM       = 1,
  NEXT_RACE             = 2,
  DRIVER_STANDINGS      = 3,
  CONSTRUCTOR_STANDINGS = 4,
  RACE_CALENDAR         = 5,
  QUALIFYING_RESULT     = 6,
  HISTORICAL_WINNERS    = 7,
  _COUNT                = 8
};

const uint8_t PAGE_COUNT = static_cast<uint8_t>(Page::_COUNT);

const char *pageName(Page p) {
  switch (p) {
    case Page::PREVIOUS_PODIUM:       return "previous_podium";
    case Page::NEXT_RACE:             return "next_race";
    case Page::DRIVER_STANDINGS:      return "driver_standings";
    case Page::CONSTRUCTOR_STANDINGS: return "constructor_standings";
    case Page::RACE_CALENDAR:         return "race_calendar";
    case Page::QUALIFYING_RESULT:     return "qualifying_result";
    case Page::HISTORICAL_WINNERS:    return "historical_winners";
    default:                          return "latest_winner";
  }
}

const char *pageCode(Page p) {
  switch (p) {
    case Page::PREVIOUS_PODIUM:       return "podium";
    case Page::NEXT_RACE:             return "next";
    case Page::DRIVER_STANDINGS:      return "drivers";
    case Page::CONSTRUCTOR_STANDINGS: return "teams";
    case Page::RACE_CALENDAR:         return "calendar";
    case Page::QUALIFYING_RESULT:     return "qualifying";
    case Page::HISTORICAL_WINNERS:    return "history";
    default:                          return "winner";
  }
}

uint8_t pageNumber(Page p) { return static_cast<uint8_t>(p); }

bool parsePage(const String &value, Page &page) {
  if (value == "latest_winner"   || value == "winner")    { page = Page::LATEST_WINNER;         return true; }
  if (value == "previous_podium" || value == "podium")    { page = Page::PREVIOUS_PODIUM;       return true; }
  if (value == "next_race"       || value == "next")      { page = Page::NEXT_RACE;             return true; }
  if (value == "driver_standings"|| value == "drivers")   { page = Page::DRIVER_STANDINGS;      return true; }
  if (value == "constructor_standings" || value == "teams") { page = Page::CONSTRUCTOR_STANDINGS; return true; }
  if (value == "race_calendar"   || value == "calendar")  { page = Page::RACE_CALENDAR;         return true; }
  if (value == "qualifying_result"|| value == "qualifying"){ page = Page::QUALIFYING_RESULT;    return true; }
  if (value == "historical_winners"|| value == "history") { page = Page::HISTORICAL_WINNERS;    return true; }
  return false;
}

// ---------------------------------------------------------------------------
// Display state
// ---------------------------------------------------------------------------
Page    displayPage   = Page::LATEST_WINNER;
String  displayTitle  = "APEXDASH";
String  displaySub;
Row     displayRows[4];
uint8_t displayRowCount = 0;
bool    pageValid[PAGE_COUNT] = {};   // true if NVS cache exists for that page

// System overlay message (shown for a fixed duration, then dismissed)
String        sysMsg;
String        sysMsgDetail;
unsigned long sysMsgUntil = 0;

void showSysMsg(const String &msg, const String &detail, unsigned long ms = 2000) {
  sysMsg       = msg;
  sysMsgDetail = detail;
  sysMsgUntil  = millis() + ms;
}

// ---------------------------------------------------------------------------
// BLE command queue
// ---------------------------------------------------------------------------
struct BleCommand {
  char json[256];
};
QueueHandle_t bleQueue;

// ---------------------------------------------------------------------------
// NVS helpers
// ---------------------------------------------------------------------------
void savePage(Page p, const String &title, const String &sub,
              Row *rows, uint8_t rowCount) {
  JsonDocument doc;
  doc["page"]     = pageName(p);
  doc["title"]    = title;
  doc["subtitle"] = sub;
  JsonArray arr   = doc["rows"].to<JsonArray>();
  for (uint8_t i = 0; i < rowCount; i++) {
    JsonObject obj = arr.add<JsonObject>();
    obj["left"]  = rows[i].left;
    obj["right"] = rows[i].right;
  }
  String json;
  serializeJson(doc, json);
  String key = "p" + String(pageNumber(p));
  preferences.putString(key.c_str(), json);
}

bool loadPageCache(Page p) {
  String key  = "p" + String(pageNumber(p));
  String json = preferences.getString(key.c_str(), "");
  if (json.isEmpty()) return false;

  JsonDocument doc;
  if (deserializeJson(doc, json)) return false;

  displayPage     = p;
  displayTitle    = doc["title"]    | pageName(p);
  displaySub      = doc["subtitle"] | "";
  JsonArray arr   = doc["rows"].as<JsonArray>();
  displayRowCount = min(4, (int)arr.size());
  for (uint8_t i = 0; i < displayRowCount; i++) {
    displayRows[i].left  = arr[i]["left"]  | "";
    displayRows[i].right = arr[i]["right"] | "";
  }
  return displayRowCount > 0;
}

// Load whatever the app last pushed for any page so the OLED shows
// something useful immediately on power-on.
void loadLastKnownPage() {
  for (uint8_t i = 0; i < PAGE_COUNT; i++) {
    Page p = static_cast<Page>(i);
    if (loadPageCache(p)) {
      pageValid[i] = true;
      return;          // stop at the first valid page
    }
  }
}

// ---------------------------------------------------------------------------
// OLED rendering
// ---------------------------------------------------------------------------
void drawFitted(String text, int x, int y, int maxW) {
  while (text.length() > 2 && oled.getStrWidth(text.c_str()) > maxW)
    text.remove(text.length() - 1);
  oled.drawStr(x, y, text.c_str());
}

void renderPage() {
  oled.clearBuffer();
  oled.setFont(u8g2_font_5x7_tf);

  // ---- System overlay ----
  if (millis() < sysMsgUntil) {
    oled.drawFrame(0, 0, 128, 64);
    oled.setFont(u8g2_font_6x10_tf);
    drawFitted("APEXDASH", 5, 14, 118);
    oled.drawHLine(5, 19, 118);
    oled.setFont(u8g2_font_7x14B_tf);
    drawFitted(sysMsg, 5, 39, 118);
    oled.setFont(u8g2_font_5x7_tf);
    drawFitted(sysMsgDetail, 5, 55, 118);
    oled.sendBuffer();
    return;
  }

  // ---- Not connected / no data yet ----
  if (!bleConnected && !pageValid[pageNumber(displayPage)]) {
    unsigned long elapsed   = millis();
    bool          inWait    = elapsed < APP_WAIT_SECS * 1000UL;
    oled.drawFrame(0, 0, 128, 64);
    oled.setFont(u8g2_font_6x10_tf);
    oled.drawStr(5, 15, "APEXDASH");
    oled.drawHLine(5, 20, 118);
    oled.setFont(u8g2_font_7x14B_tf);
    oled.drawStr(5, 40, "WAITING FOR APP");
    oled.setFont(u8g2_font_5x7_tf);
    if (inWait) {
      unsigned long rem = (APP_WAIT_SECS * 1000UL - elapsed + 999) / 1000;
      String detail = "BLE ACTIVE / " + String(rem) + " SEC";
      oled.drawStr(5, 56, detail.c_str());
    } else {
      oled.drawStr(5, 56, "BLE ADVERTISING...");
    }
    oled.sendBuffer();
    return;
  }

  // ---- Connected but app hasn't pushed any data yet ----
  if (bleConnected && !pageValid[pageNumber(displayPage)]) {
    oled.drawFrame(0, 0, 128, 64);
    oled.setFont(u8g2_font_6x10_tf);
    oled.drawStr(5, 15, "CONNECTED TO APP");
    oled.drawHLine(5, 20, 118);
    oled.setFont(u8g2_font_7x14B_tf);
    oled.drawStr(5, 40, "WAITING FOR DATA");
    oled.setFont(u8g2_font_5x7_tf);
    oled.drawStr(5, 55, "SELECT A PAGE IN APP");
    oled.sendBuffer();
    return;
  }

  // ---- Normal data page ----
  // Title bar
  oled.drawBox(0, 0, 128, 10);
  oled.setDrawColor(0);
  drawFitted(displayTitle, 3, 8, 106);
  oled.setDrawColor(1);
  // Status indicator: B = BLE connected, O = offline (showing cache)
  oled.drawStr(115, 8, bleConnected ? "B" : "O");

  // Subtitle
  if (!displaySub.isEmpty()) {
    drawFitted(displaySub, 2, 20, 124);
    oled.drawHLine(2, 23, 124);
  }

  int y = displaySub.isEmpty() ? 20 : 33;
  for (uint8_t i = 0; i < displayRowCount; i++) {
    String left  = displayRows[i].left;
    String right = displayRows[i].right;
    int rw = oled.getStrWidth(right.c_str());
    drawFitted(left, 2, y, max(20, 120 - rw));
    oled.drawStr(max(2, 126 - rw), y, right.c_str());
    y += 10;
  }
  oled.sendBuffer();
}

// ---------------------------------------------------------------------------
// Process an incoming BLE command
// Returns true if data was updated; false on parse error.
// ---------------------------------------------------------------------------
bool applyCommand(const char *raw) {
  String input(raw);
  input.trim();

  JsonDocument doc;
  if (input.startsWith("{")) {
    if (deserializeJson(doc, input)) {
      Serial.println("BLE: invalid JSON");
      return false;
    }

    // ---- Compact frame from app ----
    // {"p":"drivers","t":"DRIVER STANDINGS","s":"CURRENT","r":[["P1 NOR","379 PTS"],...]}
    if (!doc["t"].isNull()) {
      Page p = displayPage;
      String pcode = doc["p"] | pageCode(displayPage);
      parsePage(pcode, p);

      displayPage     = p;
      displayTitle    = doc["t"] | "APEXDASH";
      displaySub      = doc["s"] | "";
      displayRowCount = 0;

      JsonArray arr = doc["r"].as<JsonArray>();
      for (JsonVariant row : arr) {
        if (displayRowCount >= 4) break;
        if (row.is<JsonArray>() && row.size() >= 2) {
          displayRows[displayRowCount].left  = row[0] | "";
          displayRows[displayRowCount].right = row[1] | "";
          displayRowCount++;
        }
      }

      if (displayRowCount > 0) {
        pageValid[pageNumber(p)] = true;
        savePage(p, displayTitle, displaySub, displayRows, displayRowCount);
        Serial.printf("BLE: compact frame for page '%s' (%d rows)\n",
                      pageName(p), displayRowCount);
        return true;
      }
      Serial.println("BLE: compact frame had no rows");
      return false;
    }

    // ---- Page-selection command ----
    // {"page":"driver_standings"} — switch display to that cached page
    String pname = doc["page"] | "";
    if (pname.isEmpty()) pname = doc["p"] | "";
    Page p;
    if (!parsePage(pname, p)) {
      Serial.println("BLE: unknown page name: " + pname);
      return false;
    }
    // Try to load the cached version; if nothing cached yet, just select it
    // so the screen shows "WAITING FOR DATA" on that page slot.
    if (loadPageCache(p)) {
      pageValid[pageNumber(p)] = true;
    }
    displayPage = p;
    Serial.printf("BLE: switched to page '%s' (cache %s)\n",
                  pageName(p), pageValid[pageNumber(p)] ? "hit" : "miss");
    return true;

  } else {
    // ---- Plain page code, e.g. "drivers" ----
    Page p;
    if (!parsePage(input, p)) {
      Serial.println("BLE: unrecognised command: " + input);
      return false;
    }
    if (loadPageCache(p)) pageValid[pageNumber(p)] = true;
    displayPage = p;
    Serial.printf("BLE: switched to page '%s'\n", pageName(p));
    return true;
  }
}

// Drain the BLE command queue and process each entry.
void processBluetoothCommands() {
  if (!bleQueue) return;
  BleCommand cmd;
  while (xQueueReceive(bleQueue, &cmd, 0) == pdTRUE) {
    if (applyCommand(cmd.json)) {
      // Acknowledge success back to the app
      if (bleConnected && bleStatusCharacteristic) {
        String ack = String("ok:") + pageCode(displayPage);
        bleStatusCharacteristic->setValue(ack);
        bleStatusCharacteristic->notify();
      }
    } else {
      if (bleConnected && bleStatusCharacteristic) {
        bleStatusCharacteristic->setValue("error:bad_command");
        bleStatusCharacteristic->notify();
      }
    }
  }
}

// ---------------------------------------------------------------------------
// BLE callbacks
// ---------------------------------------------------------------------------
class ApexServerCb : public BLEServerCallbacks {
  void onConnect(BLEServer *) override {
    bleConnected = true;
    Serial.println("BLE: app connected.");
  }
  void onDisconnect(BLEServer *) override {
    bleConnected = false;
    Serial.println("BLE: app disconnected.");
  }
};

class ApexPageCb : public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic *ch) override {
    String value = ch->getValue();
    if (value.isEmpty()) return;
    BleCommand cmd = {};
    value.substring(0, sizeof(cmd.json) - 1).toCharArray(cmd.json, sizeof(cmd.json));
    if (bleQueue && xQueueSend(bleQueue, &cmd, 0) != pdTRUE)
      Serial.println("BLE: command queue full.");
  }
};

// ---------------------------------------------------------------------------
// Setup & loop
// ---------------------------------------------------------------------------
void configureBluetooth() {
  bleQueue = xQueueCreate(8, sizeof(BleCommand));

  BLEDevice::init(BLE_DEVICE_NAME);
  BLEDevice::setMTU(185);
  BLEDevice::setPower(ESP_PWR_LVL_P9);

  bleServer = BLEDevice::createServer();
  bleServer->setCallbacks(new ApexServerCb());

  BLEService *svc = bleServer->createService(BLE_SERVICE_UUID);

  // Write characteristic — app → ESP32 (page commands / compact frames)
  BLECharacteristic *pageCh = svc->createCharacteristic(
      BLE_PAGE_UUID,
      BLECharacteristic::PROPERTY_WRITE |
      BLECharacteristic::PROPERTY_WRITE_NR);
  pageCh->setAccessPermissions(ESP_GATT_PERM_WRITE);
  pageCh->setCallbacks(new ApexPageCb());

  // Notify characteristic — ESP32 → app (status / ack)
  bleStatusCharacteristic = svc->createCharacteristic(
      BLE_STATUS_UUID,
      BLECharacteristic::PROPERTY_READ |
      BLECharacteristic::PROPERTY_NOTIFY);
  bleStatusCharacteristic->setAccessPermissions(ESP_GATT_PERM_READ);
  bleStatusCharacteristic->addDescriptor(new BLE2902());
  bleStatusCharacteristic->setValue("ready:apexdash");

  svc->start();

  BLEAdvertising *adv = bleServer->getAdvertising();
  adv->addServiceUUID(BLE_SERVICE_UUID);
  adv->setScanResponse(true);
  adv->setMinPreferred(0x06);
  adv->setMinPreferred(0x12);
  adv->start();

  Serial.println("BLE: advertising as 'apexdash'.");
}

// Page rotation — cycle through pages that have valid cached data.
unsigned long lastRotation  = 0;
uint8_t       rotationIndex = 0;   // which page slot we are currently showing

void rotatePage() {
  if (millis() - lastRotation < PAGE_ROTATION_MS) return;
  lastRotation = millis();

  // Find the next slot that has cached data (wrap around all 8).
  uint8_t tries = 0;
  while (tries < PAGE_COUNT) {
    rotationIndex = (rotationIndex + 1) % PAGE_COUNT;
    tries++;
    if (pageValid[rotationIndex]) {
      loadPageCache(static_cast<Page>(rotationIndex));
      Serial.printf("Rotating to page '%s'\n", pageName(displayPage));
      break;
    }
  }
  // If no valid page was found, stay on the current one.
}

void setup() {
  Serial.begin(115200);

  Wire.begin(OLED_SDA, OLED_SCL);
  oled.setI2CAddress(OLED_ADDRESS << 1);
  oled.begin();

  preferences.begin("f1dash", false);
  loadLastKnownPage();   // show cached data immediately if available
  lastRotation  = millis();
  rotationIndex = pageNumber(displayPage);

  configureBluetooth();

  showSysMsg("APEXDASH READY", "BLE ADVERTISING...", 3000);
  Serial.println("Setup complete. BLE advertising as 'apexdash'.");
}

void loop() {
  // 1. Drain the BLE command queue first so fresh data reaches the OLED fast.
  processBluetoothCommands();

  // 2. Handle BLE connection-state transitions.
  if (bleConnected && !prevBleConnected) {
    prevBleConnected = true;
    showSysMsg("APP CONNECTED", "SEND PAGE FROM APP", 2500);
    if (bleStatusCharacteristic) {
      bleStatusCharacteristic->setValue("connected:apexdash");
      bleStatusCharacteristic->notify();
    }
    Serial.println("BLE: connection established.");
  }

  if (!bleConnected && prevBleConnected) {
    prevBleConnected = false;
    delay(200);
    bleServer->startAdvertising();   // restart advertising immediately
    showSysMsg("APP DISCONNECTED", "BLE ADVERTISING...", 3000);
    Serial.println("BLE: re-advertising after disconnect.");
  }

  // 3. Rotate pages every 5 seconds when app is NOT actively pushing frames.
  //    Only rotate if at least one page has cached data.
  bool anyValid = false;
  for (uint8_t i = 0; i < PAGE_COUNT; i++) anyValid |= pageValid[i];
  if (anyValid) rotatePage();

  // 4. Render.
  renderPage();
  delay(50);
}
