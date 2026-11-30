# Keep Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
# Gson models
-keep class com.wavefy.app.data.** { *; }
-keepclassmembers,allowobfuscation class * { @com.google.gson.annotations.SerializedName <fields>; }
