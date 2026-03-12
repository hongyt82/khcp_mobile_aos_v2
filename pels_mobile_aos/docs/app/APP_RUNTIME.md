# AppRuntime (전역 런타임 상태)

앱이 살아 있는 동안 전역에서 참조하는 런타임 상태·플래그를 한 클래스에서 선언하고, 어디서든 가져다 쓸 수 있도록 구조화한 내용을 정리한 문서입니다.

---

## 개요

- **역할**: 최초 실행 여부, 앱 포그라운드/백그라운드 등 **유사한 전역 상태**를 `AppRuntime` 하나에서 관리.
- **위치**: `com.pels.mobile.runtime.AppRuntime` (object 싱글톤).
- **초기화**: `AppRuntime.init(application)`을 `Application.onCreate()`에서 한 번만 호출. (AppX에서 호출)
- **사용**: Activity, Fragment, ViewModel 등 어디서든 `AppRuntime.xxx`로 참조.

---

## 1. 적용된 항목

| 항목 | 타입 | 설명 |
|------|------|------|
| **isFirstLaunchEver** | Boolean | 설치 후 최초 실행 여부. true = OnBoarding 미완료. 영속값은 `PrefsKeys.App.ONBOARDING_COMPLETED`에 저장. |
| **markOnboardingCompleted()** | 메서드 | OnBoarding(또는 인트로) 완료 시 호출. 이후 `isFirstLaunchEver`는 false 유지. |
| **isAppInBackground** | Boolean | ProcessLifecycleOwner 기준 앱이 백그라운드인지. onStart → false, onStop → true. |

---

## 2. 사용 방법

### 최초 실행 여부

```kotlin
if (AppRuntime.isFirstLaunchEver) {
    // 최초 실행일 때만 처리 (예: OnBoarding 표시)
}
```

### OnBoarding 완료 처리

```kotlin
AppRuntime.markOnboardingCompleted()
```

### 앱 백그라운드 여부

```kotlin
if (!AppRuntime.isAppInBackground) {
    // 포그라운드일 때만 처리
}
```

---

## 3. 관련 코드

| 구분 | 경로 |
|------|------|
| 전역 상태 클래스 | `src/main/java/com/pels/mobile/runtime/AppRuntime.kt` |
| 초기화 호출 | `AppX.onCreate()` → `AppRuntime.init(this)` |
| 저장 키 (최초 실행) | `PrefsKeys.App.ONBOARDING_COMPLETED` (SharedPrefsProvider.getAppTyped()) |

---

## 4. 유사한 경우 추가 시

다른 “전역에서 한 번만 알고 싶은 상태”가 생기면 같은 클래스에 추가하면 된다.

- **플래그/상태**: `AppRuntime`에 프로퍼티로 선언. 필요 시 `init()`에서 prefs 등으로 초기화.
- **이벤트 구독**: ProcessLifecycle처럼 외부 라이프사이클을 구독해야 하면 `init()`에서 observer 등록.
- **설정 변경 메서드**: `markOnboardingCompleted()`처럼 상태를 바꾸는 메서드를 `AppRuntime`에 두고, 호출 시 prefs 저장 등 처리.

예시 (추가 시):

```kotlin
// AppRuntime.kt 내부
var isSomeFeatureEnabled: Boolean = false
    private set

fun init(application: Application) {
    // ...
    isSomeFeatureEnabled = appTyped.getBoolean(PrefsKeys.App.SOME_FEATURE_ENABLED, false)
}

fun setSomeFeatureEnabled(value: Boolean) {
    isSomeFeatureEnabled = value
    appTyped.putBoolean(PrefsKeys.App.SOME_FEATURE_ENABLED, value)
}
```

---

## 5. 테스트

AppRuntime 동작은 **Android Instrumented Test**로 검증한다.

| 대상 | 경로 |
|------|------|
| 계측 테스트 | `src/androidTest/java/com/pels/mobile/runtime/AppRuntimeTest.kt` |

**검증 내용**
- `init` 시 prefs에 OnBoarding 미완료면 `isFirstLaunchEver == true`
- prefs에 완료 저장돼 있으면 `isFirstLaunchEver == false`
- `markOnboardingCompleted()` 호출 후 `isFirstLaunchEver == false`이고 prefs에 반영
- 이미 완료된 상태에서 `markOnboardingCompleted()` 재호출 시 예외 없음
- `init`은 최초 한 번만 적용되고, 이후 재호출 시 상태가 바뀌지 않음

**실행 방법** (에뮬레이터 또는 연결된 기기 필요)
```bash
./gradlew :pels_mobile_aos:connectedDebugAndroidTest
```
또는 Android Studio에서 `AppRuntimeTest` 우클릭 → Run.

테스트 격리를 위해 `AppRuntime.resetForTest()`를 사용하며, 프로덕션 코드에서는 호출하지 않는다.

---

## 6. 참고

- **AppX**: 로그·AppRuntime 초기화만 수행. 전역 상태 값은 AppRuntime에서만 노출.
- **최초 실행/OnBoarding** 상세: [FIRST_LAUNCH_ONBOARDING.md](FIRST_LAUNCH_ONBOARDING.md)
