# Keep Room generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Gson model classes (data classes used in backup JSON)
-keep class com.snowboardtactics.app.data.backup.** { *; }
