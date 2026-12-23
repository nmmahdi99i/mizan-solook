# ==============================================================================
# ProGuard / R8 Rules for Mizan-e Solook (com.solook.mizan)
# ==============================================================================

# Keep Kotlinx Serialization metadata, serializers, and DTO classes
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt

-keep,includedescriptorclasses class com.solook.mizan.data.backup.**$$serializer { *; }
-keep,includedescriptorclasses class com.solook.mizan.data.local.assets.**$$serializer { *; }
-keep class com.solook.mizan.data.backup.** { *; }
-keep class com.solook.mizan.data.local.assets.** { *; }

-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}

# Keep Room entities, converters, DAOs, and database classes
-keep class com.solook.mizan.data.local.db.** { *; }
-keepclassmembers enum com.solook.mizan.domain.model.** { *; }
-keepclassmembers enum com.solook.mizan.data.local.prefs.** { *; }

# Keep BiometricPrompt classes
-keep class androidx.biometric.** { *; }
