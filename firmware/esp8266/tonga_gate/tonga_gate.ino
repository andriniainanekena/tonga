#include <Arduino.h>
#include <ArduinoJson.h>
#include <ESP8266HTTPClient.h>
#include <ESP8266WiFi.h>
#include <MFRC522.h>
#include <SPI.h>
#include <Servo.h>

#include "config.h"

MFRC522 cardReader(RFID_SS_PIN, RFID_RST_PIN);
Servo gateServo;

uint32_t bootId;
uint32_t sequenceNumber = 0;
String previousUid;
unsigned long previousReadAt = 0;

String readUid() {
  String uid;
  for (byte index = 0; index < cardReader.uid.size; index++) {
    if (cardReader.uid.uidByte[index] < 0x10) {
      uid += '0';
    }
    uid += String(cardReader.uid.uidByte[index], HEX);
  }
  uid.toUpperCase();
  return uid;
}

String newEventId() {
  sequenceNumber++;
  return String(ESP.getChipId(), HEX) + "-" + String(bootId, HEX) + "-" + String(sequenceNumber);
}

void closeGate() { gateServo.write(GATE_CLOSED_ANGLE); }

void openGate() {
  gateServo.write(GATE_OPEN_ANGLE);
  delay(GATE_OPEN_MS);
  closeGate();
}

void ensureWifi() {
  if (WiFi.status() == WL_CONNECTED) {
    return;
  }
  WiFi.reconnect();
  unsigned long startedAt = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - startedAt < 5000) {
    delay(150);
  }
}

bool sendScan(const String& uid, const String& eventId) {
  ensureWifi();
  if (WiFi.status() != WL_CONNECTED) {
    Serial.println("Wi-Fi unavailable. Gate remains closed.");
    return false;
  }

  WiFiClient client;
  HTTPClient http;
  http.useHTTP10(true);
  if (!http.begin(client, API_URL)) {
    Serial.println("Could not connect to server.");
    return false;
  }
  http.setTimeout(2500);
  http.addHeader("Content-Type", "application/json");
  http.addHeader("X-Device-Key", DEVICE_KEY);

  JsonDocument body;
  body["eventId"] = eventId;
  body["deviceId"] = DEVICE_ID;
  body["cardUid"] = uid;
  String payload;
  serializeJson(body, payload);

  int status = http.POST(payload);
  bool granted = false;
  if (status == HTTP_CODE_OK) {
    JsonDocument reply;
    DeserializationError error = deserializeJson(reply, http.getStream());
    if (!error) {
      const char* action = reply["action"] | "";
      bool validAction = strcmp(action, "CHECK_IN") == 0 || strcmp(action, "CHECK_OUT") == 0 ||
                         strcmp(action, "NO_PRESENCE_CHANGE") == 0;
      granted = reply["accessGranted"].as<bool>() && reply["openGate"].as<bool>() && validAction;
      const char* message = reply["message"] | "No server message";
      Serial.println(message);
    } else {
      Serial.println("Invalid server response. Gate remains closed.");
    }
  } else {
    Serial.printf("Server request failed (%d). Gate remains closed.\n", status);
  }
  http.end();
  return granted;
}

void setup() {
  Serial.begin(115200);
  SPI.begin();
  cardReader.PCD_Init();
  gateServo.attach(SERVO_SIGNAL_PIN);
  closeGate();

  randomSeed(ESP.getCycleCount() ^ micros());
  bootId = static_cast<uint32_t>(random(1, 0x7FFFFFFF));
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_NAME, WIFI_PASSWORD);
  ensureWifi();
  Serial.println("TONGA RFID terminal ready.");
}

void loop() {
  if (!cardReader.PICC_IsNewCardPresent() || !cardReader.PICC_ReadCardSerial()) {
    delay(40);
    return;
  }

  String uid = readUid();
  cardReader.PICC_HaltA();
  cardReader.PCD_StopCrypto1();

  // A card held near the reader must not become a check-in and immediate check-out.
  unsigned long now = millis();
  if (uid == previousUid && now - previousReadAt < 5000) {
    return;
  }
  previousUid = uid;
  previousReadAt = now;

  Serial.println("Card: " + uid);
  if (sendScan(uid, newEventId())) {
    Serial.println("Access granted. Opening model gate.");
    openGate();
  } else {
    closeGate();
    Serial.println("Access denied.");
  }
}
