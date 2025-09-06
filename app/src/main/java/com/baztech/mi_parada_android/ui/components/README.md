# UI Components

This directory contains reusable UI components for the MiParada Android app.

## Components

### BusStopMarker.kt
- **Purpose**: Renders bus stop markers on the map
- **Features**: 
  - Interactive clickable markers
  - Visual feedback with circles and bus icons
  - Click event handling
- **Data Class**: `BusStopData` - Contains bus stop information

### BusStopPopup.kt
- **Purpose**: Displays detailed bus stop information in a bottom sheet
- **Features**:
  - Material Design 3 bottom sheet
  - Bus stop details (name, ID, distance, lines, address)
  - Action button (add to favorites only)
  - WebSocket integration for real-time updates
  - Last update timestamp display
- **Dependencies**: `RealTimeArrivalsSection`

### RealTimeArrivalsSection.kt
- **Purpose**: Displays real-time bus arrival updates
- **Features**:
  - Connection status indicator (green/red dot)
  - Last update timestamp display
  - Real-time arrival list with line and direction
  - **Grouped arrivals**: Multiple arrivals for the same line are displayed in one row
  - Time formatting (minutes, hours, arriving now)
  - Connection status messages
- **Components**:
  - `RealTimeArrivalsSection`: Main container component
  - `GroupedArrivalItem`: Displays multiple arrivals for the same line
  - `ArrivalItem`: Individual arrival display (backward compatibility)
- **Dependencies**: `TimeFormat` utility for time formatting functions

## Utilities

### TimeFormat.kt
- **Purpose**: Provides time formatting utilities for the application
- **Location**: `app/src/main/java/com/baztech/mi_parada_android/utils/TimeFormat.kt`
- **Functions**:
  - `formatArrivalTime(seconds: Int)`: Formats bus arrival times (e.g., "Arriving now", "5 min", "2 h")
  - `formatTimeAgo(date: Date)`: Formats elapsed time since a date (e.g., "5 seconds", "2 minutes")

## Usage

### BusStopMarker
```kotlin
BusStopMarker(
    busStop = busStopData,
    onBusStopClick = { busStop ->
        // Handle bus stop click
    }
)
```

### BusStopPopup
```kotlin
BusStopPopup(
    busStop = busStopData,
    onClose = { /* Close popup */ },
    onAddToFavorites = { busStop -> /* Add to favorites */ }
)
```

### RealTimeArrivalsSection
```kotlin
RealTimeArrivalsSection(
    busStop = busStopData,
    connectionStatus = webSocketConnectionStatus,
    arrivalUpdates = arrivalUpdatesMap
)
```

**Grouped Arrivals Example:**
- **Single arrival**: "Line 603: 5 min" (shows individual time)
- **Multiple arrivals**: "Line 603: 5 min, 12 min" (shows both times separated by comma)
- **Multiple arrivals count**: Shows "2 arrivals" in the subtitle

### TimeFormat
```kotlin
// Format arrival time
@Composable
fun MyComponent() {
    val arrivalSeconds = 300 // 5 minutes
    val formattedTime = TimeFormat.formatArrivalTime(arrivalSeconds) // "5 min"
}

// Format time ago
val lastUpdate = Date(System.currentTimeMillis() - 120000) // 2 minutes ago
val timeAgo = TimeFormat.formatTimeAgo(lastUpdate) // "2 minutes"
```

## Data Models

### BusStopData
```kotlin
data class BusStopData(
    val stopId: String,
    val stopName: String,
    val latitude: Double,
    val longitude: Double,
    val distance: Int?,
    val lines: List<String>?,
    val address: String?,
    val geometry: Map<String, Any>?
)
```

## WebSocket Integration

The `BusStopPopup` automatically manages WebSocket subscriptions:
- **On popup open**: Subscribes to real-time updates for the bus stop
- **On popup close**: Unsubscribes to save resources
- **Real-time display**: Shows live arrival times with connection status

## Styling

All components follow Material Design 3 guidelines:
- Consistent color scheme usage
- Proper typography hierarchy
- Responsive layouts
- Accessibility considerations

## Internationalization

Components support both English and Spanish:
- All text uses `stringResource()` for localization
- Proper pluralization and formatting
- Cultural considerations in time display

## Dependencies

- **Compose UI**: Core UI components
- **Material 3**: Design system components
- **WebSocketManager**: Real-time data management
- **Logger**: Debugging and monitoring
