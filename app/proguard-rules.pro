# Add project specific ProGuard rules here.
-keep class com.nightcodelabs.devicewatch.model.** { *; }
-keep class com.nightcodelabs.devicewatch.db.** { *; }
-keepattributes *Annotation*
-keep class fi.iki.elonen.** { *; }
-dontwarn fi.iki.elonen.**
