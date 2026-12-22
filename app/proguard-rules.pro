# SVGAPlayer & Wire protobuf models
-keep class com.squareup.wire.** { *; }
-keep class com.opensource.svgaplayer.** { *; }
-dontwarn com.opensource.svgaplayer.**

# Agora Voice RTC SDK 4.x (JNI callbacks & native methods must stay intact)
-keep class io.agora.** { *; }
-dontwarn io.agora.**
-keepclasseswithmembernames class * {
    native <methods>;
}

# Preserve Kotlin metadata & Compose/DataStore essentials
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @androidx.annotation.Keep <methods>;
    @androidx.annotation.Keep <fields>;
}

# Firebase Realtime Database
-dontwarn com.google.firebase.database.**
-keepclassmembers class com.auralive.app.data.** { *; }
