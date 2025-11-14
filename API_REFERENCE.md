# ESP8266 LED Controller - API Reference

## Base URL
Configure in the app (default: `http://192.168.1.104`)

## Endpoints

### 1. Get Current Status
```http
GET /api/status
```

**Response** (200 OK):
```json
{
  "brightness": 200,
  "bpm": 5.5,
  "wavelength": 2.5,
  "palette": 3
}
```

**Description**: Retrieves the current LED controller settings.

---

### 2. Set LED Parameters
```http
POST /api/led
```

**Query Parameters**:
- `brightness` (integer, 0-255) - LED brightness level
- `bpm` (float, 0-10) - Beats per minute for animations
- `wavelength` (float, 0.01-10) - Wavelength for LED effects
- `palette` (integer, 0-7) - Color palette index

**Examples**:

#### Set Brightness Only
```http
POST /api/led?brightness=200
```

#### Set Multiple Parameters
```http
POST /api/led?brightness=200&bpm=10
```

#### Set All Parameters
```http
POST /api/led?brightness=200&bpm=7.5&wavelength=2.5&palette=3
```

**Response** (200 OK):
```
Settings applied successfully
```

---

## Parameter Details

### Brightness
- **Type**: Integer
- **Range**: 0-255
- **Description**: Controls the overall brightness of the LEDs
  - 0 = Off
  - 255 = Maximum brightness

### BPM (Beats Per Minute)
- **Type**: Float
- **Range**: 0-10
- **Description**: Controls the speed of animations
  - Lower values = Slower animations
  - Higher values = Faster animations

### Wavelength
- **Type**: Float
- **Range**: 0.01-10
- **Description**: Controls the wavelength parameter for LED effects
  - Affects the spacing/pattern of LED effects

### Palette
- **Type**: Integer
- **Range**: 0-7
- **Description**: Selects the color palette for LED effects
  - 0 = Palette 0
  - 1 = Palette 1
  - ...
  - 7 = Palette 7

---

## Error Responses

### 400 Bad Request
Invalid parameter values

### 404 Not Found
Endpoint does not exist

### 500 Internal Server Error
ESP8266 device error

---

## Network Configuration

### Requirements
- ESP8266 must be connected to the same network as the Android device
- HTTP server running on ESP8266
- Port 80 (default HTTP port)

### Cleartext Traffic
The Android app is configured to allow cleartext (HTTP) traffic for local network communication.

### Timeout Settings
- **Connect Timeout**: 5000ms (5 seconds)
- **Read Timeout**: 5000ms (5 seconds)

---

## Testing with curl

### Get Status
```bash
curl http://192.168.1.104/api/status
```

### Set Brightness
```bash
curl -X POST "http://192.168.1.104/api/led?brightness=200"
```

### Set Multiple Parameters
```bash
curl -X POST "http://192.168.1.104/api/led?brightness=200&bpm=7.5&wavelength=2.5&palette=3"
```

---

## Android App Implementation Notes

The Android app uses:
- Kotlin Coroutines for asynchronous HTTP requests
- HttpURLConnection for REST API calls
- JSON parsing with org.json.JSONObject
- Material3 UI components for modern design

All network operations are performed on a background thread (Dispatchers.IO) and UI updates happen on the main thread (Dispatchers.Main).
her tha
