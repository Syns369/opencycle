# Keep kotlinx.serialization generated serializers.
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class **$$serializer { *; }

# kotlinx.serialization: keep companion serializer() lookups and serializable classes.
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class org.openclue.**$$serializer { *; }
-keepclassmembers class org.openclue.** {
    *** Companion;
}

# Instantiated by name (manifest / WorkManager reflection).
-keep class org.openclue.OpenClueApp { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
