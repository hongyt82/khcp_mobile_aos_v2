# 앱 종료 시 Fragment / Activity 인스턴스 정리

앱 종료(백키 → 종료 다이얼로그 확인 → `Activity.finish()`) 시 Fragment·Activity가 GC 및 객체 해제에 안정적으로 이어지도록 점검·수정한 내용을 정리한 문서입니다.

---

## 0. 공용 프레임 (GC 메모리 해제)

정적/캐시 참조 해제를 **한 곳에서 정의·관리**하고, 각 Fragment는 **동일한 방식으로만 연결**하면 되도록 공용화되어 있습니다.

| 구분 | 경로 | 역할 |
|------|------|------|
| **인터페이스** | `manager/lifecycle/PelsFragmentStaticRefReleasable.kt` | “무엇을 해제할지” 정의 (releaseStaticRefOnDestroy / releaseStaticRefOnDetach) |
| **진입점** | `manager/lifecycle/PelsFragmentCleanup.kt` | “언제 호출할지” 통일 (onDetach / onDestroy 시점) |

### 적용 방법 (직관적 4단계)

1. Fragment에 **`PelsFragmentStaticRefReleasable`** 구현
2. **`releaseStaticRefOnDestroy()`** 안에서: `instance = null` 또는 `removeFromCache(키)` 처리
3. **(선택)** **`releaseStaticRefOnDetach(isRemoving: Boolean)`** override: `isRemoving`일 때 위와 동일 해제 (조기 해제)
4. **onDetach() / onDestroy()** 마지막에 **`PelsFragmentCleanup.onDetach(this)`**, **`PelsFragmentCleanup.onDestroy(this)`** 호출

```kotlin
// 단일 인스턴스 예
override fun releaseStaticRefOnDestroy() {
    if (instance === this) instance = null
}
override fun releaseStaticRefOnDetach(isRemoving: Boolean) {
    if (isRemoving) instance = null
}
override fun onDetach() {
    super.onDetach()
    PelsFragmentCleanup.onDetach(this)
}
override fun onDestroy() {
    super.onDestroy()
    PelsFragmentCleanup.onDestroy(this)
}
```

```kotlin
// 캐시 맵 예 (PelsDocumentFragment / PelsPdfListFragment)
override fun releaseStaticRefOnDestroy() {
    removeFromCache(arguments?.getString(ARG_TYPE))  // 또는 parentTag 등
}
override fun releaseStaticRefOnDetach(isRemoving: Boolean) {
    if (isRemoving) removeFromCache(...)
}
// onDetach / onDestroy 에서 PelsFragmentCleanup 호출 동일
```

이렇게 하면 **해제 시점**은 공용 프레임이 담당하고, **해제 대상**만 각 Fragment에서 구현하면 되어 관리·추가 적용이 직관적입니다.

### 실행 로그로 확인 (GC 구역)

각 GC 해제 구역 실행 여부는 **디버그 빌드**에서 로그로 확인할 수 있다.

| 로그 태그 | 위치 | 로그 메시지 예 |
|-----------|------|-----------------|
| **PelsFragmentGC** | `PelsLogTags.GC_CLEANUP` | `[onDetach] fragment=PelsOperatingFragment isRemoving=false` |
| | `PelsFragmentCleanup.onDetach` | `[onDetach] fragment=PelsOperatingFragment releaseStaticRefOnDetach(invoked)` |
| | `PelsFragmentCleanup.onDestroy` | `[onDestroy] fragment=PelsOperatingFragment`, `releaseStaticRefOnDestroy(invoked)` |
| | `PelsDialogFragmentBase` | `[onDestroyView] dialogFragment=PelsOperatingSearchDialogFragment`, `[onDestroy] dialogFragment=...` |

- **Logcat 필터**: `PelsFragmentGC` 로 필터링하면 Fragment/DialogFragment 의 detach·destroy·정적 참조 해제 호출을 한 번에 확인 가능.
- **출력 조건**: `PelsAppLog` 가 디버그 빌드에서만 출력하므로, Release 빌드에서는 로그가 남지 않는다.

### 적용 예시·테스트 (PelsTestActivity)

테스트 모드 → **「GC 메모리 해제 (Activity / Fragment / DialogFragment 예시)」** 섹션에서 상황별 구현 예시와 동작을 확인할 수 있다.

| 구분 | 클래스 | 확인 내용 |
|------|--------|-----------|
| **Activity** | `PelsTestGcCleanupActivity` | onDestroy 시 `PelsFragmentGC` 로그 |
| **Fragment** | `TestGcCleanupFragment` | 정적 참조 + `PelsFragmentStaticRefReleasable` 구현, 종료 시 `releaseStaticRefOnDestroy(invoked)` 로그 |
| **DialogFragment** | `TestGcCleanupDialogFragment` | `onDestroyView` 에서 `_binding = null`, 베이스에서 Cleanup·로그 |

**테스트 순서**: 1) 화면 진입 → 2) 「DialogFragment 띄우기」 → 닫기 → Logcat 확인 → 3) 「Activity 종료」 또는 백키 → Logcat 에 Fragment/Activity 해제 로그 확인.

---

## 1. 점검 결과 요약

| 구분 | 상태 | 비고 |
|------|------|------|
| **Fragment 싱글톤 (단일 instance)** | ✅ 수정 반영 | `onDestroy()`에서 `instance = null` 처리 추가 (앱 종료 시 해제 보장) |
| **Fragment 캐시 맵 (instanceMap)** | ✅ 수정 반영 | `onDestroy()`에서 해당 키 제거하여 캐시 해제 |
| **PelsFragmentStackManager.fragmentCache** | ✅ 문제 없음 | Activity 인스턴스 멤버라 Activity 종료 시 함께 해제 |
| **ViewModel** | ✅ 문제 없음 | Activity/Fragment 스코프로 보유, 생명주기와 함께 해제 |
| **Activity 정리** | ✅ 문제 없음 | 정적 참조 없음, `finish()` 후 참조 사라지면 GC 대상 |
| **DialogFragment** | ✅ 적용됨 | 베이스에서 GC 로그·Cleanup 호출, 하위에서 binding=null (§1.1) |

### 1.1 DialogFragment GC·메모리 해제

- **PelsDialogFragmentBase**
  - `onDestroyView()` / `onDestroy()` / `onDetach()` 에서 [PelsLogTags.GC_CLEANUP] 로그 출력.
  - `onDestroy()` / `onDetach()` 마지막에 [PelsFragmentCleanup] 호출 → 정적 참조를 가진 DialogFragment는 [PelsFragmentStaticRefReleasable] 구현으로 동일 프레임 적용 가능.
- **하위 클래스 (예: PelsOperatingSearchDialogFragment)**
  - 정적 참조 없음: companion 에 상수만 보유 → 추가 해제 불필요.
  - **Binding**: `onDestroyView()` 에서 `super.onDestroyView()` 호출 후 `_binding = null` 필수 (뷰 참조 해제로 GC 가능). 이미 적용됨.

---

## 2. 앱 종료 흐름

1. 사용자: 백키 → (드로어/백스택 없을 때) 종료 다이얼로그 표시
2. `PelsMainActivity.showExitDialog()` → `PelsAppAlertDialog.showConfirm(..., onPositive = { ... })`
3. 사용자 "확인" 클릭 → `onPositive` 실행  
   - `fragmentNavigator.notifyAppExitConfirmed()`  
   - `finish()`
4. `Activity` 생명주기: `onPause` → `onStop` → `onDestroy`  
   - `FragmentManager`가 소유한 모든 Fragment에 `onDestroyView` → `onDestroy` → `onDetach` 호출

**중요**: Activity가 `finish()`로 종료될 때 Fragment에 대해 `isRemoving`이 반드시 true가 아니며, “이 Activity가 끝나는 중”인지로만 판단할 수 있습니다. 따라서 **싱글톤/캐시 해제는 `onDestroy()`에서 수행**하는 것이 안전합니다.

---

## 3. Fragment 싱글톤 해제 (단일 instance)

다음 Fragment는 `companion object` 내 `private var instance`로 단일 인스턴스를 유지합니다.  
앱 종료 시에도 확실히 해제되도록 **`onDestroy()`에서 `instance = null`** 을 수행합니다.

| Fragment | onDetach (기존) | onDestroy (추가) |
|----------|------------------|-------------------|
| PelsOperatingFragment | `isRemoving` 시 `instance = null` | `instance === this` 이면 `instance = null` |
| PelsGuideFragment | 동일 | 동일 |
| PelsOperatingDocDetailFragment | 동일 | 동일 |
| PelsDrawingFragment | 동일 | 동일 |
| PelsPartnerFragment | 동일 | 동일 |
| PelsWorkInfoFragment | 동일 | 동일 |

- **onDetach + isRemoving**: 메뉴 전환 등으로 해당 Fragment만 제거될 때 캐시 해제  
- **onDestroy**: Activity 전체가 종료될 때(앱 종료)에도 `isRemoving` 여부와 관계없이 해제

이렇게 하면 `instance` 정적 참조가 사라져, Fragment 및 그에 묶인 Activity 참조가 GC 대상이 됩니다.

---

## 4. Fragment 캐시 맵 해제 (instanceMap)

태그/타입별로 인스턴스를 보관하는 Fragment는 **`onDestroy()`에서 자신의 키를 맵에서 제거**합니다.

| Fragment | 캐시 | onDestroy 시 처리 |
|----------|------|-------------------|
| PelsDocumentFragment | `instanceMap[PelsMenuType.name]` | `removeFromCache(arguments?.getString(ARG_TYPE))` |
| PelsPdfListFragment | `instanceMap[tag]` | `removeFromCache(parentTag)` |

- 앱 종료 시: 각 Fragment가 `onDestroy()`에서 자신을 맵에서 제거 → 정적 맵이 Fragment를 더 이상 참조하지 않음 → GC 가능  
- 설정 변경 등으로 재생성 시: 다음 메뉴 진입 시 `getInstance()`가 새 인스턴스를 만들어 맵에 다시 넣음

---

## 5. 그 외 참조 점검

### 5.1 PelsFragmentStackManager.fragmentCache

- **타입**: 인스턴스 필드 `private val fragmentCache = mutableMapOf<...>()`
- **소유**: `PelsMainFragmentNavigator` → `PelsMainActivity.fragmentNavigator`
- **결론**: Activity가 소멸하면 navigator와 함께 fragmentCache 참조도 사라지므로, **추가 정리 불필요**.

### 5.2 ViewModel

- Activity: `by viewModels()` → Activity 스코프  
- Fragment: `by viewModels()` → Fragment 스코프  
- **결론**: 해당 Activity/Fragment가 destroy 되면 함께 정리되며, **정적 참조 없음**.

### 5.3 종료 다이얼로그 (PelsAppAlertDialog.showConfirm)

- `context`로 Activity를 넘기고, `onPositive`에서 `finish()` 호출.
- **결론**: 확인 클릭 직후 `finish()`가 호출되므로, 다이얼로그가 Activity를 오래 붙들 가능성은 낮음. 필요 시 `context.applicationContext` 사용을 검토할 수 있음 (테마/창 문맥 영향만 주의).

### 5.4 FragmentResult 리스너

- `setFragmentResultListener(..., viewLifecycleOwner, ...)` 사용.
- **결론**: `viewLifecycleOwner`로 등록되어 뷰 생명주기와 함께 자동 해제됨.

---

## 6. 적용 패턴 정리 (신규 Fragment 싱글톤 시)

**공용 프레임 사용** (위 §0 참고):

1. **단일 인스턴스 (instance 한 개)**  
   - `PelsFragmentStaticRefReleasable` 구현  
   - `releaseStaticRefOnDestroy()`: `if (instance === this) instance = null`  
   - `releaseStaticRefOnDetach(isRemoving)`: `if (isRemoving) instance = null`  
   - `onDetach()` / `onDestroy()` 마지막에 `PelsFragmentCleanup.onDetach(this)` / `onDestroy(this)` 호출

2. **타입/태그별 캐시 맵 (instanceMap)**  
   - `PelsFragmentStaticRefReleasable` 구현  
   - `releaseStaticRefOnDestroy()`: `removeFromCache(현재 키)`  
   - `releaseStaticRefOnDetach(isRemoving)`: `if (isRemoving) removeFromCache(현재 키)`  
   - 동일하게 `PelsFragmentCleanup` 호출

3. **Binding**  
   - `onDestroyView()`에서 `_binding = null` (이미 적용된 곳은 유지).

이렇게 하면 앱 종료 시 Fragment·Activity 인스턴스가 정적/캐시 참조에서 해제되어 GC가 안정적으로 동작합니다.
