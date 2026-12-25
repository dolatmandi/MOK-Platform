# MOK Android ProGuard / R8 Rules
# Compatible with AGP 9.1.1 (R8 full mode), Kotlin 2.4.21,
# LiveKit Android 2.32.0, Stream WebRTC 1.3.8, Firebase BoM 35.1.0,
# Media3 1.5.1, Coil 2.7.0, OkHttp 4.10.0, WorkManager 2.10.0, DataStore 1.1.7.

# Preserve attributes required for reflection, Kotlin, generics, and readable crash stacks
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses
-keepattributes EnclosingMethod
-keepattributes Exceptions
-keepattributes MethodParameters

# Kotlin metadata, coroutines & kotlinx.serialization
-keep class kotlin.Metadata { *; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Android Entry Points, Services, Fragments, WorkManager workers, Notifications & DataStore
-keep class com.example.MainActivity { *; }
-keep public class * extends android.app.Application { *; }
-keep public class * extends android.app.Activity { *; }
-keep public class * extends android.app.Service { *; }
-keep public class * extends androidx.fragment.app.Fragment { *; }
-keep class com.example.notifications.** { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# Preserve native JNI bindings across WebRTC, LiveKit, and SDKs
-keepclassmembers class * {
    native <methods>;
}

# Stream WebRTC (io.getstream:stream-webrtc-android:1.3.8)
-keepclasseswithmembernames,includedescriptorclasses class org.webrtc.** {
    native <methods>;
}
-keepclasseswithmembers,includedescriptorclasses class org.webrtc.** {
    @org.webrtc.CalledByNative <methods>;
}
-keepclasseswithmembers,includedescriptorclasses class org.webrtc.** {
    @org.webrtc.CalledByNativeUnchecked <methods>;
}
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**

# Official LiveKit Android SDK (io.livekit:livekit-android:2.32.0)
-keep class io.livekit.** { *; }
-dontwarn io.livekit.**
-keep class livekit.** { *; }
-dontwarn livekit.**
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
-keep class dagger.** { *; }
-keep class javax.inject.** { *; }
-dontwarn dagger.**
-dontwarn javax.inject.**

# JNA (bundled by LiveKit 2.32.0 UniFFI data track bindings)
-dontwarn java.awt.*
-keep class com.sun.jna.* { *; }
-keep class * extends com.sun.jna.* { *; }
-keepclassmembers class * extends com.sun.jna.* { public *; }

# Protobuf Lite (used by LiveKit signaling models)
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
    <init>(...);
    *** parseFrom(...);
    *** newBuilder(...);
    *** getParserForType();
    *** getDefaultInstance();
    *** getDefaultInstanceForType();
    *** dynamicMethod(...);
}
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.protobuf.**

# NIST SDP Parser (reflection inside LiveKit/WebRTC dependency)
-keep class android.gov.nist.javax.sdp.parser.*Parser { *; }
-keep class android.gov.nist.javax.sdp.parser.ParserFactory { *; }
-keep class android.gov.nist.javax.sdp.parser.SDPParser { *; }
-keep class android.gov.nist.** { *; }
-dontwarn com.sun.nio.sctp.*
-dontwarn org.apache.log4j.**

# Gson (transitive runtime reflection support)
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.annotations.** { *; }
-dontwarn com.google.gson.**

# OkHttp / Okio
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**

# MOK Models, Auth, Live Halls, Video & Audio
-keep class com.example.data.model.** { *; }
-keep class com.example.auth.** { *; }
-keep class com.example.video.** { *; }
-keep class com.example.audio.** { *; }
-keep class com.example.ui.halls.MusicHall* { *; }
-keep class com.example.ui.halls.LiveHallsTheme* { *; }
-keep class com.example.ui.halls.HallLive* { *; }

# Firebase & Firestore (firebase-bom:35.1.0)
-keep class com.google.firebase.** { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar
-dontwarn com.google.firebase.**

# Media3 / ExoPlayer (1.5.1)
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Coil (2.7.0)
-keep class coil.** { *; }
-dontwarn coil.**
