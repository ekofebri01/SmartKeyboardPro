# R8 / ProGuard rules for Smart Keyboard Pro (com.example)

# Keep Kotlin Metadata & Reflection (required by Moshi KotlinJsonAdapterFactory & Kotlinx Serialization)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlin.Metadata { *; }
-keepclassmembers class **$WhenMappings { <fields>; }

# Keep all data models & Room entities + their fields/constructors
-keep class com.example.model.** { *; }
-keep class com.example.data.db.** { *; }

# Keep Moshi generated JsonAdapters (@JsonClass(generateAdapter = true))
-keepclassmembers class * {
    @com.squareup.moshi.JsonClass <methods>;
}
-keep class com.example.model.*JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}

# Keep kotlinx.serialization Companion serializers if present
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Android entry points & IME service
-keep public class com.example.SmartKeyboardApp
-keep public class com.example.MainActivity
-keep public class com.example.keyboard.SmartKeyboardService

# Keep BuildConfig fields
-keep class com.example.BuildConfig { *; }

# Silence harmless compile-time annotation warnings
-dontwarn org.jetbrains.annotations.**
-dontwarn javax.annotation.**
