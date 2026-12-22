# Add project specific ProGuard rules here.
# Keep Firestore model classes and @Keep-annotated fields safe for R8/minification.
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature
-keepattributes *Annotation*

-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.ServerTimestamp *;
    @com.google.firebase.firestore.PropertyName *;
}

# Preserve Hamzyorn Play Firestore data models
-keep class com.example.data.** { *; }

# Keep Google Credential Manager / Play Services Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Suppress optional Kotlin/Firebase R8 warnings
-dontwarn java.lang.instrument.**
-dontwarn com.google.errorprone.annotations.**
