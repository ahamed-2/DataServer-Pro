# Data Saver Pro ProGuard/R8 rules.

# Keep gomobile-generated netstack bridge bindings (accessed via JNI).
-keep class com.datasaverpro.app.bridge.** { *; }
-keep class go.** { *; }

# kotlinx.serialization: keep generated serializers.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class com.datasaverpro.app.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.datasaverpro.app.data.model.**$$serializer { *; }

# Room entities/DAOs are handled by the Room R8 rules shipped with the library.

# Coroutines
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-dontwarn kotlinx.coroutines.**

# Keep VpnService entry points referenced by the framework.
-keep class com.datasaverpro.app.service.DataSaverVpnService { *; }
-keep class com.datasaverpro.app.service.BootReceiver { *; }
