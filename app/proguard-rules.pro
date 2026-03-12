# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

########################################
# 1. DataBinding / ViewBinding (필수)
########################################
-keep class **.databinding.*Binding { *; }
-keep class **.viewbinding.* { *; }

-keepclassmembers class * extends androidx.databinding.ViewDataBinding {
    <fields>;
    <methods>;
}

-keep class **.BR { *; }


########################################
# 2. Compose (라이브러리 필수)
########################################
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**


########################################
# 3. Public API (라이브러리 진입점)
########################################
# 외부에서 호출되는 클래스만 지정
-keep class com.daon.pdf_frame.** {
    public *;
}

# Kotlin 메타데이터 유지
-keep class kotlin.Metadata { *; }
-keep class kotlin.coroutines.Continuation
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

########################################
# 4. Kotlinx Serialization
########################################
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable <fields>;
}

-keepclassmembers class ** {
    @kotlinx.serialization.Serializable <methods>;
}

# Gson이 쓰는 DTO
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}


########################################
# 5. Glide
########################################
-keep class com.bumptech.glide.GeneratedAppGlideModuleImpl
-keep class * extends com.bumptech.glide.module.AppGlideModule
-keep class * extends com.bumptech.glide.module.LibraryGlideModule
-dontwarn com.bumptech.glide.**


########################################
# 6. ML Kit / Code Scanner
########################################
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**


# ===== API Request / Response =====
-keep class com.procedure.mobile.data.** { *; }
-keep class com.procedure.mobile.network.** { *; }
-keep class com.procedure.mobile.interface_class.** { *; }
-keep class com.procedure.mobile.psTest.api.** { *; }
-keep class com.procedure.mobile.psTest.api.Exam* { *; }
#######################################
# PSApiService (Retrofit Interface)
#######################################

-keep interface com.procedure.mobile.psTest.api.PSApiService
-keepclassmembers interface com.procedure.mobile.psTest.api.PSApiService {
    retrofit2.Response *;
}

-keep class com.procedure.mobile.psTest.api.ExamJsonResponse { *; }
-keep class com.procedure.mobile.psTest.api.ExamResponse { *; }
-keep class com.procedure.mobile.psTest.api.ExamItem { *; }

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**
# Retrofit annotations
-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeInvisibleAnnotations

-keep class com.procedure.mobile.network.interceptor.** { *; }

########################################
# 7. pdfbox
########################################
-dontwarn org.apache.pdfbox.**
-dontwarn com.daon.pdf_frame.**

# OkHttp TLS providers (optional)
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

#######################################
# Retrofit / OkHttp
#######################################
-keep class okhttp3.ResponseBody { *; }
-keep class retrofit2.** { *; }
-keep class okhttp3.** { *; }
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

-keep class retrofit2.converter.scalars.** { *; }
