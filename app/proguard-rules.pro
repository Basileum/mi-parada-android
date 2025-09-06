# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ============================================================================
# RETROFIT & GSON RULES (Required for API calls to work in release builds)
# ============================================================================

# Keep Retrofit classes
-keep class retrofit2.** { *; }
-dontwarn retrofit2.**

# Keep Gson classes
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**

# Keep OkHttp classes
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-keep class okio.** { *; }
-dontwarn okio.**

# Keep generic signatures for Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# Keep Retrofit service interfaces
-keep interface com.baztech.mi_parada_android.services.MiParadaApiService { *; }

# Keep all classes that use Retrofit annotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Keep all classes that might be serialized by Gson
-keep class com.baztech.mi_parada_android.models.** { *; }

# Keep your managers and utils
-keep class com.baztech.mi_parada_android.managers.** { *; }
-keep class com.baztech.mi_parada_android.utils.** { *; }

# Keep WebSocket related classes
-keep class com.baztech.mi_parada_android.services.WebSocketService { *; }
-keep class com.baztech.mi_parada_android.services.WebSocketPool { *; }

# ============================================================================
# CRITICAL RETROFIT REFLECTION FIXES
# ============================================================================

# Keep ALL reflection-related classes and methods
-keep class java.lang.reflect.** { *; }

# Keep ALL generic type signatures in method parameters and return types
-keepclassmembers,allowshrinking,allowobfuscation class * {
    <methods>;
}

# Keep ALL classes that might be used in generic type parameters
-keep,allowobfuscation,allowshrinking class * extends java.lang.Object

# Keep ALL classes that might be used by Retrofit's reflection
-keep,allowobfuscation,allowshrinking class * {
    <fields>;
    <methods>;
}