# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment the line below to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# WebRTC & Live Video Rooms (MOK v1.14)
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**
-keep class com.example.video.** { *; }
-keep class com.example.data.model.LiveRoom* { *; }
-keep class com.example.auth.LiveVideoApiClient { *; }

# Official LiveKit Android SDK (io.livekit:livekit-android)
-keepclasseswithmembernames,includedescriptorclasses class livekit.org.webrtc.** {
    native <methods>;
}
-keepclasseswithmembers,includedescriptorclasses class * {
    @livekit.**.CalledByNative <methods>;
}
-keepclasseswithmembers,includedescriptorclasses class * {
    @livekit.**.CalledByNativeUnchecked <methods>;
}
-keep class livekit.org.webrtc.** { *; }
-dontwarn livekit.org.webrtc.**
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class io.livekit.android.**$$serializer { *; }
-keepclasseswithmembers class io.livekit.android.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class livekit.** extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
}
-keepclassmembers class com.google.protobuf.** extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
}
-keep class android.gov.nist.javax.sdp.parser.*Parser { *; }
-keep class android.gov.nist.javax.sdp.parser.ParserFactory { *; }
-keep class android.gov.nist.javax.sdp.parser.SDPParser { *; }
-keep class android.gov.nist.** { *; }
-dontwarn com.sun.nio.sctp.*
-dontwarn org.apache.log4j.**

# Preserve stack trace line numbers safely
-keepattributes SourceFile,LineNumberTable

# MOK Models, Auth & Live Halls (JSON / reflection / state safety)
-keep class com.example.data.model.** { *; }
-keep class com.example.auth.** { *; }
-keep class com.example.ui.halls.MusicHall* { *; }
-keep class com.example.ui.halls.LiveHallsTheme* { *; }

# Firebase & Firestore
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Coil & OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature
-keep class coil.** { *; }
-dontwarn coil.**
