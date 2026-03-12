# 키보드 내리기 (공통 동작)

이름/문서번호 검색 등으로 올라온 소프트 키보드는 **좌측 네비게이션 드로어가 열릴 때**와 **다른 화면으로 이동할 때** 공통으로 내려가도록 적용되어 있다.

---

## 1. 요약

| 구분 | 설명 |
|------|------|
| **유틸** | `com.pels.mobile.utils.ImeUtils.hideKeyboard(Activity)` |
| **적용 위치** | `PelsMainActivity` (드로어·화면 전환·백키 처리 시) |
| **목적** | 드로어 열림 시·다른 쪽으로 이동 시 키보드가 화면을 가리지 않도록 함 |

---

## 2. 키보드가 내려가는 경우

- **좌측 네비게이션 드로어가 열릴 때**
  - 헤더 햄버거 버튼으로 드로어를 열기 **직전**에 `hideKeyboard` 호출
  - `DrawerLayout.DrawerListener.onDrawerOpened` 에서도 호출 (다른 경로로 드로어가 열린 경우 대비)

- **다른 화면으로 이동할 때**
  - **사이드바 메뉴 선택** (운영절차서·지침서·협력사절차서·도면 등) → 메뉴 전환 전 `hideKeyboard`
  - **현재 작업 정보** 선택 → 작업 정보 화면 전환 전 `hideKeyboard`
  - **운영절차서 리스트 → 상세** (`showOperatingDocDetail`) → 상세 전환 전 `hideKeyboard`
  - **백키**로 드로어를 닫을 때 → `hideKeyboard` 후 닫기
  - **백키**로 Fragment를 pop 할 때 (상세 → 리스트 등) → `hideKeyboard` 후 pop

---

## 3. ImeUtils

**경로:** `com.pels.mobile.utils.ImeUtils`

| 메서드 | 설명 |
|--------|------|
| `hideKeyboard(activity: Activity)` | 소프트 키보드를 내린다. `currentFocus` 또는 `window.decorView` 의 window token 으로 `InputMethodManager.hideSoftInputFromWindow` 호출 후 포커스 해제. |
| `attachSearchAction(editText, onSearch)` | EditText 에서 키보드 "검색" 액션(IME_ACTION_SEARCH) 시 콜백 실행. (기존 기능) |

다른 Activity/Fragment 에서도 키보드를 내려야 할 때는 `ImeUtils.hideKeyboard(activity)` 를 호출하면 된다.

---

## 4. 관련 파일

| 파일 | 역할 |
|------|------|
| `src/main/java/com/pels/mobile/utils/ImeUtils.kt` | `hideKeyboard(Activity)`, `attachSearchAction` 정의 |
| `src/main/java/com/pels/mobile/PelsMainActivity.kt` | `setupDrawer()` 에서 드로어 열기 직전·`DrawerListener.onDrawerOpened` 에서 호출, `observeViewModel`·`showOperatingDocDetail`·`setupBackPressed` 에서 화면 전환/백키 시 호출 |

---

## 5. MainActivity 연동 위치

```kotlin
// 드로어 토글: 열기 직전
ImeUtils.hideKeyboard(this)
binding.drawerLayout.openDrawer(GravityCompat.START)

// DrawerListener: 드로어가 열린 뒤 (다른 경로로 열린 경우 대비)
override fun onDrawerOpened(drawerView: View) {
    ImeUtils.hideKeyboard(this@PelsMainActivity)
}

// 메뉴 선택 / 현재 작업 정보 선택 시
ImeUtils.hideKeyboard(this)
fragmentNavigator.showMenu(menuType)  // 또는 showWorkInfo()

// 운영절차서 상세로 이동 시
fun showOperatingDocDetail(docItem: OperatingDocItem) {
    ImeUtils.hideKeyboard(this)
    fragmentNavigator.showOperatingDocDetail(docItem)
}

// 백키: 드로어 닫기 또는 BackStack pop 전
ImeUtils.hideKeyboard(this@PelsMainActivity)
binding.drawerLayout.closeDrawer(...)  // 또는 fragmentNavigator.popBackStack()
```
