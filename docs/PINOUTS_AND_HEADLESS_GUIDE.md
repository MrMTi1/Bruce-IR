# BRUCE IR - UNIWERSALNY PRZEWODNIK SPRZĘTOWY & HEADLESS ESP32

Ten przewodnik opisuje podłączenie pinów dla urządzeń **LilyGO T-Embed CC1101** oraz uniwersalnej płytki **Headless ESP32 / ESP32-S3** (bez ekranu i przycisków) współpracującej bezprzewodowo z aplikacją Android **BruceIR**.

---

## 1. LILYGO T-EMBED CC1101 (Standardowy Sprzęt)

Dla płytki LilyGO T-Embed CC1101 używasz dedykowanego środowiska PlatformIO:
* **PlatformIO Env**: `env:lilygo-t-embed-cc1101`

Wszystkie połączenia radiowe CC1101, ekranu TFT oraz przycisków są wbudowane na płycie głównej urządzenia.

---

## 2. UNIWERSALNY HEADLESS ESP32 / ESP32-S3 + CC1101 (Bez Ekranu i Przycisków)

Dla czystej płytki ESP32-S3 DevKit z zewnętrznym modułem CC1101 wybierasz środowisko z folderu `boards/ESP-General/`:
* **PlatformIO Env**: `env:esp32-s3-devkitc-1` (lub `env:esp32dev`)

### Schemat Połączeń CC1101 ↔ ESP32-S3:

| Pin CC1101 | Pin ESP32-S3 | Opis |
| :--- | :--- | :--- |
| **VCC** | **3.3V** | Zasilanie (NIGDY 5V!) |
| **GND** | **GND** | Masa |
| **SCK** | **GPIO 12** | Zegar SPI |
| **MOSI** | **GPIO 11** | Transmisja danych SPI |
| **MISO** | **GPIO 13** | Odbiór danych SPI |
| **CS (SS)** | **GPIO 10** | Wybór układu SPI |
| **GDO0 (IO0)** | **GPIO 9** | Sygnał przerwaniowy / Data |

---

## 3. MODUŁ NRF24L01+ (2.4 GHz) ↔ ESP32-S3

Opcjonalny moduł NRF24 do skanera widma 2.4 GHz i audytu MouseJack:

| Pin NRF24L01+ | Pin ESP32-S3 | Opis |
| :--- | :--- | :--- |
| **VCC** | **3.3V** | Zasilanie 3.3V z kondensatorem 10uF |
| **GND** | **GND** | Masa |
| **SCK** | **GPIO 12** | Szyna SPI |
| **MOSI** | **GPIO 11** | Szyna SPI |
| **MISO** | **GPIO 13** | Szyna SPI |
| **CSN (SS)** | **GPIO 7** (lub 10) | Wybór układu |
| **CE** | **GPIO 6** (lub 9) | Aktywacja nadawania |

---

## 4. AUTOMATYKA BLE API I INTEGRACJA Z APKA BRUCE IR

Firmware posiada wbudowaną automatykę dla bezprzewodowego sterowania z aplikacji BruceIR:
1. **Auto-Start BLE API**: Po włączeniu zasilania ESP32 natychmiast rozgłasza port komend BLE (`Bruc` / `Bruce`).
2. **Auto-Reconnect**: Aplikacja BruceIR w telefonie automatycznie wykrywa i łączy się z płytką w tle bez klikania.
3. **Pętla Asynchroniczna**: Komendy `evilportal`, `nrf scan`, `remote press`, `bu string` wykonują się w tle bez mrożenia wątku głownego.
