# 최초 실행 · OnBoarding

설치 후 최초 실행 여부를 앱 전역에서 알고, OnBoarding 등에 활용할 수 있는 구조를 정리한 문서입니다.

---

## 개요

- **전역 플래그**: `AppRuntime.isFirstLaunchEver` — 앱이 살아 있는 동안 어디서든 참조 가능. (전역 상태는 [AppRuntime](APP_RUNTIME.md)에서 관리)
- **영속 저장**: `SharedPreferences`(앱 설정)에 OnBoarding 완료 여부 저장. 프로세스 재시작 후에도 유지.
- **현재 플로우**: 런처는 **LoginActivity** 하나. 최초 실행 시에도 별도 분기 없이 항상 로그인 화면부터 표시된다.  
  (필요 시 `AppRuntime.isFirstLaunchEver`로 분기해 인트로/OnBoarding 화면을 띄우면 됨.)

---

## 1. 관련 코드

| 구분 | 위치 | 설명 |
|------|------|------|
| 플래그 · API | `runtime/AppRuntime.kt` | `isFirstLaunchEver`, `markOnboardingCompleted()` |
| 저장 키 | `PrefsKeys.App.ONBOARDING_COMPLETED` | 앱 설정 prefs에 저장 |
| 런처 | AndroidManifest | `LoginActivity`가 MAIN/LAUNCHER. IntroActivity는 런처 아님. |

---

## 2. 사용 방법

### 전역에서 최초 실행 여부 확인

```kotlin
if (AppRuntime.isFirstLaunchEver) {
    // 최초 실행(OnBoarding 미완료)일 때만 처리
}
```

### OnBoarding 완료 처리

OnBoarding(또는 인트로) 화면을 끝낼 때 한 번 호출한다.

```kotlin
AppRuntime.markOnboardingCompleted()
```

- 이후 `isFirstLaunchEver`는 `false`로 유지되고, 값은 앱 설정 prefs에 저장된다.

---

## 3. 현재 플로우

- 앱 실행 → **LoginActivity** (런처) → 로그인 후 MainActivity.
- **IntroActivity**는 현재 런처가 아니며, 필요 시 코드에서 분기해 진입할 수 있다.

---

## 4. 인트로/OnBoarding을 넣을 때

- **LoginActivity** `onCreate` 등에서 `AppRuntime.isFirstLaunchEver`이면  
  `IntroActivity` 또는 **OnBoardingActivity**를 띄운 뒤, 해당 화면 마지막에 `AppRuntime.markOnboardingCompleted()` 호출 후 로그인으로 이동하면 된다.
- 저장 키·`AppRuntime` API는 그대로 사용 가능.

---

## 5. 참고

- **PrefsKeys.App**: `preferences/PrefsKeys.kt` — `ONBOARDING_COMPLETED` 키 사용.
- **SharedPrefsProvider**: `getAppTyped()`로 앱 설정 prefs 접근.
