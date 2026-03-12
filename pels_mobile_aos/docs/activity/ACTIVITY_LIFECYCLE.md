# Activity 라이프사이클 훅 (BaseActivity)

pels_mobile_aos에서 모든 Activity의 공통 동작과 라이프사이클 훅을 담당하는 `BaseActivity` 구조와 사용법을 정리한 문서입니다.

---

## 개요

- **BaseActivity** (`base/BaseActivity.kt`): 앱 내 모든 Activity의 공통 베이스.
- **라이프사이클 훅**: `onCreate` / `onStart` / `onResume` / `onPause` / `onStop` / `onDestroy` 각 시점에 대응하는 **훅 메서드**를 제공. 하위 Activity는 필요한 훅만 override 하면 되며, `super.onStart()` 등 호출은 베이스에서 처리한다.
- **공통 설정**: 세로 방향 고정(Portrait), Status Bar 스타일 적용이 베이스에서 수행된다.

---

## 1. 라이프사이클 훅 목록

**위치:** `src/main/java/com/pels/mobile/base/BaseActivity.kt`

| 훅 메서드 | 호출 시점 | 용도 예 |
|-----------|-----------|---------|
| `onActivityCreate(savedInstanceState)` | `onCreate` 마지막 (공통 설정 적용 직후) | 레이아웃·바인딩·초기화 |
| `onActivityStart()` | `onStart` 직후 | 포그라운드 진입 시 (세션 만료 체크 등) |
| `onActivityResume()` | `onResume` 직후 | 화면 표시 직전 (활동 시각 갱신 등) |
| `onActivityPause()` | `onPause` 직전 | 화면 이탈 직전 정리 |
| `onActivityStop()` | `onStop` 직전 | 비가시화 직전 정리 |
| `onActivityDestroy()` | `onDestroy` 직전 | 리소스 해제 등 |

- 모든 훅은 `protected open`이며 기본 구현은 비어 있다. 필요한 것만 override 하면 된다.
- 하위에서 **`onStart()` / `onResume()` 등을 override 할 필요 없이** 해당 훅만 override 하면, 그 시점에 맞춰 자동으로 호출된다.

---

## 2. 사용 방법

### 필요한 시점만 훅으로 처리

```kotlin
class MainActivity : BaseActivity() {

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)
        // ... 초기화
    }

    override fun onActivityStart() {
        // 포그라운드 진입 시 세션 만료 체크
        val sessionHandler = SessionTimeoutHandler.getInstance(this)
        if (sessionHandler.isAutoLogoutEnabled() && sessionHandler.isSessionExpired()) {
            TaskNavigator.startLoginAndClearTask(this)
        }
    }

    override fun onActivityResume() {
        // 활동 시각 갱신
        SessionTimeoutHandler.getInstance(this).updateLastActive()
    }
}
```

### 기존처럼 onCreate를 override하는 방식

- `onCreate`를 override하고 `super.onCreate(savedInstanceState)` 호출 후 레이아웃·바인딩을 해도 된다.
- 이 경우에도 `super.onCreate()` 내부에서 `onActivityCreate(savedInstanceState)`가 호출되므로, **초기화만 훅으로 빼고 싶다면** `onActivityCreate`에만 넣어도 된다.

---

## 3. 베이스에서 수행하는 공통 설정

| 메서드 | 설명 | 하위에서 변경 |
|--------|------|----------------|
| `applyPortraitOrientation()` | 세로 방향 고정 (Portrait) | override하여 비활성화 가능 |
| `applyStatusBarStyle()` | Status Bar 메인 스타일 (배경색·아이콘) | override 가능 |

---

## 4. 적용 예 (MainActivity)

| 처리 내용 | 사용 훅 |
|-----------|---------|
| 세션 자동 로그아웃 – 포그라운드 진입 시 만료 여부 확인 후 Login 이동 | `onActivityStart()` |
| 세션 자동 로그아웃 – 활동 시각 갱신 | `onActivityResume()` |

---

## 5. 관련 파일

| 구분 | 경로 |
|------|------|
| 베이스 클래스 | `base/BaseActivity.kt` |
| 사용 예 | `MainActivity.kt`, `LoginActivity.kt`, `IntroActivity.kt` |

---

## 6. 참고

- 새 Activity 추가 시 `BaseActivity`를 상속한 뒤, 필요한 라이프사이클 시점에 해당 훅만 override 하면 된다.
- `onStart` / `onResume` 등을 직접 override 해도 되지만, 훅(`onActivityStart` / `onActivityResume`)을 쓰면 호출 순서와 super 관리를 베이스에 맡길 수 있어 유지보수가 쉽다.
