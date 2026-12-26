# Keep Kotlin metadata, generics, annotations, and serialization hooks
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# kotlinx.serialization generated serializers and DTOs
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.txttitle.sakuku.**$$serializer { *; }
-keepclassmembers class com.txttitle.sakuku.** {
    *** Companion;
}
-keepclasseswithmembers class com.txttitle.sakuku.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.txttitle.sakuku.data.remote.** { *; }
-keep class io.github.jan.supabase.auth.user.** { *; }
-keep class io.github.jan.supabase.auth.status.** { *; }
-keep class com.russhwolf.settings.** { *; }

# Room entities and generated database
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class com.txttitle.sakuku.** { *; }
-dontwarn androidx.room.paging.**

# Supabase / Ktor / OkHttp optional runtime references
-dontwarn org.slf4j.**
-dontwarn io.ktor.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.naming.**
-dontwarn kotlin.reflect.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn io.github.jan.supabase.**

# ML Kit / Play Services OCR
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.vision.** { *; }
-dontwarn com.google.mlkit.**

# Coil 3
-dontwarn coil3.**
-keep class coil3.** { *; }

# Glance widgets & Notification Listener Service
-keep class com.txttitle.sakuku.widget.** { *; }
-keep class com.txttitle.sakuku.notification.** { *; }
-keep class com.txttitle.sakuku.sync.** { *; }
