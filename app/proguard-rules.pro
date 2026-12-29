# Keep kotlinx.serialization generated serializers and data models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.listascan.app.data.**$$serializer { *; }
-keepclassmembers class com.listascan.app.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.listascan.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep ML Kit & Firebase ComponentRegistrars (invoked via no-arg reflection)
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    public <init>();
    public java.util.List getComponents();
}
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.libraries.vision.** { *; }
-keep class com.google.android.gms.dynamite.descriptors.** { *; }

# Keep CameraX providers
-keep class androidx.camera.** { *; }
