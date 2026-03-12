### timecheckApp 구성 가이드

이 문서는 `timecheckApp` 모듈을 **독립 APK** 로 유지하기 위한 핵심 설정을 정리합니다.

---

## 1. 모듈 개요

- **모듈명**: `timecheckApp`
- **ApplicationId / Namespace**: `com.timeact.mobile`
- **역할**: 기존 `app` 모듈의 `apiTest.timecheck` 기능을 분리한 전용 앱

---

## 2. Gradle 설정 (`timecheckApp/build.gradle`)

```groovy
plugins {
    id 'com.android.application'
    id 'org.jetbrains.kotlin.android'
    id 'org.jetbrains.kotlin.plugin.compose'
    id 'kotlin-parcelize'
    id 'kotlin-kapt'
}

android {
    namespace "com.timeact.mobile"
    compileSdk 36
    buildToolsVersion "36.0.0"

    buildFeatures {
        dataBinding = true
        viewBinding = true
        compose = true
    }

    defaultConfig {
        applicationId "com.timeact.mobile"
        minSdkVersion 28
        targetSdkVersion 36
        versionCode 1
        versionName "0.1.0"
    }

    buildTypes {
        debug {
            debuggable true
            minifyEnabled false
            shrinkResources false
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
        release {
            minifyEnabled true
            shrinkResources true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    kotlin {
        jvmToolchain(17)
    }

    sourceSets {
        main {
            java.srcDirs = ["src/main/java"]
            res.srcDirs = ["src/main/res"]
            manifest.srcFile "src/main/AndroidManifest.xml"
        }
    }

    packagingOptions {
        resources {
            excludes += '/META-INF/{AL2.0,LGPL2.1}'
        }
    }
}

dependencies {
    // pdf_frame 이 필요해지면 아래 주석을 해제
    // implementation project(":pdf_frame")
}
```

---

## 3. Manifest (`timecheckApp/src/main/AndroidManifest.xml`)

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.timeact.mobile">

    <!-- pels_mobile_aos 에 필요한 기본 권한 -->
    <uses-permission android:name="android.permission.INTERNET" />
    <!-- 필요 시만 사용 -->
    <uses-permission android:name="Android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="Android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="Android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />

    <application
        android:name=".AppX"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="모바일 수행기록"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.TimecheckApp">

        <!-- Intro (런처) -->
        <activity
            android:name="com.timeact.mobile.DOApiTestIntroActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <!-- Login -->
        <activity
            android:name="com.timeact.mobile.DOApiTestLoginActivity"
            android:exported="false" />

        <!-- Main (Fragment 컨테이너) -->
        <activity
            android:name="com.timeact.mobile.DOApiTestMainActivity"
            android:exported="false" />
    </application>
</manifest>
```

---

## 4. 전역 설정 / 토큰 관리 / API

### 4-1. API Base URL (`PelsGlobalConfig`)

```kotlin
package com.pels.mobile.config

object PelsGlobalConfig {
    /** Debug 빌드 시 사용할 API Base URL */
    var PELS_API_URL_DEBUG: String = "http://dev-pdf-serve.daonhns.com:30082/api/"
    /** Release 빌드 시 사용할 API Base URL */
    var PELS_API_URL_RELEASE: String = "http://dev-pdf-serve.daonhns.com:30082/api/"
    /** 현재 빌드 모드에 따라 적용되는 URL (BuildConfig.DEBUG 기준) */
    val PELS_API_URL: String get() = if (BuildConfig.DEBUG) PELS_API_URL_DEBUG else PELS_API_URL_RELEASE
}
```

### 4-2. 토큰 관리 (`TokenManager`)

```kotlin
package com.timeact.mobile.auth

object TokenManager {
    fun init(context: Context) { ... }
    fun saveTokens(accessToken: String, refreshToken: String) { ... }
    fun saveTokens(accessToken: String) { ... }
    fun getAccessToken(): String? { ... }
    fun getRefreshToken(): String { ... }
    fun getBearerToken(): String? { ... }
    inline fun <reified T> saveUserInfo(userInfo: T) { ... }
    inline fun <reified T> getUserInfo(): T? { ... }
    fun isLoggedIn(): Boolean { ... }
    fun clearTokens() { ... }
}
```

### 4-3. Retrofit 인터페이스 (`DOApiService`)

```kotlin
package com.timeact.mobile.api

interface DOApiService {
    @POST("auth/token")
    suspend fun login(@Body request: DOLoginRequest): DOLoginResult
    @POST("auth/refresh")
    suspend fun refresh(@Body request: DORefreshTokenRequest): Response<DORefreshTokenResult>
    @GET("pdf") suspend fun getPdfList(...): Response<List<DOPdfInfo>>
    @GET("pdf/{id}") suspend fun getPdfInfo(@Path("id") id: Int): Response<DOPdfInfo>
    @GET("pdf/{id}/download") @Streaming
    suspend fun downloadPdf(@Path("id") id: Int): Response<ResponseBody>
    @GET("pdf/{pdfId}/template")
    suspend fun getTemplate(@Path("pdfId") pdfId: Int): Response<DOTemplateResponse>
    @POST("pdf/{pdfId}/template")
    suspend fun uploadTemplate(@Path("pdfId") pdfId: Int, @Body data: DOTemplateData)
            : Response<DOUpdateTemplateResponse>
}
```

### 4-4. API 클라이언트 (`DOApiClient*`)

```kotlin
package com.timeact.mobile.api

object DOApiClientLogin { ... }
object DOApiClient { ... }
object DOApiClientPdf { ... }
```

각 객체는 `PelsGlobalConfig.PELS_API_URL`(빌드 모드별 URL)을 사용해 Retrofit/OkHttp 클라이언트를 구성합니다.

---

## 5. DataBinding 어댑터

```kotlin
package com.timeact.mobile.adapters

object BindingAdapters {
    @BindingAdapter("srcRes") fun ImageView.setSrcRes(liveData: MutableLiveData<Int>?) { ... }
    @BindingAdapter("visibleIf") fun View.setVisibleIf(liveData: MutableLiveData<Boolean>?) { ... }
    @BindingAdapter("visibleIf") fun setVisibleIf(view: View, visible: Boolean?) { ... }
    @BindingAdapter("visibleElse") fun View.setVisibleElse(liveData: MutableLiveData<Boolean>?) { ... }
    @BindingAdapter("visibleElse") fun setVisibleElse(view: View, visible: Boolean?) { ... }
    @BindingAdapter("selectedPenColor","penColor",requireAll=true) fun bindPenColor(...){...}
    @BindingAdapter("textColor") fun bindTextColor(view: TextView, colorResId: Int?) { ... }
}
```

- `fragment_do_timecheck_pdflist.xml` 등에서 `app:visibleIf="@{viewModel.showLoading}"` 같은 속성을 사용할 수 있게 해 줍니다.

---

## 6. 화면 회전 제어 프레임

### 6-1. 인터페이스

```kotlin
package com.timeact.mobile

interface ScreenOrientationController {
    fun lockOrientation(orientation: Int)
    fun restoreDefaultOrientation()
}
```

### 6-2. DOApiTestMainActivity 에서 구현

```kotlin
class DOApiTestMainActivity : AppCompatActivity(), ScreenOrientationController {
    private var defaultOrientation: Int = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ...
        defaultOrientation = requestedOrientation
        ...
    }

    override fun lockOrientation(orientation: Int) {
        requestedOrientation = orientation
    }

    override fun restoreDefaultOrientation() {
        requestedOrientation = defaultOrientation
    }
}
```

### 6-3. 세로 고정 예시 (DOWorkInfoFragment)

```kotlin
class DOWorkInfoFragment : Fragment() {
    override fun onResume() {
        super.onResume()
        (activity as? ScreenOrientationController)
            ?.lockOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
    }

    override fun onPause() {
        super.onPause()
        (activity as? ScreenOrientationController)
            ?.restoreDefaultOrientation()
    }
}
```

- 다른 Fragment 에도 같은 패턴으로 `LANDSCAPE` 등 필요한 방향을 적용할 수 있습니다.

---

## 7. StatusBar(알림 영역) 표시

### 7-1. 테마

```xml
<style name="Theme.TimecheckApp" parent="Theme.AppCompat.Light.NoActionBar">
    <item name="android:statusBarColor">#FFFFFFFF</item>
    <item name="android:windowLightStatusBar">true</item>
</style>
```

### 7-2. Activity 별 설정

```kotlin
// DOApiTestMainActivity, DOApiTestLoginActivity
window.statusBarColor = Color.WHITE
WindowCompat.getInsetsController(window, window.decorView).let { controller ->
    controller.isAppearanceLightStatusBars = true
}
```

---

## 8. ProGuard / R8 설정 요약

`timecheckApp/proguard-rules.pro` 핵심:

- **DataBinding / ViewBinding 보호**
- **Retrofit / OkHttp / Gson / DTO 유지**
- **Kotlin / Coroutines 경고 억제**
- Compose / pdf_frame 관련 규칙은 필요 시 주석 해제

이 파일을 유지하면 release 빌드에서 난독화로 인한 주요 이슈를 대부분 방지할 수 있습니다.

