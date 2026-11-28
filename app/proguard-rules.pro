# Vishal AI Agent - Release ProGuard / R8 Rules
# Preserves Firestore @Keep data models, enums, Firebase Auth/Credential Manager,
# and readable crash diagnostics for Release APK / AAB exports.

-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,*Annotation*

# Keep Firestore serialized models and enum values
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.** { *; }
-keepclassmembers enum com.example.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.example.core.AppLanguage {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Firebase & Google Credential Manager classes
-keep class com.google.firebase.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
