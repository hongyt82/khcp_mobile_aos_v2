# Navigation Drawer (좌측 사이드 메뉴)

pels_mobile_aos 메인 화면의 좌측 사이드 메뉴는 Android 표준 **Navigation Drawer** 동작을 사용하며, 드로어 내부 UI는 커스텀 레이아웃(`layout_sidebar_menus.xml`)으로 구성되어 있다.

---

## 1. 구조 요약

| 구분 | 설명 |
|------|------|
| **컨테이너** | `androidx.drawerlayout.widget.DrawerLayout` (`activity_api_main.xml` 루트) |
| **메인 영역** | 첫 번째 자식 — 헤더 + `contentContainer`(Fragment) + 푸터, **항상 전체 너비** |
| **드로어** | 두 번째 자식 — `layout_gravity="start"`, 고정 너비 280dp, **메인 위에 겹쳐서 슬라이드** |
| **사이드 메뉴 UI** | `res/layout/layout_sidebar_menus.xml` (Data Binding + `MainViewModel`) |

---

## 2. 동작

- **최초 앱 기동 시**  
  - 작업 정보 화면(WorkInfoFragment) 노출  
  - 좌측 드로어 **열린 상태**로 진입 (현재 작업 정보 노출)

- **드로어 표시 방식**  
  - 메인 콘텐츠는 **밀리지 않음**  
  - 드로어가 메인 영역 **위에 겹쳐서** 좌측에서 슬라이드 인/아웃 (Navigation Drawer 기본 동작)

- **메뉴 또는 "현재 작업 정보" 선택 시**  
  - 해당 화면으로 전환  
  - 드로어 **자동 닫힘** → 메인 영역이 **전체 너비**로 표시

- **헤더 토글 버튼**  
  - 클릭 시 드로어 열기/닫기

- **백키**  
  - 드로어가 열려 있으면 드로어만 닫고, 닫혀 있으면 앱 종료 확인 다이얼로그

---

## 3. 관련 파일

| 파일 | 역할 |
|------|------|
| `res/layout/activity_main.xml` | `DrawerLayout` 루트, 메인 영역·드로어 구조, `layout_sidebar_menus` include |
| `res/layout/layout_sidebar_menus.xml` | 드로어 내부 메뉴 UI (현재 작업 정보, 문서검색, 내 문서, 오더검색, 기타양식) |
| `MainActivity.kt` | `setupDrawer()`, 최초 `openDrawer`, 메뉴/작업정보 선택 시 `closeDrawer`, 백키 처리 |
| `MainViewModel.kt` | 메뉴 라벨·헤더 상태·확장 플래그·`onMenuSelected` / `onShowWorkInfoClicked` 등 |

---

## 4. MainActivity 드로어 제어

```kotlin
// 최초 기동 시 드로어 열기
binding.drawerLayout.openDrawer(GravityCompat.START)

// 토글 버튼: 열려 있으면 닫기, 닫혀 있으면 열기
binding.btnToggleSidebar.setOnClickListener { ... }

// 메뉴 선택 / 현재 작업 정보 선택 시 드로어 닫기
binding.drawerLayout.closeDrawer(GravityCompat.START)

// 백키: 드로어 열림 시 드로어만 닫기
if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
    binding.drawerLayout.closeDrawer(GravityCompat.START)
} else {
    showExitDialog()
}
```

---

## 5. 레이아웃 파일명

- **사이드 메뉴 레이아웃**: `layout_sidebar_menus.xml`  
- `activity_api_main.xml` 에서 `layout="@layout/layout_sidebar_menus"` 로 include  
- Data Binding 생성 클래스: `LayoutSidebarMenusBinding`
