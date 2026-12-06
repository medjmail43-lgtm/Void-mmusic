# Preserve Media3 ExoPlayer and MediaSession classes
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Preserve Room database entities and generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Preserve Kotlin coroutines & metadata
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class kotlinx.coroutines.** { *; }
