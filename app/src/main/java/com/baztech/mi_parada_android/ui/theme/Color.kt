package com.baztech.mi_parada_android.ui.theme

import androidx.compose.ui.graphics.Color

// ===== PRIMARY BLUE COLOR SYSTEM =====
// Main brand color - used for primary actions, selected states, and key UI elements
val MiParadaBlue = Color(0xFF4A90E2)      // Primary blue - main brand color

// ===== THEME-SPECIFIC BLUE PALETTE =====
// Soft Blue Color Palette for Light Theme
val Blue80 = Color(0xFF87CEEB)      // Light sky blue
val BlueGrey80 = Color(0xFFB3D9F2)  // Light blue-grey
val BlueAccent80 = Color(0xFF7BB8F7) // Light blue accent

// Soft Blue Color Palette for Dark Theme  
val Blue40 = Color(0xFF4A90E2)      // Primary blue
val BlueGrey40 = Color(0xFF2E5B8A)  // Blue-grey
val BlueAccent40 = Color(0xFF5BA3F5) // Blue accent

// ===== CATEGORY COLORS =====
// Consistent color system for favorite categories
val CategoryWork = MiParadaBlue           // Work category uses primary blue
val CategoryHome = Color(0xFF4CAF50)      // Green for home
val CategorySchool = Color(0xFFFF9800)    // Orange for school
val CategoryCustom = Color(0xFF9C27B0)    // Purple for custom

// ===== NAVIGATION COLORS =====
// Specific colors for navigation elements
val NavigationSelected = MiParadaBlue     // Selected tab color
val NavigationUnselected = Color(0xFF757575) // Unselected tab color
val NavigationSelectedBackground = Color(0xFFE3F2FD) // Clear blue background for selected tab

// Dark mode navigation colors
val NavigationSelectedDark = Color(0xFF7BB8F7) // Lighter blue for dark mode
val NavigationUnselectedDark = Color(0xFFB0B0B0) // Light gray for dark mode
val NavigationSelectedBackgroundDark = Color(0xFF2A3A4A) // Dark blue background for selected tab in dark mode
val NavigationBarBackgroundDark = Color(0xFF1E1E1E) // Dark background for navigation bar

// ===== CARD COLORS =====
// Background colors for cards and containers
val CardBackgroundLight = Color(0xFFF5F5F5) // Light gray background for cards
val CardBackgroundBlue = NavigationSelectedBackground // Same as navigation background
val CardBackgroundDark = Color(0xFF1C1C1E) // Dark background for cards in dark mode
val CardBackgroundDarkElevated = Color(0xFF2C2C2E) // Slightly lighter dark background for better contrast

// Legacy purple colors (kept for compatibility)
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)