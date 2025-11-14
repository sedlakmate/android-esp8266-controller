# LED Controller - UI Layout Guide

## Screen Layout (Top to Bottom)

```
┌─────────────────────────────────────────┐
│         LED Controller (Toolbar)        │
├─────────────────────────────────────────┤
│                                         │
│  ┌─────────────────────────────────┐   │
│  │ Device URL                      │   │
│  │ http://192.168.1.104            │   │
│  └─────────────────────────────────┘   │
│                                         │
│  Brightness (0–255)                     │
│  [━━━━━━━●━━━━━━━━━━━━━━━━]           │
│           128                           │
│                                         │
│  BPM (0–10)                             │
│  [━━━━━━━━━━━●━━━━━━━━━━]             │
│           5.0                           │
│                                         │
│  Wavelength (0.01–10)                   │
│  [━━━━━━━━━━━●━━━━━━━━━━]             │
│           5.00                          │
│                                         │
│  Palette                                │
│  [ Palette 0            ▼ ]             │
│                                         │
│  ┌─────────────┐  ┌─────────────┐     │
│  │   Apply     │  │ Get Status  │     │
│  │  Settings   │  │             │     │
│  └─────────────┘  └─────────────┘     │
│                                         │
│  ┌─────────────┐  ┌─────────────┐     │
│  │     ON      │  │     OFF     │     │
│  └─────────────┘  └─────────────┘     │
│                                         │
│  ┌─────────────────────────────────┐   │
│  │ Status: Ready                   │   │
│  └─────────────────────────────────┘   │
│                                         │
└─────────────────────────────────────────┘
```

## Component Details

### 1. Device URL Input (Top)
- **Type**: TextInputEditText with OutlinedBox style
- **Function**: Enter ESP8266 IP address
- **Default**: http://192.168.1.104
- **Hint**: "Device URL"

### 2. Brightness Slider
- **Type**: Material3 Slider
- **Range**: 0 to 255 (step: 1)
- **Default**: 128
- **Label**: "Brightness (0–255)"
- **Value Display**: Shows current value below slider

### 3. BPM Slider
- **Type**: Material3 Slider
- **Range**: 0.0 to 10.0 (step: 0.1)
- **Default**: 5.0
- **Label**: "BPM (0–10)"
- **Value Display**: Shows current value with 1 decimal place

### 4. Wavelength Slider
- **Type**: Material3 Slider
- **Range**: 0.01 to 10.00 (step: 0.01)
- **Default**: 5.00
- **Label**: "Wavelength (0.01–10)"
- **Value Display**: Shows current value with 2 decimal places

### 5. Palette Dropdown
- **Type**: Spinner
- **Options**: Palette 0 through Palette 7
- **Default**: Palette 0
- **Label**: "Palette"

### 6. Control Buttons (Row 1)
- **Apply Settings**: Primary button (filled)
  - Sends all parameters to device
  - Shows progress feedback
- **Get Status**: Secondary button (outlined)
  - Retrieves current settings from device
  - Updates all controls with received values

### 7. Quick Action Buttons (Row 2)
- **ON**: Tonal button
  - Sets brightness to 255
  - Quick full brightness toggle
- **OFF**: Tonal button
  - Sets brightness to 0
  - Quick turn off

### 8. Status Card (Bottom)
- **Type**: MaterialCardView with filled style
- **Function**: Displays operation status and feedback
- **States**:
  - "Ready" - Initial state
  - "Sending request…" - During API call
  - "Settings applied successfully" - After successful POST
  - "Status: Brightness=X, BPM=Y..." - After status retrieval
  - "Error: [message]" - On failure

## User Interactions

### Basic Workflow
1. Enter device URL (or use default)
2. Adjust sliders and palette
3. Click "Apply Settings"
4. Check status card for confirmation

### Quick Actions
1. Click "ON" for immediate full brightness
2. Click "OFF" for immediate turn off

### Status Sync
1. Click "Get Status" to retrieve current device settings
2. All controls update to match device state

## Material3 Design Elements

### Colors
- Uses Material3 dynamic colors when available (Android 12+)
- Falls back to theme colors on older devices

### Typography
- Body Large: Section labels
- Body Medium: Value displays and status

### Spacing
- Consistent 16dp padding
- 24dp margins between major sections
- 8dp between related elements

### Button Styles
- Primary: Filled button (Apply Settings)
- Secondary: Outlined button (Get Status)
- Tertiary: Tonal buttons (ON/OFF)

## Scrolling Behavior
- Entire content in NestedScrollView
- Scrolls smoothly when keyboard appears
- All controls remain accessible on smaller screens

## Feedback Mechanisms

### Visual Feedback
- Slider values update in real-time
- Status card shows operation state
- Button ripple effects on touch

### Toast/Snackbar Messages
- "Settings applied successfully"
- "Status loaded"
- Error messages with details
- Dismissible with "OK" action

## Accessibility
- All controls have proper content descriptions
- Touch targets ≥48dp
- High contrast ratios
- Screen reader compatible
