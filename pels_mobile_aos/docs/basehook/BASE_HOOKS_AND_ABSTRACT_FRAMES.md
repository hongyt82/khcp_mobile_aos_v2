## Base Hook / Abstract Frame 가이드 (pels_mobile_aos)

이 문서는 `pels_mobile_aos` 프로젝트에서 공통으로 사용하는 **추상 프레임(베이스 클래스, 인터페이스)** 과  
각 Activity, Fragment, Dialog, 리스트 등이 이를 **어떻게 상속/확장하고, 어떤 훅(hook)을 언제 쓰는지**를 정리합니다.

---

### 1. Activity 베이스: PelsBaseActivity

경로: `com.pels.mobile.base.PelsBaseActivity`

- **역할**
  - 모든 Activity 의 공통 동작(세로 고정, StatusBar 스타일, 시스템 인셋 처리)을 담당.
  - 실제 로직은 `onActivityCreate/onActivityStart/...` 와 같은 **커스텀 훅 메서드**에서 구현.
- **핵심 훅**
  - `protected open fun onActivityCreate(savedInstanceState: Bundle?)`
  - `protected open fun onActivityStart()`
  - `protected open fun onActivityResume()`
  - `protected open fun onActivityPause()`
  - `protected open fun onActivityStop()`
  - `protected open fun onActivityDestroy()`
- **상속 시 패턴**
  - 기존 `onCreate` 를 override 하기보다는, `onActivityCreate` 에서 레이아웃/바인딩/초기화를 한다.
  - 세션/네트워크 체크는 `onActivityStart` 나 `onActivityResume` 쪽에서 구현.
  - 특별한 이유가 없다면 `applyPortraitOrientation/applyStatusBarStyle/applySystemWindowInsetsToRoot` 는 그대로 둔다.

> 새 Activity 를 만들 때는 **무조건 PelsBaseActivity 상속**을 기준으로 시작하고,  
> onActivityCreate 안에서만 화면 초기화를 작성하는 것이 기본 패턴입니다.

---

### 2. 테스트 Activity 베이스: PelsTestBaseActivity

경로: `com.pels.mobile.test.PelsTestBaseActivity`

- **역할**
  - 테스트 전용 Activity 의 상태바/시스템 인셋 정책을 일반 화면과 다르게 설정.
  - `setupTestToolbar` 로 테스트용 공통 Toolbar(ActionBar)를 손쉽게 구성.
- **핵심 훅/메서드**
  - `override fun applySystemWindowInsetsToRoot()` → 테스트 화면에서는 기본 인셋 보정 비활성화.
  - `override fun applyStatusBarStyle()` → lime 계열 StatusBar 색상 및 아이콘 모드 설정.
  - `override fun onCreate(...)` 내부에서 `WindowCompat.setDecorFitsSystemWindows(window, true)` 호출.
  - `protected fun setupTestToolbar(toolbar: Toolbar, title: CharSequence? = null)`
- **상속 시 패턴**
  - `PelsTestBaseActivity` 상속 → `onActivityCreate` 에서 레이아웃 inflate + `setupTestToolbar(...)` 호출.
  - 업 버튼 동작은 `onSupportNavigateUp()` override 로 처리.

> 디버그/QA 용 테스트 화면은 전부 `PelsTestBaseActivity` 를 상속하도록 통일되어 있습니다.

---

### 3. Fragment Task 전략 훅: PelsFragmentTaskStrategy

경로: `com.pels.mobile.manager.task.PelsFragmentTaskStrategy`

- **역할**
  - Fragment(섹션) 별로 “앱 종료 / 앱 내 초기화 / 백그라운드 전환 / 프로세스 재시작” 시 수행할 전략을 정의.
  - `PelsMainFragmentNavigator` 가 앱 종료/초기화 시 캐시된 Fragment 들을 순회하며 이 인터페이스를 호출.
- **핵심 메서드 (기본 default 구현 제공)**
  - `fun onAppExitConfirmed()`  
    → 앱 종료 다이얼로그에서 “확인”을 눌렀을 때. 리스트/검색 상태 등을 초기화.
  - `fun onInAppExitOrReset()`  
    → 앱 내 종료/초기화(로그아웃, 세션 만료 등) 직전에 호출.
  - `fun onEnterBackground()`  
    → 앱이 백그라운드로 갈 때 호출. 필요한 경우 일부 상태만 정리.
  - `fun onProcessNewStart()`  
    → 프로세스가 새로 시작된 직후 호출. 보통은 no-op.
- **상속 시 패턴**
  - 상태 초기화가 필요한 메뉴 Fragment (예: `PelsOperatingFragment`) 는 `PelsFragmentTaskStrategy` 를 함께 구현.
  - 필요한 메서드만 override 하고, 나머지는 기본 no-op 유지.
  - `PelsMainFragmentNavigator.notifyAppExitConfirmed/notifyInAppExitOrReset` 호출에 의해 자동으로 연계된다.

> “앱 종료/로그아웃/세션 만료 시 이 Fragment는 무엇을 초기화해야 하나?” 를  
> 코드 레벨로 명시하는 프레임이 바로 `PelsFragmentTaskStrategy` 입니다.

---

### 4. Fragment 정적 참조 해제 훅: PelsFragmentStaticRefReleasable + PelsFragmentCleanup

경로:

- `com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable`
- `com.pels.mobile.manager.lifecycle.PelsFragmentCleanup`

- **문제 배경**
  - 일부 Fragment 는 `companion object` 에 `instance` 나 캐시 맵을 들고 있어 메모리 누수 위험이 있다.
  - 앱 종료/화면 제거 시 이 정적 참조를 해제하지 않으면 GC가 되지 않는다.
- **인터페이스 역할**
  - `PelsFragmentStaticRefReleasable`:
    - `fun releaseStaticRefOnDestroy()`
    - `fun releaseStaticRefOnDetach(isRemoving: Boolean) {}`
  - Fragment 가 이 인터페이스를 구현하면, `PelsFragmentCleanup` 이 생명주기 시점에 위 메서드를 호출.
- **PelsFragmentCleanup 역할**
  - 정적 진입점: `onDetach(fragment: Fragment)`, `onDestroy(fragment: Fragment)`
  - `fragment is PelsFragmentStaticRefReleasable` 이면:
    - `onDetach`: `releaseStaticRefOnDetach(isRemoving)` 호출
    - `onDestroy`: `releaseStaticRefOnDestroy()` 호출
  - 모든 호출은 `PelsLogTags.GC_CLEANUP` 로그로 남아 디버깅 시 확인 가능.
- **상속 시/적용 시 패턴**
  - 단일 인스턴스 패턴을 쓰는 Fragment 예:
    - `companion object { @Volatile private var instance: FooFragment? = null; fun getInstance(): FooFragment = ... }`
  - 이 Fragment 는 `PelsFragmentStaticRefReleasable` 구현 후:
    - `override fun releaseStaticRefOnDestroy() { if (instance === this) instance = null }`
    - (선택) `override fun releaseStaticRefOnDetach(isRemoving: Boolean) { if (isRemoving && instance === this) instance = null }`
  - 그리고 생명주기에서:
    - `override fun onDetach() { super.onDetach(); PelsFragmentCleanup.onDetach(this) }`
    - `override fun onDestroy() { super.onDestroy(); PelsFragmentCleanup.onDestroy(this) }`

> 요약하면, “정적 참조/캐시를 쓰는 Fragment 는 반드시  
> `PelsFragmentStaticRefReleasable` + `PelsFragmentCleanup` 콤보를 통해 정리 훅을 구현해야 한다” 입니다.

---

### 5. DialogFragment 베이스: PelsDialogFragmentBase

경로: `com.pels.mobile.base.PelsDialogFragmentBase`

- **역할**
  - DialogFragment 의 윈도우 설정(크기, 위치, 배경)을 공통으로 처리.
  - GC/메모리 해제 관점에서 `onDestroyView/onDestroy` 시점 로그 및 `PelsFragmentCleanup` 연계를 제공.
- **핵심 훅**
  - `protected open fun onSetupWindow(window: Window)`
    - 기본: 가로 90%(최소 320dp), 세로 최대 85%, 중앙 정렬, 흰 배경.
    - 키보드 대응이나 전체 화면 다이얼로그 등 추가 설정은 여기 override.
- **정리 훅**
  - `onDestroyView` 에서 GC 로그 출력 (binding 해제는 하위 클래스 책임).
  - `onDestroy` / `onDetach` 에서 `PelsFragmentCleanup` 호출 → 정적 참조 해제와 연결.
- **상속 시 패턴**
  - 새 DialogFragment 는 `PelsDialogFragmentBase` 상속.
  - view binding 을 사용할 경우:
    - `_binding` 필드를 두고, `onDestroyView` 에서 `_binding = null` 처리.
  - 윈도우 커스터마이징이 필요하면 `onSetupWindow` override.

---

### 6. 리스트/식별 리스트 베이스 (간단 언급)

이 문서의 초점은 Activity/Fragment/수명주기 훅이지만,  
리스트도 유사한 “추상 프레임 + 공통 훅” 패턴을 사용합니다.

- `com.pels.mobile.adapters.base.PelsListAdapterBase`
- `com.pels.mobile.adapters.base.PelsIdentifiedListAdapterBase`
- `com.pels.mobile.viewmodel.PelsIdentifiedListViewModel`

이들은 **리스트 아이템 식별, 선택/필터/정렬, DiffUtil 연동** 등을 베이스에서 처리하고,  
화면 쪽에서는 콜백(onItemClick, onSelectionChanged 등)만 구현하는 패턴입니다.

자세한 내용은 `views/LIST_ADAPTER.md`, `views/IDENTIFIED_LIST.md` (존재 시)를 참고해 주세요.

---

### 7. 새 요소를 만들 때 “어디에 훅을 걸어야 할지” 빠르게 결정하는 법

1. **Activity 인가?**
   - → `PelsBaseActivity` (실사용) 또는 `PelsTestBaseActivity` (테스트) 상속.
   - 화면 초기화는 `onActivityCreate`, 세션/상태 업데이트는 `onActivityStart/onActivityResume`.
2. **Fragment 인가?**
   - 단일 인스턴스/캐시 맵을 쓴다면 → `PelsFragmentStaticRefReleasable` 구현 + `PelsFragmentCleanup` 호출.
   - 앱 종료/로그아웃 시 상태 초기화 필요 → `PelsFragmentTaskStrategy` 구현.
3. **DialogFragment 인가?**
   - → `PelsDialogFragmentBase` 상속.
   - 윈도우 설정은 `onSetupWindow`, 정리/GC는 기본 구현 + (필요 시) `PelsFragmentStaticRefReleasable`.
4. **리스트/어댑터 인가?**
   - → `PelsListAdapterBase` / `PelsIdentifiedListAdapterBase` / 관련 ViewModel 사용 여부 확인.

이 베이스 훅들을 따르면, **수명주기/정리/Task 전략이 한 곳에 모이기 때문에**  
새 기능을 추가하는 작업자가 “어디를 override 해야 하는지” 직관적으로 따라갈 수 있습니다.

