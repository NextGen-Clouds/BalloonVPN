# Compose, Hilt, Glance and kotlinx.serialization bring their own rules.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Glance 1.2 brings Room 2.2 and WorkManager 2.7. Their rules, and Glance's own, name classes that are
# made by reflection but not the constructor, and R8 now removes a constructor nobody names. Without
# these lines a release build stops at its first start.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * extends androidx.work.InputMerger { <init>(); }
-keep class * extends androidx.glance.appwidget.action.ActionCallback { <init>(); }
