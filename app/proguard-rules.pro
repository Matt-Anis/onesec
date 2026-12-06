# Keep Room generated database & DAO implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep foreground monitor service & boot receiver referenced from AndroidManifest.xml
-keep class com.mattanis.onesec.service.OneSecMonitorService { *; }
-keep class com.mattanis.onesec.service.BootCompletedReceiver { *; }

# Keep Kotlin Metadata for reflection/serialization used by DataStore & Room
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
