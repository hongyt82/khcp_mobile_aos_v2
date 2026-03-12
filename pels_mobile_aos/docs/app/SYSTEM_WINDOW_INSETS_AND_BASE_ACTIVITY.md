# 시스템 창 영역 비침범 및 PelsBaseActivity 공용 적용

상단 Notification(상태바) 영역·하단 네비게이션(물리키) 영역을 앱 콘텐츠가 침범하지 않도록 하는 공용 처리와, PelsBaseActivity에서의 적용 방식을 정리한 문서입니다.

---

## 개요

- **목표**: MainActivity·LoginActivity 등 모든 화면에서 상단 상태바·하단 네비게이션 바 영역을 침범하지 않고, 콘텐츠가 해당 영역 안쪽에만 표시되도록 한다.
- **구현**: `PelsBaseActivity`에서 루트 뷰에 **`fitsSystemWindows`** 를 코드로 공용 적용하고, Status Bar 색상은 `PelsStatusBarUtil`로 파란색(`#1976D2`)을 적용한다.
- **레이아웃**: 각 Activity 레이아웃 XML에 `android:fitsSystemWindows="true"` 를 넣지 않아도 되며, 베이스에서 루트 뷰에 코드로 적용한다.

---

## 1. PelsBaseActivity 공용 처리

**위치:** `src/main/java/com/pels/mobile/base/PelsBaseActivity.kt`

### 1.1 onCreate 흐름

```
applyPortraitOrientation()
  → onActivityCreate(savedInstanceState)   // 하위에서 setContentView 등 수행
  → applyStatusBarStyle()                 // 상태바 파란색·아이콘
  → applySystemWindowInsetsToRoot()       // 루트에 fitsSystemWindows 적용
```

- **중요**: 콘텐츠는 반드시 **`onActivityCreate()`** 에서 설정한다. `onCreate()` 에서 `setContentView` 를 호출하면 `applyStatusBarStyle()` / `applySystemWindowInsetsToRoot()` 시점에 루트가 없어 공용 적용이 되지 않는다.

### 1.2 applySystemWindowInsetsToRoot()

| 항목 | 내용 |
|------|------|
| 역할 | 루트 콘텐츠 뷰에 `android:fitsSystemWindows` 를 **코드로** 공용 적용 |
| 동작 | `ViewCompat.setFitsSystemWindows(root, true)` + `ViewCompat.requestApplyInsets(root)` |
| API | 모든 API 레벨에서 동작 |
| 비활성화 | 하위 Activity에서 `override fun applySystemWindowInsetsToRoot() {}` 로 빈 구현 시 비활성화 가능 |

- 레이아웃 XML에 `android:fitsSystemWindows="true"` 를 넣지 않아도, 베이스에서 루트 뷰를 찾아 위 설정을 적용한다.

---

## 2. Status Bar(상단 Notification 영역) 색상

- **색상**: 파란색 `#1976D2` (`R.color.status_bar_main`). 흰색 배경과 구분되도록 사용.
- **적용**: `PelsStatusBarUtil.applyMainStyle(activity)` 가 `PelsBaseActivity.applyStatusBarStyle()` 에서 호출된다.

### 2.1 버전별 동작

| API | 동작 |
|-----|------|
| API 34 이하 | `window.statusBarColor` 로 배경색 설정 |
| API 35 이상 | edge-to-edge 설정 후, content 상단에 **상태바 높이만큼의 색상 뷰**를 **마지막 자식**으로 추가하여 루트 위에 그려지도록 함 (파란색이 보이도록) |

- API 35+ 에서는 `PelsStatusBarUtil` 이 `WindowCompat.setDecorFitsSystemWindows(window, false)` 를 사용하고, content 에 인셋 리스너를 걸어 상단에 파란 뷰를 추가한다. 이 뷰는 **마지막 자식**으로 넣어 흰색 루트에 가려지지 않게 한다.
- 적용 순서가 **onActivityCreate() 이후** 이므로, 그 시점에는 이미 루트가 설정되어 있어 색상 뷰가 올바르게 추가된다.

자세한 내용은 `docs/STATUSBAR.md` 를 참고한다.

---

## 3. LoginActivity 특수 사항

### 3.1 콘텐츠 설정 시점

- **onActivityCreate()** 에서 `setContentView`·바인딩·`setupObservers()`·`setupUI()` 를 수행한다.
- 이렇게 해야 `applyStatusBarStyle()` / `applySystemWindowInsetsToRoot()` 가 올바른 루트를 대상으로 동작한다.

### 3.2 DEBUG / Release 하단 표시

| 모드 | 하단 표시 |
|------|-----------|
| **DEBUG** | 이미지 비표시, **「개발전용 모드」** 문구만 표시 |
| **Release** | 기존 하단 이미지(`ivBottomLogo`) 표시 |

- 분기: `PelsGlobalConfig.isDebugBuild()` 사용 (`BuildConfig.DEBUG` 대신 전역 설정 사용).
- 문자열: `R.string.login_debug_mode_label` (「개발전용 모드」).

---

## 4. 테스트 전용 Activity (PelsTestBaseActivity)

**위치:** `src/main/java/com/pels/mobile/test/PelsTestBaseActivity.kt`

- `PelsBaseActivity` 를 상속하며, 테스트 화면 공통 동작을 제공한다.
- **툴바 공용**: `setupTestToolbar(toolbar, title)` 로 `setSupportActionBar` + 업 버튼 + 타이틀을 한 번에 적용한다. 각 테스트 Activity 에서 `setSupportActionBar(binding.toolbar)` 및 `supportActionBar?.apply { ... }` 대신 이 메서드 한 번 호출로 통일한다.

---

## 5. 관련 파일 요약

| 구분 | 경로 |
|------|------|
| 베이스 Activity | `src/main/java/com/pels/mobile/base/PelsBaseActivity.kt` |
| Status Bar 유틸 | `src/main/java/com/pels/mobile/utils/PelsStatusBarUtil.kt` |
| 테스트 베이스 | `src/main/java/com/pels/mobile/test/PelsTestBaseActivity.kt` |
| 빌드 모드 분기 | `com.pels.mobile.config.PelsGlobalConfig.isDebugBuild()` |
| 상태바 색상 리소스 | `res/values/colors.xml` (`status_bar_main`) |
| 로그인 레이아웃 | `res/layout/activity_login.xml` (루트에 fitsSystemWindows 불필요) |
| 메인 레이아웃 | `res/layout/activity_main.xml` (루트에 fitsSystemWindows 불필요) |

---

## 6. 참고

- **fitsSystemWindows** 를 코드로 적용하면, 시스템이 루트 뷰에 상·하단 인셋을 전달하고, 뷰가 이를 반영해 콘텐츠가 시스템 바 영역을 침범하지 않도록 한다.
- 새 Activity 를 추가할 때는 **콘텐츠 설정을 `onActivityCreate()` 에서 수행**하면, 별도 XML 수정 없이 베이스의 시스템 창·상태바 공용 적용이 자동으로 적용된다.
