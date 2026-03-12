# Fragment 섹션별 Task 전략 프레임 (PelsFragmentTaskStrategy · PelsTaskNavigator)

앱 종료·세션 만료·로그아웃 등 **태스크 단위 전환** 시  
Fragment 별로 어떤 상태를 어떻게 초기화할지 공통으로 다루기 위한 구조를 정리한 문서입니다.

---

## 1. 구성 개요

| 구분 | 경로 | 설명 |
|------|------|------|
| **전략 인터페이스** | `manager/task/PelsFragmentTaskStrategy.kt` | Fragment 섹션별 Task 전략 훅(onAppExitConfirmed 등) |
| **Activity → Login 이동 유틸** | `manager/task/PelsTaskNavigator.kt` | `startLoginAndClearTask`, `clearTaskAndStart` 등 Task 단위 이동 |
| **Fragment Stack 관리** | `manager/PelsFragmentStackManager.kt` | 메뉴별 단일 인스턴스 Fragment 캐시 + show/hide, replace+BackStack |
| **Main 전환 허브** | `manager/PelsMainFragmentNavigator.kt` | 메뉴 전환·상세 진입 + Task 전략 알림(notifyAppExitConfirmed 등) |
| **적용 예 (운영절차서)** | `fragments/menu/PelsOperatingFragment.kt` | onAppExitConfirmed/onInAppExitOrReset 구현 + 리스트 초기화 |
| **앱 진입 Activity** | `PelsMainActivity.kt` | 앱 종료 다이얼로그, 세션 만료 시 TaskNavigator 호출 및 전략 알림 |

핵심 아이디어:

- **Activity/Task 흐름** (`finish`, Login 으로 이동 등)은 `PelsTaskNavigator` 에서 공통 처리.
- **각 메뉴 섹션(Fragment)의 상태 초기화/복원 전략**은 `PelsFragmentTaskStrategy` 인터페이스로 분리.
- `PelsMainFragmentNavigator` 가 두 레이어를 이어 주며, MainActivity 에서는 Navigator API 만 호출.

---

## 2. PelsFragmentTaskStrategy – 섹션별 전략 인터페이스

```kotlin
```1:41:pels_mobile_aos/src/main/java/com/pels/mobile/task/PelsFragmentTaskStrategy.kt
interface PelsFragmentTaskStrategy {

    /**
     * 사용자가 "앱 종료" 확인을 눌렀을 때 호출된다.
     * 해당 섹션의 리스트·검색 결과 등 세션 상태를 초기화하여,
     * 다음 진입 시 "문서검색 전" 초기 화면이 보이도록 할 수 있다.
     */
    fun onAppExitConfirmed() {}

    /**
     * 앱 내 종료/초기화(예: 로그아웃, 세션 만료)로 로그인 화면으로 이동하기 직전에 호출된다.
     * 해당 섹션의 상태를 초기화할 때 사용한다.
     */
    fun onInAppExitOrReset() {}

    /**
     * 앱이 백그라운드로 갈 때 호출된다.
     * 상태 유지가 기본이면 no-op, 일부만 해제하려면 override.
     */
    fun onEnterBackground() {}

    /**
     * 프로세스가 새로 시작된 직후(Activity 재생성 등) 호출된다.
     * 보통은 ViewModel이 새로 생성되므로 override 불필요.
     */
    fun onProcessNewStart() {}
}
```

### 2.1 언제 쓰는가?

- 앱 종료 다이얼로그에서 **"확인"** 을 눌렀을 때
- 세션 만료/로그아웃 등으로 Login 으로 돌아가기 직전에
- 향후 필요 시: 앱이 백그라운드로 갈 때 일부 섹션만 상태를 지우고 싶을 때

예를 들어, **운영절차서 화면**은 앱 종료 시:

- 기존 검색 결과 리스트를 비우고
- “문서검색이후 리스트가 표기됩니다.” 초기 메시지로 되돌리고
- 필터/정렬 UI 를 초기화해야 합니다.

이 처리를 Fragment 내부에서만 알고 있게 하고,  
Activity는 “앱이 종료된다”는 사실만 알려주도록 분리하는 것이 이 인터페이스의 목적입니다.

---

## 3. PelsTaskNavigator – Activity/Task 이동 유틸

```kotlin
```12:40:pels_mobile_aos/src/main/java/com/pels/mobile/task/PelsTaskNavigator.kt
object PelsTaskNavigator {

    /**
     * 현재 태스크를 비우고 [targetClass] 를 루트로 새로 시작한 뒤 현재 Activity 종료.
     * (백 키로 이전 화면 복귀 불가)
     *
     * @param beforeStart startActivity 전에 실행할 작업 (예: 세션 초기화)
     * @param intentExtras Intent 에 putExtra 등 추가 (선택)
     */
    fun clearTaskAndStart(
        activity: Activity,
        targetClass: Class<out Activity>,
        beforeStart: (() -> Unit)? = null,
        intentExtras: (Intent.() -> Unit)? = null
    ) { ... }

    /**
     * 세션 초기화 후 Login 화면을 루트로 태스크를 비우고 이동. 현재 Activity 종료.
     * 세션 만료·로그아웃 등에서 사용.
     */
    fun startLoginAndClearTask(activity: Activity) {
        PelsSessionTimeoutHandler.getInstance(activity).clearSession()
        clearTaskAndStart(activity, PelsLoginActivity::class.java)
    }
```

핵심 메서드:

- **`startLoginAndClearTask`**
  - 세션 정보를 `PelsSessionTimeoutHandler.clearSession()` 으로 지우고
  - `Intent.FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK` 로 LoginActivity 를 루트로 다시 시작
  - 현재 Activity 는 `finish()`
- **`clearTaskAndStart`**
  - Login 이 아닌 다른 Activity 를 루트로 재시작할 때 사용 (예: 인트로 → 메인)
- 그 외 `startAndFinish` / `startClearTop` / `startNewTask` / `startSingleTop` / `startNoHistory`
  - 일반적인 Activity 전환 시 공통으로 쓸 수 있는 유틸

자세한 Intent 플래그 설명은 기존 [`TASK_NAVIGATION.md`] 가이드와 동일하며,  
이 문서는 **TaskNavigator + Fragment 전략 훅을 함께 쓸 때의 흐름**에 초점을 둡니다.

---

## 4. PelsMainFragmentNavigator – 메뉴 전환 + 전략 훅 연결

```kotlin
```21:73:pels_mobile_aos/src/main/java/com/pels/mobile/manager/PelsMainFragmentNavigator.kt
class PelsMainFragmentNavigator(
    fragmentManager: FragmentManager,
    containerId: Int
) {
    private val stackManager = PelsFragmentStackManager(fragmentManager, containerId)

    // 메뉴 전환
    fun showMenu(menuType: PelsMenuType) {
        val tag = PelsMainFragmentRegistry.Tags.Menu.forMenu(menuType)
        val fragment = stackManager.getOrPutCached(tag) {
            PelsMainFragmentRegistry.createFragmentForMenu(menuType)
        }
        stackManager.showFragment(tag, fragment)
    }
    ...
    // ----- Fragment Task 전략 (앱 종료 / 앱 내 초기화 등) -----

    /** 캐시된 Fragment 중 [PelsFragmentTaskStrategy] 구현체에 앱 종료 확인 알림 */
    fun notifyAppExitConfirmed() {
        stackManager.getCachedFragments().values.forEach {
            (it as? PelsFragmentTaskStrategy)?.onAppExitConfirmed()
        }
    }

    /** 캐시된 Fragment 중 [PelsFragmentTaskStrategy] 구현체에 앱 내 종료/초기화 알림 */
    fun notifyInAppExitOrReset() {
        stackManager.getCachedFragments().values.forEach {
            (it as? PelsFragmentTaskStrategy)?.onInAppExitOrReset()
        }
    }
}
```

포인트:

- `PelsFragmentStackManager` 가 **메뉴별 단일 인스턴스 Fragment** 를 캐시하고 show/hide 로 전환.
- `getCachedFragments()` 로 현재 캐시된 Fragment 들을 조회한 뒤,  
  `PelsFragmentTaskStrategy` 를 구현한 Fragment 에만 전략 훅을 호출.
- MainActivity 입장에서는 **“앱 종료 전 모든 섹션에 onAppExitConfirmed 알림”** 정도만 알고 있으면 된다.

---

## 5. MainActivity – 앱 종료 / 세션 만료 흐름

```kotlin
```53:59:pels_mobile_aos/src/main/java/com/pels/mobile/PelsMainActivity.kt
override fun onActivityStart() {
    // 세션 자동 로그아웃: 옵션 켜면 포그라운드 진입 시 만료 여부 확인 후 Login으로
    val sessionHandler = PelsSessionTimeoutHandler.getInstance(this)
    if (sessionHandler.isAutoLogoutEnabled() && sessionHandler.isSessionExpired()) {
        fragmentNavigator.notifyInAppExitOrReset()
        PelsTaskNavigator.startLoginAndClearTask(this)
    }
}
```

```kotlin
```136:147:pels_mobile_aos/src/main/java/com/pels/mobile/PelsMainActivity.kt
private fun showExitDialog() {
    PelsAppAlertDialog.showConfirm(
        context = this,
        titleRes = R.string.app_exit_title,
        messageRes = R.string.app_exit_message,
        onPositive = {
            fragmentNavigator.notifyAppExitConfirmed()
            finish()
        },
        onNegative = {}
    )
}
```

정리하면:

- **세션 만료 / 로그아웃 플로우**
  - `onActivityStart` 에서 세션 만료 감지
  - `fragmentNavigator.notifyInAppExitOrReset()` 으로 각 섹션에 “앱 내 종료/초기화” 알림
  - 이후 `PelsTaskNavigator.startLoginAndClearTask(this)` 로 LoginActivity 만 남기고 태스크 재시작
- **사용자 앱 종료(백키) 플로우**
  - 백키 → 드로어 닫힘 여부 확인 → 더 이상 BackStack 이 없으면 `showExitDialog()`
  - 다이얼로그에서 **확인** 누를 때 `fragmentNavigator.notifyAppExitConfirmed()` 호출
  - 각 섹션에서 필요한 상태를 지운 뒤, Activity `finish()`

---

## 6. 섹션(Fragment) 쪽 구현 예 – PelsOperatingFragment

운영절차서 화면(`PelsOperatingFragment`)은 리스트 초기화 전략을 다음과 같이 구현합니다.

```kotlin
```188:220:pels_mobile_aos/src/main/java/com/pels/mobile/fragments/menu/PelsOperatingFragment.kt
override fun onAppExitConfirmed() {
    viewModel.clearToInitialState()
    view?.let {
        if (::binding.isInitialized) {
            binding.includeFilterSortNotice.etFilterName.setText("")
            binding.includeFilterSortNotice.spinnerSort.setSelection(0)
        }
    }
}

override fun onInAppExitOrReset() {
    viewModel.clearToInitialState()
    view?.let {
        if (::binding.isInitialized) {
            binding.includeFilterSortNotice.etFilterName.setText("")
            binding.includeFilterSortNotice.spinnerSort.setSelection(0)
        }
    }
}

override fun onDetach() {
    super.onDetach()
    if (isRemoving) instance = null
}

override fun onDestroy() {
    super.onDestroy()
    // Activity 종료 등으로 Fragment 가 완전히 파괴될 때는 싱글톤 캐시를 항상 비워
    // 새 Activity 에서 반드시 새로운 인스턴스를 사용하도록 한다.
    if (instance === this) {
        instance = null
    }
}
```

여기서 ViewModel 의 `clearToInitialState()` 는 아래처럼 “검색 전” 상태로 돌려놓습니다.

```kotlin
```116:127:pels_mobile_aos/src/main/java/com/pels/mobile/viewmodel/PelsIdentifiedListViewModel.kt
/**
 * 리스트·필터·정렬·선택을 모두 초기화하여 "검색 전" 초기 화면 상태로 되돌린다.
 * 앱 종료 후 재진입, 앱 내 종료/초기화 등 Task 전략에서 호출한다.
 */
open fun clearToInitialState() {
    filterQuery = ""
    sortOption = null
    fullList = emptyList()
    _hasListFromApi.value = false
    _selectedIds.value = emptySet()
    _displayedList.value = emptyList()
}
```

결과:

- 앱을 종료하고 다시 로그인하면 운영절차서 화면이 항상  
  **“문서검색이후 리스트가 표기됩니다.”** 초기 상태로 시작.
- 세션 만료로 Login 으로 튕긴 뒤 다시 들어와도 같은 동작.

---

## 7. 새로운 섹션에 적용하는 작업 순서

예를 들어 “지침서 목록 Fragment” 등 다른 메뉴 화면에도 같은 전략을 적용하고 싶다면:

1. **Fragment 가 PelsFragmentTaskStrategy 구현**
   - `class GuideFragment : Fragment(), PelsFragmentTaskStrategy { ... }`
2. **전략 훅 구현**
   - `onAppExitConfirmed()` / `onInAppExitOrReset()` 안에서
     - ViewModel 의 `clearToInitialState()` 또는 섹션별 초기화 로직 호출
     - 필요 시 EditText / Spinner / 체크박스 등 UI 초기화
3. **PelsMainFragmentRegistry 에 메뉴 매핑 추가**
   - 이미 매핑되어 있다면 추가 작업 없음.
4. **테스트**
   - (1) 메뉴 진입 → 상태 변경(검색/필터 등)  
   - (2) 앱 종료 다이얼로그 → 확인 → 앱 재진입 → 초기 상태 확인  
   - (3) 세션 자동 로그아웃 옵션 ON → 유휴 시간 경과 후 재진입 → Login → 다시 메뉴 진입 시 초기 상태 확인

이렇게 하면, **Task 단위 전환(앱 종료/세션 만료)** 과  
**섹션별 상태 초기화 전략**을 깔끔하게 분리하면서 재사용할 수 있습니다.

---

## 8. 테스트 예시 (com.pels.mobile.test)

실제 적용 시 참고할 수 있도록 `com.pels.mobile.test` 패키지에 상황별 구현 예시가 포함되어 있다.

| 테스트 섹션 | 클래스 | 설명 |
|-------------|--------|------|
| **Fragment Task Strategy** | `PelsTestTaskStrategyActivity`, `TestTaskStrategyFragment` | PelsFragmentTaskStrategy 구현 예시. 목록 로드 후 "앱 종료 시뮬레이션", "앱 내 종료 시뮬레이션" 등 버튼으로 각 전략 훅 호출 → 리스트·필터·정렬 초기화 동작 확인 |
| **Task Navigator** | `PelsTestTaskNavigatorActivity` | PelsTaskNavigator 상황별 메서드 예시. clearTaskAndStart, startLoginAndClearTask, startAndFinish, startClearTop, startSingleTop, startNoHistory 버튼으로 각 전환 동작 확인 |

**진입 방법**: 디버그 빌드에서 로그인 화면 하단 로고 롱프레스 → 비밀번호 입력 → 테스트 모드 → "Fragment Task Strategy" 또는 "Task Navigator" 선택.

---

## 9. 요약

- **PelsTaskNavigator**: Activity/Task 레벨 이동(특히 Login 으로 태스크 비우기)을 한 곳에서 처리.
- **PelsFragmentTaskStrategy**: 각 메뉴 섹션(Fragment)이 “앱 종료/앱 내 종료/초기화” 에 어떻게 반응할지 정의.
- **PelsMainFragmentNavigator**:  
  - 메뉴 전환·상세 진입은 기존대로 처리  
  - 앱 종료/세션 만료 시에는 캐시된 Fragment 들에게 전략 훅을 전달하는 허브 역할.
- 이 구조를 따라가면 **작업자가 새 메뉴 화면을 만들 때도**  
  “전략 인터페이스 구현 + onAppExitConfirmed/onInAppExitOrReset 안에서 초기화만 작성” 하면 되므로  
  직관적으로 패턴을 재사용할 수 있습니다.

