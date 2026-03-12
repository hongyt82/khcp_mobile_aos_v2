# ===== pdf_frame public API =====
-keep class com.daon.pdf_frame.** { *; }

# ===== Kotlin data / enum / sealed =====
-keepclassmembers class com.daon.pdf_frame.data.** {
    <fields>;
    <methods>;
}

# ===== Kotlin top-level functions =====
-keep class com.daon.pdf_frame.data.*Kt { *; }

# ===== Fragment (reflection / lifecycle) =====
-keep class com.daon.pdf_frame.fragment.** extends androidx.fragment.app.Fragment

# ===== Enum values =====
-keepclassmembers enum com.daon.pdf_frame.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ===== Serialization (kotlinx.serialization) =====
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable <fields>;
}

# ===== Suppress warnings =====
-dontwarn com.daon.pdf_frame.**

-keep class org.apache.pdfbox.** { *; }

-keep class com.daon.pdf_frame.data.* { *; }
-keep interface com.daon.pdf_frame.data.* { *; }
-keep interface com.daon.pdf_frame.interface_class.* { *; }
-keep class com.daon.pdf_frame.DO* { *; }
-keep class com.daon.pdf_frame.pdfviewer.util.* { *; }

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**
# Retrofit annotations
-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeInvisibleAnnotations