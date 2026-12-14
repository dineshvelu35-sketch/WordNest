# WordNest ProGuard / R8 rules.
# Room entities/DAOs are annotation-processed at compile time (KSP), so no
# extra keep rules are required for them on recent AGP/R8 versions.

# Keep Glance widget receivers (reflectively instantiated by the OS).
-keep class com.wordnest.dailyvocabulary.widget.** { *; }

# Keep notification broadcast receivers (reflectively instantiated by the OS).
-keep class com.wordnest.dailyvocabulary.notifications.** { *; }

# Kotlin serialization / reflection safety net for data classes loaded from JSON.
-keepclassmembers class com.wordnest.dailyvocabulary.data.seed.** { *; }
-keepclassmembers class com.wordnest.dailyvocabulary.data.local.entity.** { *; }
