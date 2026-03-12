# Status Bar 적용 가이드

앱 상단 Status Bar 색상·아이콘 스타일 적용 방식과 관련 파일을 정리한 문서입니다.

---

## 개요

- **Main/Login 화면**: 파란색 배경(`#1976D2`), 흰색 아이콘으로 통일.
- 테마만으로 반영되지 않는 기기를 위해 **코드에서 한 번 더 적용**하며, Android 15(API 35) 이상에서는 **edge-to-edge + 상단 뷰** 방식으로 색상을 표시합니다.

---

## 리소스·테마

### 색상

| 리소스 | 값 | 용도 |
|--------|-----|------|
| `R.color.status_bar_main` | `#1976D2` | Main/Login 화면 Status Bar 배경 |

- 정의: `res/values/colors.xml`

### 스타일

| 스타일 | 설명 |
|--------|------|
| `Theme.Pels` | 앱 기본 테마. Status Bar `#00008B`, `windowLightStatusBar=false` |
| `Theme.Pels.Main` | Main/Login 전용. `statusBarColor=@color/status_bar_main`, `windowLightStatusBar=false` |

- 정의: `res/values/styles.xml`
- Main/Login은 **테마 + 코드** 둘 다 적용해 기기별 미반영을 보완합니다.

---

## 유틸: `StatusBarUtil`

- 패키지: `com.pels.mobile.utils`
- 파일: `src/main/java/com/pels/mobile/utils/StatusBarUtil.kt`

### API

| 메서드 | 설명 |
|--------|------|
| `applyMainStyle(activity: AppCompatActivity)` | Main/Login용: `status_bar_main` 배경 + 흰색 아이콘 |
| `apply(activity, colorResId, lightStatusBarIcons)` | 리소스 색상 + 아이콘 밝기 지정 |
| `applyWithColor(activity, color, lightStatusBarIcons)` | 색상값(ARGB) + 아이콘 밝기 지정 |

### 아이콘 밝기

- `lightStatusBarIcons = false` → 흰색 아이콘 (어두운 배경용)
- `lightStatusBarIcons = true` → 검정 아이콘 (밝은 배경용)

### 버전별 동작

- **API 34 이하**: `window.statusBarColor`로 배경색 설정 (deprecated지만 사용, `@Suppress("DEPRECATION")`).
- **API 35 이상 (Android 15+)**: `window.statusBarColor`는 무시되므로  
  `WindowCompat.setDecorFitsSystemWindows(window, false)` 후, content 상단에 **Status Bar 높이만큼의 뷰**를 넣어 그 뷰의 배경색으로 표시.

---

## 적용 위치

| 화면 | 호출 |
|------|------|
| `MainActivity` | `onCreate`에서 `StatusBarUtil.applyMainStyle(this)` |
| `LoginActivity` | `onCreate`에서 `StatusBarUtil.applyMainStyle(this)` |

다른 Activity에서도 동일한 스타일이 필요하면 `StatusBarUtil.applyMainStyle(this)` 또는 `apply` / `applyWithColor`를 호출하면 됩니다.

---

## 관련 파일 요약

| 구분 | 경로 |
|------|------|
| 유틸 | `src/main/java/com/pels/mobile/utils/StatusBarUtil.kt` |
| 색상 | `src/main/res/values/colors.xml` (`status_bar_main`) |
| 스타일 | `src/main/res/values/styles.xml` (`Theme.Pels`, `Theme.Pels.Main`) |
| 사용처 | `MainActivity.kt`, `LoginActivity.kt` |
| 매니페스트 | `AndroidManifest.xml` (LoginActivity, MainActivity에 `Theme.Pels.Main` 적용) |

---

## 참고

- Android 15부터는 Status Bar 색상을 시스템에 직접 지정하는 API가 deprecated이며, edge-to-edge 레이아웃에서 **앱이 그리는 영역**으로 색을 표현하는 방식이 권장됩니다.
- 색상만 바꿀 때는 `colors.xml`의 `status_bar_main`만 수정하면, 테마와 `applyMainStyle()` 모두에 반영됩니다.
