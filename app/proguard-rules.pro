# DexTactics Release R8 Rules (Audited for Room, Moshi, Retrofit/OkHttp, Coil, Compose)

# Preserve readable crash stack traces without leaking original file paths
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault,*Annotation*

# Room Databases & FTS tables (Room generates _Impl classes via KSP — no blanket { *; } keep needed)
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { <fields>; }
-keepclassmembers class com.example.data.local.** { <init>(...); }

# Moshi KSP codegen adapters (no Kotlin reflection / kotlin-reflect)
-keep @com.squareup.moshi.JsonClass class * { <fields>; }
-keep class *JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
    public <init>(com.squareup.moshi.Moshi, java.lang.reflect.Type[]);
}
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}

# Retrofit & OkHttp
-keepattributes Exceptions
-dontwarn okhttp3.internal.platform.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keepclassmembers class * {
    @retrofit2.http.* <methods>;
}
-keepclassmembers,allowshrinking,allowobfuscation class com.example.data.remote.** { <fields>; }

# Coil image loader components
-dontwarn coil.**
-keepclassmembers class coil.util.** { <init>(...); }

# AndroidX & Kotlin Coroutines safety
-dontwarn javax.annotation.**
-dontwarn org.jetbrains.annotations.**
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Compose stability & Parcelable/Serializable safety
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
