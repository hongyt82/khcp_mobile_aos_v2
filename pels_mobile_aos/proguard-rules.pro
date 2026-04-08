
# pels_mobile_aos 전용 ProGuard / R8 설정
#
# 기본 정책:
# - DataBinding / ViewBinding 클래스는 난독화에서 보호
# - Retrofit / OkHttp / Gson DTO는 안전하게 유지
# - Kotlin / Coroutines 관련 경고 최소화
#

########################################
# 1. DataBinding / ViewBinding
########################################

-keep class **.databinding.*Binding { *; }
-keep class **.viewbinding.* { *; }

-keepclassmembers class * extends androidx.databinding.ViewDataBinding {
    <fields>;
    <methods>;
}

-keep class **.BR { *; }


########################################
# 2. Retrofit / OkHttp / Gson / DTO
########################################

# Retrofit 서비스 인터페이스
-keep interface com.pels.mobile.api.retrofit.PelsApiService
-keepclassmembers interface com.pels.mobile.api.retrofit.PelsApiService {
    *;
}
-keep interface com.pels.mobile.api.PSApiService
-keepclassmembers interface com.pels.mobile.api.PSApiService {
    *;
}

-keep class com.pels.mobile.api.data.** {*;}
-keep class com.pels.mobile.datas.** {*;}


# API 요청/응답 DTO (JSON 매핑용)
-keep class com.timeact.mobile.api.data.** { *; }


# Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**

# Retrofit annotations
-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeInvisibleAnnotations

-keep class com.procedure.mobile.network.interceptor.** { *; }

# @SerializedName 를 사용하는 필드가 있을 경우를 대비
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Retrofit / OkHttp 내부
-keep class okhttp3.ResponseBody { *; }
-keep class retrofit2.** { *; }
-keep class okhttp3.** { *; }
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

-keep class retrofit2.converter.scalars.** { *; }


########################################
# 3. Kotlin / Coroutines
########################################
# 외부에서 호출되는 클래스만 지정
-keep class com.daon.pdf_frame.** {
    public *;
}

-keep class kotlin.Metadata { *; }
-keep class kotlin.coroutines.Continuation
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# 필요 시 코루틴 전체를 보수적으로 보호하려면 아래 주석을 해제
# -keep class kotlinx.coroutines.** { *; }


########################################
# 4. Compose (선택, 현재는 경고만 무시)
########################################
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**


########################################
# 5. pdf_frame / pdfbox (옵션)
########################################
# pels_mobile_aos 가 pdf_frame 모듈을 다시 의존하게 될 때
# 아래 주석을 해제하여 적용할 수 있습니다.

# -keep class com.daon.pdf_frame.** { *; }
# -dontwarn com.daon.pdf_frame.**
#
# -keep class org.apache.pdfbox.** { *; }
# -dontwarn org.apache.pdfbox.**

########################################
# 7. pdfbox
########################################
-dontwarn org.apache.pdfbox.**
-dontwarn com.daon.pdf_frame.**

# OkHttp TLS providers (optional)
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**