# LED Controller - Quick Start Guide

## Overview
This Android app controls an ESP8266-based LED strip via REST API.

## Prerequisites
- Android Studio (latest version recommended)
- Android device or emulator with Android 9.0+ (API 28+)
- ESP8266 device running LED controller firmware
- Both devices on the same network

## Setup Instructions

### 1. Clone/Open Project
```bash
cd /home/mate/Documents/led/android-esp8266-controller
```

### 2. Build the Project
```bash
./gradlew clean build
```

Or open in Android Studio and sync Gradle.

### 3. Configure Device URL
- Default URL: `http://192.168.1.104`
- Modify in the app UI or change default in `fragment_first.xml` (line 28)

### 4. Run the App
```bash
./gradlew installDebug
```

Or click "Run" in Android Studio.

## Testing Without ESP8266

### Mock Server with Python
Create a simple mock server for testing:

```python
# mock_server.py
from flask import Flask, request, jsonify
import json

app = Flask(__name__)

# In-memory state
state = {
    "brightness": 128,
    "bpm": 5.0,
    "wavelength": 5.0,
    "palette": 0
}

@app.route('/api/status')
def get_status():
    return jsonify(state)

@app.route('/api/led', methods=['POST'])
def set_led():
    if 'brightness' in request.args:
        state['brightness'] = int(request.args['brightness'])
    if 'bpm' in request.args:
        state['bpm'] = float(request.args['bpm'])
    if 'wavelength' in request.args:
        state['wavelength'] = float(request.args['wavelength'])
    if 'palette' in request.args:
        state['palette'] = int(request.args['palette'])
    
    return jsonify({"status": "success", "state": state})

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=80, debug=True)
```

Run the mock server:
```bash
pip install flask
sudo python3 mock_server.py
```

Then update the app URL to your computer's IP address.

### Testing with curl
```bash
# Get status
curl http://192.168.1.104/api/status

# Set parameters
curl -X POST "http://192.168.1.104/api/led?brightness=200&bpm=7.5&wavelength=2.5&palette=3"
```

## Project Structure

```
app/src/main/
├── java/com/mateszedlak/ledcontroller/
│   ├── MainActivity.kt          # Main activity with navigation
│   └── FirstFragment.kt         # LED controller UI and logic
├── res/
│   ├── layout/
│   │   ├── activity_main.xml    # Main activity layout
│   │   └── fragment_first.xml   # LED controller layout
│   ├── values/
│   │   └── strings.xml          # String resources
│   └── xml/
│       └── network_security_config.xml  # HTTP config
└── AndroidManifest.xml          # App manifest with permissions
```

## Key Files

### FirstFragment.kt
Contains all LED controller logic:
- Slider event handlers
- REST API calls (GET /api/status, POST /api/led)
- JSON parsing
- Error handling
- UI updates

### fragment_first.xml
Material3 UI layout with:
- Device URL input
- 3 sliders (brightness, bpm, wavelength)
- Palette spinner
- 4 buttons (Apply, Get Status, ON, OFF)
- Status display card

### strings.xml
All UI strings and palette options array

## Common Issues

### 1. Connection Timeout
**Problem**: "Connection failed" error
**Solutions**:
- Check device URL is correct
- Ensure both devices are on same network
- Verify ESP8266 is running and accessible
- Try pinging the device: `ping 192.168.1.104`

### 2. Cleartext Traffic Blocked
**Problem**: "Cleartext HTTP traffic not permitted"
**Solutions**:
- Already configured in `network_security_config.xml`
- If issue persists, check `usesCleartextTraffic="true"` in manifest

### 3. Permission Denied
**Problem**: Network operations fail
**Solutions**:
- INTERNET permission already added in manifest
- Reinstall app if permission was added after installation

### 4. UI Not Updating
**Problem**: Status doesn't update after API call
**Solutions**:
- Check logcat for errors
- Verify JSON response format matches expected structure
- Ensure coroutines are running correctly

## Development Tips

### Logging
View logs with:
```bash
adb logcat -s FirstFragment:* MainActivity:*
```

### Debugging API Calls
Add more detailed logging in `FirstFragment.kt`:
```kotlin
Log.d(TAG, "Request URL: $url")
Log.d(TAG, "Response code: $responseCode")
Log.d(TAG, "Response body: $response")
```

### Testing Different Devices
Create a `Settings` screen to save multiple device URLs using SharedPreferences.

### Offline Mode
Add network state detection:
```kotlin
val connectivityManager = requireContext()
    .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
val activeNetwork = connectivityManager.activeNetworkInfo
val isConnected = activeNetwork?.isConnectedOrConnecting == true
```

## Building for Release

### 1. Generate Signed APK
In Android Studio:
- Build → Generate Signed Bundle/APK
- Select APK
- Create/select keystore
- Choose release variant

### 2. Via Command Line
```bash
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`

## Performance Optimization

### Network Calls
- Already using coroutines for async operations
- 5-second timeout prevents hanging
- Proper error handling prevents crashes

### UI Updates
- Slider updates are real-time (no network calls)
- Only "Apply Settings" sends data
- Debouncing can be added if needed

## Next Steps

### Potential Enhancements
1. **Save Settings**: Use SharedPreferences for device URL
2. **Device Discovery**: Implement mDNS for auto-discovery
3. **Presets**: Save favorite LED configurations
4. **Themes**: Add custom color schemes
5. **Widgets**: Home screen controls
6. **Animations**: Preview LED patterns in app
7. **Multiple Devices**: Control several ESP8266s

## Support

### Documentation
- `MIGRATION_NOTES.md` - Migration summary
- `API_REFERENCE.md` - REST API documentation
- `UI_LAYOUT_GUIDE.md` - UI component details

### Logs Location
```bash
adb logcat | grep -E "FirstFragment|MainActivity"
```

### ESP8266 Firmware
Ensure your ESP8266 is running firmware that implements:
- GET /api/status (returns JSON)
- POST /api/led (accepts query parameters)

## License
Check the LICENSE file in the project root.

## Version
- **App Version**: 1.0
- **Min Android**: 9.0 (API 28)
- **Target Android**: 14+ (API 36)
- **Kotlin**: 1.9+
