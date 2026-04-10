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
# pdf_frame 라이브러리 보호 (필수)
########################################

-keep class com.daon.pdf_frame.** { *; }
-dontwarn com.daon.pdf_frame.**

########################################
# Apache PDFBox
########################################

-keep class org.apache.pdfbox.** { *; }
-dontwarn org.apache.pdfbox.**

########################################
# Android components (inflate 보호)
########################################

-keep class com.daon.pdf_frame.** extends android.app.Activity
-keep class com.daon.pdf_frame.** extends androidx.fragment.app.Fragment
-keep class com.daon.pdf_frame.** extends android.view.View

########################################
# 1. 기본 최적화 안정화
########################################
-dontoptimize
-dontpreverify


########################################
# 2. Kotlin / Coroutines
########################################
-dontwarn kotlin.**
-dontwarn kotlinx.coroutines.**

-keep class kotlin.Metadata { *; }


########################################
# 3. Compose 내부 안정화
########################################
-dontwarn androidx.compose.**


########################################
# 4. DataBinding 내부
########################################
-dontwarn androidx.databinding.**
-dontwarn android.databinding.**


########################################
# 5. Reflection 사용 코드 보호
########################################
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}


########################################
# 6. Glide 내부
########################################
-dontwarn com.bumptech.glide.**


########################################
# 7. Crashlytics buildtools (있다면)
########################################
# ※ runtime dependency로 쓰지 않는 게 정답
-dontwarn com.google.firebase.crashlytics.buildtools.**


########################################
# 8. Apache / Log 관련 (pdfbox, commons)
########################################
-dontwarn org.apache.**
-dontwarn javax.**
-dontwarn org.ietf.jgss.**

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

# DataBinding generated classes (라이브러리 내부)
-keep class com.daon.pdf_frame.databinding.** { *; }
#-keep class com.daon.pdf_frame.BR { *; }
#-keep class com.daon.pdf_frame.DataBinderMapperImpl { *; }

# DataBinding core
-keep class androidx.databinding.** { *; }
-keepclassmembers class * extends androidx.databinding.ViewDataBinding {
    <fields>;
    <methods>;
}

# DataBinderMapper
-keep class * extends androidx.databinding.DataBinderMapper {
    <methods>;
}