# MiParada Android App

Welcome to MiParada Android! This is a modern Android app built with Jetpack Compose that provides bus route information and navigation.

## 🚌 App Overview

MiParada is a comprehensive bus transportation app with three main screens:

1. **Explore** - Map view for discovering bus routes and stops
2. **Bus Lines** - Browse and search for bus routes
3. **Favorites** - Save and access your most used routes

## 🏗️ Project Structure

### Modern Android Architecture:
```
app/src/main/java/com/baztech/mi_parada_android/
├── MainActivity.kt                    # Main entry point
├── ui/
│   ├── screens/
│   │   ├── ExploreScreen.kt          # Explore screen
│   │   ├── BusLinesScreen.kt         # Bus Lines screen
│   │   └── FavoritesScreen.kt        # Favorites screen
│   └── theme/
│       └── Theme.kt                  # App theming
```

### Key Technologies:
- **Jetpack Compose** - Modern declarative UI framework
- **Material Design 3** - Latest Android design system
- **Kotlin** - Modern programming language for Android
- **Gradle** - Build system and dependency management

## 🚀 Running the App

### Prerequisites:
1. **Android Studio** (download from https://developer.android.com/studio)
2. **Android SDK** (comes with Android Studio)
3. **Android Emulator** (set up through Android Studio)

### Steps to Run:

1. **Open the project** in Android Studio
2. **Wait for Gradle sync** to complete
3. **Create an Android Virtual Device (AVD)** if you don't have one:
   - Go to Tools → AVD Manager
   - Click "Create Virtual Device"
   - Choose a phone (like Pixel 4)
   - Download and select a system image (like API 34)
4. **Click the green "Run" button** (▶️) or press Shift+F10

### Command Line:
```bash
# Build the app
./gradlew build

# Install on connected device/emulator
./gradlew installDebug

# Run the app
./gradlew runDebug
```

## 🎨 Features

### Current Features:
- **Bottom Navigation** - Easy switching between screens
- **Material Design 3** - Modern, accessible UI
- **Responsive Layout** - Works on different screen sizes
- **Dark/Light Theme Support** - Automatic theme adaptation

### Planned Features:
- **Real-time Map Integration** - Google Maps or OpenStreetMap
- **Bus Route Data** - Real bus line information
- **Favorites System** - Save and manage favorite routes
- **Search Functionality** - Find routes and stops
- **Real-time Updates** - Live bus tracking

## 🛠️ Development

### Key Android Concepts:
1. **Jetpack Compose** - Declarative UI framework
2. **Material Design 3** - Modern design system
3. **State Management** - Reactive UI updates
4. **Navigation** - Screen-to-screen navigation
5. **Theming** - Consistent app styling

### Project Configuration:
- **Package Name:** `com.baztech.mi_parada_android`
- **Minimum SDK:** API 24 (Android 7.0)
- **Target SDK:** API 34 (Android 14)
- **Build System:** Gradle with Kotlin DSL

## 📱 Screens

### Explore Screen
- Default screen when app opens
- Placeholder for map integration
- Will show bus stops and routes on map

### Bus Lines Screen
- List of available bus routes
- Search and filter functionality
- Route details and schedules

### Favorites Screen
- Saved favorite routes
- Quick access to frequently used routes
- Personalized experience

## 🔧 Customization

### Adding New Features:
1. **Create new screen files** in `ui/screens/`
2. **Add navigation items** in `MainActivity.kt`
3. **Update theme** in `ui/theme/Theme.kt`
4. **Add dependencies** in `app/build.gradle`

### Styling:
- **Colors:** Edit `app/src/main/res/values/colors.xml`
- **Strings:** Edit `app/src/main/res/values/strings.xml`
- **Themes:** Edit `ui/theme/Theme.kt`

## 📦 Building for Production

```bash
# Build release APK
./gradlew assembleRelease

# Build release AAB (for Play Store)
./gradlew bundleRelease
```

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Test thoroughly
5. Submit a pull request

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

---

**Built with ❤️ using Jetpack Compose and Material Design 3**
