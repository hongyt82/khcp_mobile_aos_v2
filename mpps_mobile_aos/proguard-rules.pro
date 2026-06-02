
# mpps_mobile_aos 전용 ProGuard / R8 설정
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
#-keep interface com.mpps.mobile.api.retrofit.PelsApiService
#-keepclassmembers interface com.mpps.mobile.api.retrofit.PelsApiService {
#    *;
#}
#-keep interface com.mpps.mobile.api.PSApiService
#-keepclassmembers interface com.mpps.mobile.api.PSApiService {
#    *;
# }
# --- Retrofit 2.9.0: META-INF/proguard/retrofit2.pro 와 동일 (명시 적용) ---
# Kotlin suspend API 는 마지막 파라미터 Continuation<T> 의 제네릭을 리플렉션으로 읽는다.
# R8 full mode 에서 AAR consumer 규칙만으로는 부족하거나 순서 이슈가 있을 수 있어, 동일 내용을 모듈 규칙에 둔다.
# (미적용 시 HttpServiceMethod.parseAnnotations 에서 Class -> ParameterizedType 캐스트 크래시)
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes RuntimeInvisibleAnnotations, RuntimeInvisibleParameterAnnotations
# R8 Option 처리
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

-keep class com.mpps.mobile.api.data.** {*;}
-keep class com.mpps.mobile.datas.** {*;}


-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*
# R8 option 처리
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>


# Gson
-keepattributes Signature
-keepattributes *Annotation*

-dontwarn sun.misc.**

-keep class com.google.gson.** { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# model
-keep class com.mpps.mobile.model.** { *; }

# API 요청/응답 DTO (JSON 매핑용) - 현재 소스 기준 패키지
-keep class com.mpps.mobile.api.data.dto.** { *; }

# ===== Gson 직렬화 요청 DTO (R8 field name obfuscation 방지) =====
# /api/strokes, /api/pages, /api/images 로 전송되는 meta JSON 은 아래 모델의 필드명 자체가 그대로 JSON 키가 되는거 같음.
# @SerializedName 를 사용하지 않아, 릴리즈(R8) 난독화 시 필드명이 바뀌면 서버 DTO 매핑이 실패할 수 있어 현재의 부분 추가함.
-keep class com.mpps.mobile.api.TIME_STAMP_ITEM { *; }
-keep class com.mpps.mobile.api.TSI_STROKE { *; }
-keep class com.mpps.mobile.api.TSI_IMAGE { *; }
-keep class com.mpps.mobile.api.TSI_TYPE { *; }

# 견본/샘플 API 모델 (PelsApiService 내 Call<SampleItem> 바디 타입 등)
-keep class com.mpps.mobile.api.data.SampleItem { *; }
-keep class com.mpps.mobile.api.data.SamplePostRequest { *; }
-keep class com.mpps.mobile.api.data.SamplePostResponse { *; }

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
# 2.1 WebView JS Bridge (@JavascriptInterface)
########################################
# WebView addJavascriptInterface 로 노출되는 메서드는 난독화/제거되면 웹뷰 브릿지가 깨질 수 있다.
#-keepclassmembers class com.mpps.mobile.views.webview.jsbridge.PelsWebViewJsBridge {
#    @android.webkit.JavascriptInterface <methods>;
#}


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