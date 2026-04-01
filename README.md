# 📡 DeviceWatch

**Real-time local network device monitor for Android**

Monitor battery, temperature, and Bluetooth accessories of all your devices on the same WiFi — all peer-to-peer, no internet needed.

---

## ✨ Features

### Core
| Feature | Description |
|---|---|
| 📋 Device Registration | Register each phone with a name |
| ⭐ Main Device | One device receives all alerts |
| 📶 Network Discovery | Auto-finds all DeviceWatch devices on WiFi via mDNS/NSD |
| 🔋 Battery Level | Live percentage with color indicator |
| 🌡️ Temperature | Live battery temperature with status |
| 🎧 Accessories | Bluetooth earphones, watches, speakers with battery |

### Smart Alerts (Main Device Only)
| Alert | Toggle |
|---|---|
| 🪫 Low Battery | Configurable threshold (5–50%) |
| 🔥 Overheat | Configurable threshold (38–60°C) |
| ✅ Fully Charged | Notify when 100% + charging |
| 🔗 Accessory Connected/Disconnected | Per-event push notification |
| 🪫 Accessory Low Battery | Same threshold system |
| ✅ Accessory Fully Charged | Notify when accessory hits 100% |

---

## 🏗️ Architecture

```
Every device runs:
DeviceStatusService (Foreground)
├── NanoHTTPD HTTP server on port 8765
│   └── GET /status → JSON device info
├── NSD registration (mDNS broadcast)
└── Status updater every 5 seconds
    ├── Battery level + charging + temperature
    └── Bluetooth accessory scan

Main device additionally runs:
DeviceDiscoveryService (Foreground)
├── NSD discovery (finds all DeviceWatch peers)
├── OkHttp polling (GET /status every 5s per device)
├── Room DB (registered device registry)
└── Alert evaluator
    ├── Low battery / Full charge / Overheat
    └── Accessory connect/disconnect/battery
```

---

## 📁 Project Structure

```
app/src/main/java/com/nightcodelabs/devicewatch/
├── model/
│   ├── DeviceInfo.java          ← Main data model (battery, temp, accessories)
│   ├── AccessoryInfo.java       ← BT accessory model
│   └── AlertSettings.java      ← Configurable thresholds
├── db/
│   ├── RegisteredDevice.java    ← Room entity
│   ├── DeviceDao.java           ← DAO interface
│   └── AppDatabase.java         ← Room database
├── network/
│   └── StatusServer.java        ← NanoHTTPD HTTP server
├── service/
│   ├── DeviceStatusService.java ← Broadcasts self status
│   └── DeviceDiscoveryService.java ← Discovers + polls others
├── adapter/
│   ├── DeviceAdapter.java       ← RecyclerView adapter
│   └── AccessoryAdapter.java
├── util/
│   ├── BatteryHelper.java       ← Battery info extraction
│   ├── BluetoothHelper.java     ← BT accessory scan
│   ├── NotificationHelper.java  ← All push notifications
│   ├── NetworkUtils.java        ← IP / WiFi utilities
│   ├── PreferenceHelper.java    ← SharedPreferences
│   └── BootReceiver.java        ← Auto-restart after reboot
├── SplashActivity.java
├── RegisterActivity.java        ← First launch setup
├── MainActivity.java            ← Dashboard
├── DeviceDetailActivity.java    ← Per-device detail
└── SettingsActivity.java        ← Alerts config
```

---

## 🚀 Setup Instructions

### Requirements
- Android Studio Hedgehog (2023.1.1) or newer
- Android SDK 34
- Java 8+
- Min Android API 26 (Android 8.0)

### Steps

1. **Open in Android Studio**
   ```
   File → Open → Select the DeviceWatch folder
   ```

2. **Sync Gradle**
   - Click "Sync Now" in the bar that appears
   - Wait for all dependencies to download

3. **Build & Install on each device**
   ```
   Build → Generate Signed APK
   ```
   Or run directly via USB for testing:
   ```
   Run → Run 'app'
   ```

4. **First Launch on each device**
   - Enter a device name (e.g. "Jeylo's Phone")
   - Toggle **Main Device** on exactly **one** phone
   - Tap **Register & Start Monitoring**

5. **Make sure all phones are on the same WiFi** ✅

---

## 🔧 How It Works

### Communication Protocol
- Each device runs a **NanoHTTPD server** on port `8765`
- `GET /status` returns a JSON blob of the device's current state:
  ```json
  {
    "deviceId": "uuid",
    "deviceName": "Jeylo's Phone",
    "deviceModel": "SM-A546E",
    "batteryLevel": 72,
    "isCharging": false,
    "temperature": 36.5,
    "ipAddress": "192.168.1.5",
    "accessories": [
      {
        "name": "Galaxy Buds2",
        "type": "EARPHONE",
        "batteryLevel": 85,
        "isConnected": true
      }
    ],
    "timestamp": 1700000000000
  }
  ```

### Discovery
- Each device broadcasts via **Android NSD (mDNS)** with service type `_devicewatch._tcp.`
- The main device runs NSD discovery and resolves all peers
- On resolution, the IP is saved and polled every 5 seconds

### Alert Logic
- Only the **Main Device** evaluates alerts
- Each alert type has a **cooldown** (won't repeat until state changes)
- All thresholds are user-configurable in Settings

---

## 🎨 UI Theme

Dark theme with cyan accent (`#00D4FF`) on deep navy (`#0D1117`) — matches GitHub dark palette.

| Color | Usage |
|---|---|
| `#00D4FF` | Accent, interactive elements |
| `#0D1117` | Background |
| `#21262D` | Card backgrounds |
| `#3FB950` | Battery high / Online / Temp normal |
| `#D29922` | Battery medium / Temp warm |
| `#F85149` | Battery low / Temp critical |

---

## ⚠️ Known Limitations

- **Accessory battery level** requires Android 10+ and varies by accessory brand
- **Temperature** is battery temp (CPU temp is not accessible without root)
- NSD discovery may have delays on some routers — IP can also be entered manually
- Bluetooth accessory type detection relies on device metadata + name heuristics

---

## 📦 Dependencies

| Library | Use |
|---|---|
| `NanoHTTPD 2.3.1` | Embedded HTTP server |
| `OkHttp 4.12.0` | HTTP polling client |
| `Room 2.6.1` | Local device registry |
| `Gson 2.10.1` | JSON serialization |
| `WorkManager 2.9.0` | Background scheduling |
| `Material Components 1.11.0` | UI components |

---

*Built with ❤️ — NightCode Labs*
