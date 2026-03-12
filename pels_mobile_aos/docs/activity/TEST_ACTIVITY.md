# 테스트 전용 Activity

개발 단계에서 NetworkMonitor, DimensionUtils, ViewLayoutUtils 등 상황별 구성을 가시적으로 확인하기 위한 전용 화면입니다.

---

## 진입 방법

- **위치**: 로그인 화면(LoginActivity)
- **동작**: **하단 로고 이미지**(ivBottomLogo)를 **롱프레스** → 비밀번호 입력 다이얼로그 → 비밀번호 **daon123!** 입력 후 확인 → **테스트 목록(TestActivity)** 표시 → 섹션 선택 시 해당 테스트 전용 Activity로 이동
- **조건**: **디버그 빌드**에서만 동작 (`com.pels.mobile.utils.DebugUtils.isDebuggable` 기준, Release 빌드에서는 트리거 비활성화)

일반 사용자는 런처에서 앱을 켜도 로그인 화면만 보이며, 테스트 화면으로 가는 버튼/메뉴는 없습니다.

---

## 구성

- **진입점**: 비밀번호 통과 후 `TestActivity`(테스트 목록) → 섹션별 전용 Activity로 이동.
- **섹션당 하나의 Activity** 로 배치하여, 이후 테스트 항목 추가 시 새 Activity와 목록 버튼만 추가하면 됨.

| 구분 | 경로 |
|------|------|
| 베이스 | `PelsTestBaseActivity` (상태바·네비바 영역 미침범) |
| 목록(진입점) | `PelsTestActivity` / `activity_test.xml` |
| NetworkMonitor | `TestNetworkMonitorActivity` / `activity_test_network_monitor.xml` |
| DimensionUtils | `TestDimensionUtilsActivity` / `activity_test_dimension_utils.xml` |
| ViewLayoutUtils | `TestViewLayoutUtilsActivity` / `activity_test_view_layout_utils.xml` |
| Identified List | `PelsTestIdentifiedListActivity` / `activity_test_identified_list.xml` |
| Fragment Task Strategy | `PelsTestTaskStrategyActivity`, `TestTaskStrategyFragment` / `activity_test_task_strategy.xml` |
| Task Navigator | `PelsTestTaskNavigatorActivity` / `activity_test_task_navigator.xml` |
| 진입 로직 | `TestEntryTrigger` (attachTrigger, showTestEntryPasswordDialog) |
| 비밀번호 상수 | `GlobalConfig.TEST_ENTRY_PASSWORD` |
| 다이얼로그 | `AppAlertDialog.showPasswordInput` |
| Manifest | 위 Activity 모두 `android:exported="false"`, intent-filter 없음 |

- 런처 아이콘으로 실행 불가. 오직 로그인 화면에서 롱프레스로만 진입.
- 테스트 전용 Activity는 **PelsTestBaseActivity** 상속. 세로 고정·Status Bar 스타일은 BaseActivity 계승.
- **PelsTestBaseActivity**에서 `WindowCompat.setDecorFitsSystemWindows(window, true)` 로 상단 상태바·하단 네비게이션 바 영역을 앱이 차지하지 않도록 함.

---

## 테스트 화면 확장

새 테스트 섹션 추가 시:

1. `com.pels.mobile.test` 패키지에 `PelsTestBaseActivity`를 상속한 `TestXxxActivity` 및 전용 레이아웃 추가.
2. `AndroidManifest.xml`에 해당 Activity 등록 (`exported="false"`).
3. `TestActivity`의 `activity_test.xml`에 버튼(또는 항목) 추가 후, `onActivityCreate`에서 클릭 시 `startActivity(Intent(this, TestXxxActivity::class.java))` 연결.
