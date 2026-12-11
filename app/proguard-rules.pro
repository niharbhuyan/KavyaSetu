# Kavya Setu ProGuard / R8 Optimization & Shrinking Configuration
#
# Libraries bundled via AAR (Firebase, Google Play Services, Room, WorkManager,
# Credentials, Coroutines, Jetpack Compose) ship their own minimal consumer rules.
# Avoid broad package-level `-keep class ...** { *; }` rules so R8 Full Mode can
# tree-shake unused classes, strip dead reflection metadata, and minimize bundle size.

# Fast tree-shaking mode: strip unused library/icon classes to keep the AAB small
# without multi-minute optimization/obfuscation passes that can trigger bundle timeouts.
-dontoptimize
-dontobfuscate

# ---------------------------------------------------------------------------
# 1. Crash Reporting & Stack Traces (Google Play Console)
# ---------------------------------------------------------------------------
-keepattributes SourceFile,LineNumberTable

# Preserve generic signatures & runtime annotations needed by Firestore / Moshi
-keepattributes Signature,RuntimeVisibleAnnotations

# ---------------------------------------------------------------------------
# 2. Firestore DocumentSnapshot.toObject(...) DTOs
# ---------------------------------------------------------------------------
# Keep only explicitly annotated Firestore DTOs in com.example.firebase so R8
# can freely shrink and obfuscate all other UI/domain models and local managers.
-keep @com.google.firebase.firestore.IgnoreExtraProperties class com.example.firebase.** {
    public <init>(...);
    <fields>;
    public <methods>;
}

# ---------------------------------------------------------------------------
# 3. Moshi Compile-Time Codegen Adapters (Zero kotlin-reflect overhead)
# ---------------------------------------------------------------------------
# GeneratedPoemManager uses KSP-generated JsonAdapters via Moshi.Builder().build().
# Preserve only the generated JsonAdapter constructors looked up by Moshi.
-keepclasseswithmembers class com.example.** extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}

# ---------------------------------------------------------------------------
# 4. Release Log Stripping (Eliminates verbose/debug log calls & string allocs)
# ---------------------------------------------------------------------------
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
