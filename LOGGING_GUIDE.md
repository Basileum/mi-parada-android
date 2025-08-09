# 📝 Logging System Guide

## 🎯 **Overview**

MiParada uses a comprehensive logging system that provides:
- **Multiple log levels** (Debug, Info, Warning, Error)
- **Categorized logging** for different app components
- **File logging** for persistent logs
- **Performance tracking** for optimization
- **User action tracking** for analytics

## 🔧 **Setup**

### **Automatic Initialization**
The logging system is automatically initialized in `MiParadaApplication.onCreate()`:

```kotlin
Logger.init(debugMode = BuildConfig.DEBUG)
```

### **Log Categories**
```kotlin
Logger.CATEGORY_MAP          // Map-related events
Logger.CATEGORY_LOCATION     // Location services
Logger.CATEGORY_NAVIGATION   // Screen navigation
Logger.CATEGORY_PERMISSIONS  // Permission requests
Logger.CATEGORY_NETWORK      // Network operations
Logger.CATEGORY_USER_ACTION  // User interactions
Logger.CATEGORY_ERROR        // Error handling
Logger.CATEGORY_PERFORMANCE  // Performance metrics
```

## 📊 **Usage Examples**

### **Basic Logging**
```kotlin
// Debug message
Logger.debug("Debug information")

// Info message
Logger.info("Important information")

// Warning message
Logger.warning("Something to watch out for")

// Error message
Logger.error("Something went wrong", exception)
```

### **Categorized Logging**
```kotlin
// Map events
Logger.mapEvent("MAP_LOADED", mapOf("zoom" to 15.0))

// Location events
Logger.location(latitude, longitude, accuracy)

// Permission events
Logger.permission(Manifest.permission.ACCESS_FINE_LOCATION, granted)

// Navigation events
Logger.navigation("ExploreScreen", "OPENED")

// User actions
Logger.userAction("BUTTON_CLICKED", mapOf("button" to "search"))

// Performance metrics
Logger.performance("API_CALL", durationMs, mapOf("endpoint" to "/bus-lines"))
```

### **Error Handling**
```kotlin
try {
    // Some risky operation
} catch (e: Exception) {
    Logger.error("Failed to load data", e, Logger.CATEGORY_NETWORK)
}
```

## 📁 **Log Files**

### **Location**
Log files are stored in: `/storage/emulated/0/MiParada/logs/`

### **File Naming**
- Format: `miparada_YYYY-MM-DD.log`
- Example: `miparada_2024-01-15.log`

### **File Management**
- **Max file size**: 1MB per file
- **Auto-rotation**: Files are rotated when they exceed 1MB
- **Retention**: Keeps last 5 log files
- **Cleanup**: Old files are automatically deleted

### **Accessing Logs**
```kotlin
// Get all log files
val logFiles = Logger.getLogFiles()

// Clear old logs
Logger.clearOldLogs()
```

## 🔍 **Log Format**

### **Console Output**
```
D/MiParada-MAP: Map Event: MAP_LOADED - Details: {zoom=15.0}
I/MiParada-LOCATION: Location: 40.4168, -3.7038 (accuracy: 10.0m)
W/MiParada-PERMISSIONS: Permission: android.permission.ACCESS_FINE_LOCATION - DENIED
```

### **File Output**
```
2024-01-15 14:30:25.123 D/MiParada-MAP: Map Event: MAP_LOADED - Details: {zoom=15.0}
2024-01-15 14:30:26.456 I/MiParada-LOCATION: Location: 40.4168, -3.7038 (accuracy: 10.0m)
2024-01-15 14:30:27.789 W/MiParada-PERMISSIONS: Permission: android.permission.ACCESS_FINE_LOCATION - DENIED
```

## 🎯 **Best Practices**

### **✅ Do:**
- Use appropriate log levels
- Include relevant context in messages
- Use categories for better organization
- Log user actions for analytics
- Track performance for optimization
- Handle exceptions properly

### **❌ Don't:**
- Log sensitive information (passwords, API keys)
- Use excessive logging in production
- Log in tight loops
- Forget to handle exceptions
- Use generic messages without context

### **Performance Considerations**
```kotlin
// ✅ Good - Log once with context
Logger.userAction("SCREEN_VIEW", mapOf(
    "screen" to "ExploreScreen",
    "timestamp" to System.currentTimeMillis()
))

// ❌ Bad - Logging in loops
for (item in items) {
    Logger.d("Processing item: $item") // Don't do this
}
```

## 🛠️ **Debugging**

### **Viewing Logs in Android Studio**
1. Open **Logcat** window
2. Filter by tag: `MiParada`
3. Select your device/emulator
4. View real-time logs

### **Accessing Log Files**
```bash
# Using ADB
adb shell ls /storage/emulated/0/MiParada/logs/

# Copy log file to computer
adb pull /storage/emulated/0/MiParada/logs/miparada_2024-01-15.log
```

### **Common Debug Scenarios**

#### **Location Issues**
```kotlin
Logger.location(latitude, longitude, accuracy)
Logger.permission(Manifest.permission.ACCESS_FINE_LOCATION, granted)
```

#### **Map Loading Problems**
```kotlin
Logger.mapEvent("MAP_LOAD_STARTED")
Logger.mapEvent("MAP_LOAD_COMPLETED", mapOf("duration" to durationMs))
Logger.logError("Map failed to load", exception, Logger.CATEGORY_MAP)
```

#### **Performance Issues**
```kotlin
val startTime = System.currentTimeMillis()
// ... operation ...
val duration = System.currentTimeMillis() - startTime
Logger.performance("OPERATION_NAME", duration)
```

## 📈 **Analytics Integration**

### **User Actions**
```kotlin
// Screen views
Logger.userAction("SCREEN_VIEW", mapOf("screen" to "ExploreScreen"))

// Button clicks
Logger.userAction("BUTTON_CLICK", mapOf("button" to "search", "screen" to "ExploreScreen"))

// Feature usage
Logger.userAction("FEATURE_USED", mapOf("feature" to "map_zoom", "value" to zoomLevel))
```

### **Error Tracking**
```kotlin
// Network errors
Logger.logError("API call failed", exception, Logger.CATEGORY_NETWORK)

// Permission errors
Logger.logError("Location permission denied", null, Logger.CATEGORY_PERMISSIONS)

// Map errors
Logger.logError("Map loading failed", exception, Logger.CATEGORY_MAP)
```

## 🔧 **Configuration**

### **Debug vs Release**
- **Debug builds**: Full logging enabled
- **Release builds**: Error and warning logs only
- **File logging**: Enabled in both modes

### **Customization**
```kotlin
// Initialize with custom settings
Logger.init(debugMode = BuildConfig.DEBUG)

// Add custom categories
const val CATEGORY_CUSTOM = "CUSTOM"
Logger.i("Custom message", CATEGORY_CUSTOM)
```

## 📋 **Quick Reference**

### **Log Levels**
```kotlin
Logger.debug(message, category)     // Debug
Logger.info(message, category)      // Info
Logger.warning(message, category)   // Warning
Logger.error(message, category)     // Error
```

### **Specialized Methods**
```kotlin
Logger.userAction(action, details)           // User analytics
Logger.performance(operation, duration)      // Performance tracking
Logger.location(lat, lng, accuracy)         // Location events
Logger.mapEvent(event, details)             // Map events
Logger.permission(permission, granted)      // Permission events
Logger.navigation(screen, action)           // Navigation events
Logger.network(operation, success, details) // Network events
Logger.logError(message, exception, category)  // Error handling
```

---

**Happy Logging! 📝✨**
