# APPFORGE AI Release Hardening ProGuard/R8 Rules
-repackageclasses 'o'
-allowaccessmodification

# Keep Room entities & DAOs
-keep class com.example.data.local.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }

# Strip debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
