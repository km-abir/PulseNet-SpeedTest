# Preserve generic signatures, annotations, and readable stack traces for R8
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,SourceFile,LineNumberTable

# Honor @Keep annotations
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# JSON & persisted app data models / enums (SharedPreferences & org.json)
-keep class com.pulsenet.speedtest.data.** { *; }
-keep enum com.pulsenet.speedtest.data.** { *; }
-keep enum com.pulsenet.speedtest.i18n.AppLanguage { *; }
-keep enum com.pulsenet.speedtest.util.DevicePerformanceTier { *; }

# Future-proof standard JSON serialization (Gson / Moshi / kotlinx.serialization) if added
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# Network: OkHttp, Okio & TLS providers
-keep class okhttp3.internal.publicsuffix.PublicSuffixDatabase { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# Lifecycle ViewModels & DI-constructed classes (reflection via AndroidViewModelFactory / JSR-330)
-keep class com.pulsenet.speedtest.viewmodel.PulseNetViewModel { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(android.app.Application);
    <init>(android.app.Application, androidx.lifecycle.SavedStateHandle);
}
-keepclassmembers class * {
    @javax.inject.Inject <init>(...);
}

# Jetpack Compose & Haze stability / runtime safety
-keepclassmembers,allowshrinking,allowobfuscation class androidx.compose.**.* {
    <fields>;
    <methods>;
}
-keep class dev.chrisbanes.haze.** { *; }
-dontwarn dev.chrisbanes.haze.**

# Kotlin Coroutines runtime hooks
-dontwarn kotlinx.coroutines.debug.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Strip verbose/debug/info Android Log calls in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
