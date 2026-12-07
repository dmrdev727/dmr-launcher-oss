# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Preserve line number information for clear debugging and readable stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve all Android Parcelables and their CREATOR fields across R8 minification
-keepclassmembers class * implements android.os.Parcelable {
    static ** CREATOR;
}

# Preserve Room Database, Entities, and DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

# Preserve Data Models and Search Items
-keep class com.example.data.model.** { *; }
-keep class com.example.util.DynamicAppShortcut { *; }
-keep class com.example.ui.viewmodel.AppActivitySearchItem { *; }
-keep class com.example.ui.viewmodel.DeviceSettingSearchItem { *; }

# Preserve Coroutine stack trace frames
-keepclassmembernames class kotlinx.coroutines.internal.StackElement { *; }
