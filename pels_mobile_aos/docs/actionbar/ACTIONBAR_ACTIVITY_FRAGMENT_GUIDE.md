## Activity / Fragment ActionBar 구성 가이드 (pels_mobile_aos)

이 문서는 `pels_mobile_aos` 프로젝트에서 **Activity / Fragment 별 ActionBar(툴바)** 를 어떻게 선언·구성하는지,
현재 코드 기준으로 정리한 가이드입니다.

---

### 1. 공통 베이스: PelsBaseActivity

- 모든 실사용 Activity는 `com.pels.mobile.base.PelsBaseActivity` 를 상속합니다.
- 이 베이스는 **상태바 스타일 / 세로 고정 / 시스템 인셋 처리**를 담당하고,
  각 화면은 `onActivityCreate(savedInstanceState)` 에서 레이아웃과 툴바를 설정합니다.
- `PelsBaseActivity` 자체는 툴바를 직접 다루지 않으며, 각 Activity 에서 필요 시
  `setSupportActionBar(toolbar)` 를 호출하거나, 테스트 계열은 별도 베이스(`PelsTestBaseActivity`)를 사용합니다.

> 요약: **ActionBar 자체는 개별 Activity에서 설정**하고, 공통 시스템 영역/상태바 처리는 `PelsBaseActivity`가 담당합니다.

---

### 2. 테스트 전용: PelsTestBaseActivity 의 툴바 패턴

테스트 Activity 들은 모두 `com.pels.mobile.test.PelsTestBaseActivity` 를 상속하며,
이 베이스가 **테스트 전용 ActionBar 스타일과 설정 유틸**을 제공합니다.

- 상태바/시스템 인셋 정책:
  - `applySystemWindowInsetsToRoot()` 를 override 하여 **PelsBaseActivity 의 시스템 인셋 패딩을 비활성화**
  - `WindowCompat.setDecorFitsSystemWindows(window, true)` 로 OS 기본 fitsSystemWindows 동작 사용
  - 상태바 색상은 lime 계열(`R.color.pels_lime_500`), 아이콘은 검정으로 통일
- 공통 툴바 설정 유틸: `setupTestToolbar(toolbar: Toolbar, title: CharSequence? = null)`
  - `setSupportActionBar(toolbar)` 호출
  - `supportActionBar?.setDisplayHomeAsUpEnabled(true)` 로 업 버튼 활성화
  - 배경색/텍스트색/네비게이션 아이콘 틴트까지 한 번에 적용

테스트 Activity 에서의 사용 예:

1. 레이아웃에 `androidx.appcompat.widget.Toolbar` 를 정의하고 DataBinding/뷰바인딩으로 참조
2. `onActivityCreate(savedInstanceState)` 에서:
   - `setContentView(binding.root)`
   - `setupTestToolbar(binding.toolbar, getString(R.string.XXX))`
3. 업 버튼 동작:
   - `override fun onSupportNavigateUp(): Boolean { finish(); return true }`

---

### 3. 실사용 Activity 쪽 ActionBar 구성 기준

실사용 화면(`PelsMainActivity` 등)은 `PelsBaseActivity`를 그대로 상속하며,
다음 기준으로 툴바/ActionBar를 구성합니다.

- **기본 원칙**
  - 메인 화면의 상단 바는 보통 레이아웃에 포함된 `Toolbar` 또는 커스텀 헤더 뷰로 표현합니다.
  - 시스템 StatusBar 색상/아이콘 스타일은 `PelsBaseActivity.applyStatusBarStyle()` 또는
    화면별 override 를 통해 제어합니다.
- **업 버튼/제목 처리**
  - 단일 Task 내에서 “서브 화면” 역할을 하는 Activity 는 필요 시
    `setSupportActionBar(toolbar)` + `supportActionBar?.setDisplayHomeAsUpEnabled(true)` 를 적용할 수 있습니다.
  - 업 버튼 클릭 시 `onSupportNavigateUp()` 에서 `finish()` 또는 Task 전환 유틸(`PelsTaskNavigator`)을 호출합니다.

> 현재 프로젝트에서는 테스트 계열에서 `setupTestToolbar` 패턴을 적극적으로 사용하고,
> 실사용 Activity는 화면 특성에 따라 개별적으로 툴바를 설정하는 방식입니다.

---

### 4. Fragment 에서의 ActionBar/툴바 다루기

이 프로젝트의 Fragment 는 크게 두 종류입니다.

1. **메뉴/업무용 Fragment** (`com.pels.mobile.fragments.menu.*`, `fragments.detail.*`)
2. **테스트/데모용 Fragment** (`com.pels.mobile.test.fragment.*`)

공통적으로 **Fragment 자체가 ActionBar 를 직접 소유하지 않고**, 다음 방식으로 상단 영역을 처리합니다.

- 메인 컨테이너 Activity (`PelsMainActivity`) 가 전체 레이아웃과 상단 바(또는 DrawerLayout 헤더)를 관리
- Fragment 는 자신의 레이아웃에서 필요한 경우 별도 Toolbar 를 포함할 수 있으나,
  일반적으로는 리스트/컨텐츠 영역에만 집중하고 상단 바는 Activity 에 위임
- WebView 기반 화면은 `CommonFragmentWebViewContainer` 내부에서 상단 WebView 제어용 버튼
  (Back/Forward/Refresh/Home)을 자체적으로 포함하지만, 이것은 ActionBar 라기보다는 **WebView 내비게이션 바**에 가깝습니다.

Fragment 수준에서 ActionBar와 연동이 필요한 경우에는 다음 패턴을 따릅니다.

- `requireActivity()` 를 `AppCompatActivity` 로 캐스팅 후 `supportActionBar` 를 직접 다루거나
- 화면 전환/제목 변경은 `PelsMainActivity` 전용 메서드를 정의해 Fragment 에서 호출하는 방식으로 위임

---

### 5. 새 Activity / Fragment 추가 시 권장 가이드

#### 5-1. 새 Activity (실사용) 를 추가할 때

1. `PelsBaseActivity` 상속
2. `onActivityCreate` 에서:
   - `setContentView(...)`
   - 필요 시 레이아웃의 `Toolbar` 를 찾아 `setSupportActionBar(toolbar)` 호출
   - 업 버튼/제목은 `supportActionBar` 로 설정
3. 시스템 StatusBar/인셋 정책이 기본과 다를 경우:
   - `applyStatusBarStyle()` / `applySystemWindowInsetsToRoot()` 를 override 해서 조정

#### 5-2. 새 테스트 Activity 를 추가할 때

1. `PelsTestBaseActivity` 상속
2. 레이아웃에 `Toolbar` 포함 후 뷰바인딩/데이터바인딩으로 참조
3. `onActivityCreate` 에서 `setupTestToolbar(binding.toolbar, getString(...))` 호출
4. 업 버튼은 `onSupportNavigateUp()` override 로 처리

#### 5-3. Fragment 와 ActionBar 관계 설정

1. 가능한 한 **ActionBar/툴바 소유자는 Activity 한 곳으로 고정**한다.
2. Fragment 는:
   - 제목/메뉴 변경이 필요할 때 Activity 에 정의된 헬퍼 메서드를 호출
   - WebView 화면처럼 자체적인 상단 UI가 필요한 경우, Fragment 레이아웃 내부에 별도 Toolbar/버튼 바를 두고,
     ActionBar 와는 분리해서 설계

이 가이드를 따르면, Activity/Fragment 간 상단 바 책임이 명확해지고,
상태바/인셋/툴바 스타일 변경이 필요한 경우에도 베이스 클래스(PelsBaseActivity, PelsTestBaseActivity) 한 곳에서
일관되게 관리할 수 있습니다.

