## Fragment 화면 구성 가이드 (Native vs CommonFragmentWebViewContainer)

이 문서는 `pels_mobile_aos` 프로젝트에서 Fragment를 이용해 메뉴 화면을 전개하는 두 가지 방식,
즉 **안드로이드 네이티브 UI 기반 Fragment**와 **공용 WebView 컨테이너(`CommonFragmentWebViewContainer`) 기반 Fragment**를
현재 코드 기준으로 정리한 가이드이다.

---

### 1. 공통 구조: MainActivity와 Fragment 네비게이션

- **호스트 Activity**: `PelsMainActivity`
- **Fragment 네비게이션 담당**: `PelsMainFragmentNavigator`
  - `showWorkInfo()`: `PelsWorkInfoFragment` 표시
  - `showMenu(menuType: PelsMenuType)`: 메뉴 타입에 따라 Fragment 생성/캐시 후 표시
  - `showOperatingDocDetail(docItem: OperatingDocItem)`: 운영절차서 상세 Fragment로 replace + backstack 추가
- **Fragment 생성/태그 관리**: `PelsMainFragmentRegistry`
  - 메뉴별 Fragment 인스턴스 생성 함수와 태그 상수를 제공한다.
- **캐시/BackStack 관리**: `PelsFragmentStackManager`

> 새로운 메뉴 화면을 추가할 때는 **Fragment를 하나 정의한 뒤**,
> `PelsMainFragmentRegistry.createFragmentForMenu(...)`와 `PelsMainFragmentNavigator.showMenu(...)` 경로에 연결하는 것이 기본 패턴이다.

---

### 2. 안드로이드 네이티브 UI 기반 Fragment 구성 패턴

대표 예: `PelsOperatingFragment`, `PelsWorkInfoFragment` 등  
이들은 **XML 레이아웃 + RecyclerView + ViewModel + DialogFragment** 등의 조합으로 화면을 구성한다.

#### 2-1. 기본 스켈레톤

- 상속: `Fragment()` (+ 필요 시 `PelsFragmentTaskStrategy`, `PelsFragmentStaticRefReleasable`)
- 레이아웃 인플레이트:
  - DataBinding 활용: `DataBindingUtil.inflate(...)` + `binding.lifecycleOwner = viewLifecycleOwner`
  - 단순 레이아웃: `inflater.inflate(R.layout.fragment_xxx, container, false)`
- 라이프사이클에서 하는 일:
  - `onCreateView()`: 레이아웃/바인딩 준비
  - `onViewCreated()`: RecyclerView, 버튼, Spinner 등 UI 초기화 + ViewModel observe
  - `onDetach()/onDestroy()`: `PelsFragmentCleanup` 호출 + 정적 인스턴스 해제 (`PelsFragmentStaticRefReleasable`)

#### 2-2. 공통 고려 사항

- **정적 인스턴스**를 쓰는 Fragment(`getInstance()` 패턴)는 `PelsFragmentStaticRefReleasable`를 구현해서
  `releaseStaticRefOnDestroy()` / `releaseStaticRefOnDetach(isRemoving)`에서 `instance = null` 처리를 해야 한다.
- 정리/로그 관리를 위해 Fragment의 `onDetach`, `onDestroy`에서 `PelsFragmentCleanup.onDetach(this)` / `onDestroy(this)`를 호출한다.
- 앱 종료/앱 내 초기화 시 특정 Fragment 상태를 초기화해야 하는 경우 `PelsFragmentTaskStrategy`를 구현하고
  `onAppExitConfirmed()`, `onInAppExitOrReset()`에서 ViewModel/필터 상태를 리셋한다.

#### 2-3. 신규 네이티브 Fragment 추가 절차 (요약)

1. **Fragment 클래스 추가**
   - 패키지 예: `com.pels.mobile.fragments.menu`
   - 스켈레톤:
     - `class NewMenuFragment : Fragment(), PelsFragmentStaticRefReleasable { ... }`
   - 필요한 경우 `PelsFragmentTaskStrategy`도 함께 구현.
2. **레이아웃 XML 추가**
   - 예: `res/layout/fragment_new_menu.xml`
   - RecyclerView, Toolbar, Filter UI, Button 등 구성.
3. **Registry/Navigator 연결**
   - `PelsMainFragmentRegistry.createFragmentForMenu(...)`에 분기 추가
   - `PelsMainFragmentRegistry.Tags.Menu`에 태그 상수 추가
   - 필요 시 상세 화면용 Fragment를 만들고 `PelsMainFragmentNavigator`에 전환 메서드 추가
4. **정리 로직**
   - `onDetach`, `onDestroy`에서 `PelsFragmentCleanup` 호출
   - `releaseStaticRefOnDestroy/OnDetach`에서 정적 참조 해제

---

### 3. CommonFragmentWebViewContainer 기반 WebView 화면 구성 패턴

대표 클래스: `com.pels.mobile.views.webview.CommonFragmentWebViewContainer`

#### 3-1. 목적

- 공통 UI:
  - 상단 네비게이션 버튼(Back / Forward / Refresh / Home)
  - 로딩 프로그레스 / 에러 뷰 / 재시도 버튼
  - 네트워크 상태(PelsNetworkMonitor)와 연계된 Refresh 차단 처리 등
- **동일한 호스트(BASE_URL)** 안에서 여러 경로(subpath)를 로드하는 메뉴를
  한 가지 Fragment 구현으로 공유하기 위한 **WebView 컨테이너**이다.

#### 3-2. 핵심 속성/훅

- `baseUrlProvider: () -> String`
  - 기본값: `PelsWebViewConfig.BASE_URL`
  - 메뉴/환경에 따라 다른 호스트를 쓰고 싶을 때 override.
- `loadSubPath(subPath: String, query: Map<String, String?> = emptyMap())`
  - `"/path"` 또는 `"path"` 형태 subpath + 쿼리 파라미터로 URL을 구성해 로드.
  - `onViewCreated` 이전에 호출되면 pending 큐에 저장 후 뷰 초기화 뒤 처리.
- `explicitHomeUrl: String?`
  - Home/Retry 버튼에서 사용할 “고정 Home URL”을 강제 지정할 때 사용.
  - 지정하지 않으면 최초 `loadSubPath`로 계산된 URL을 홈으로 사용.
- `onPageStarted`, `onPageFinished`
  - 페이지 시작/완료 시 추가 로깅이나 UI 갱신이 필요할 때 훅 제공.
- JS Bridge 관련 훅:
  - `onBridgeShowNativeAlert(message, rawPayload)`
  - `onBridgeShowNativeInput(field, value, rawPayload)`
  - `onBridgeCallNativeApi(endpoint, method, params, rawPayload)`
  - 필요 시 메뉴별 Fragment/Activity가 이 콜백을 설정해 Web→Native 연계를 구현.

#### 3-3. 내부 구성 요소

- **레이아웃 바인딩**: `FragmentCommonWebviewContainerBinding`
- **WebView + 네비게이션**:
  - `PelsWebViewFrame.fromRoot(binding.root)`로 WebView/버튼/에러뷰를 한 번에 바인딩.
  - `PelsWebViewNavigationController`를 이용해 Back/Forward/Home/Refresh 제어.
  - `bindCommonFrame(...)`를 통해 로딩/에러/재시도 UI 연결.
- **네트워크 상태 연계**:
  - `PelsNetworkMonitor.state.observe(...)`로 상태에 따라 Refresh 차단/메시지 표시.
- **정리/메모리 관리**:
  - `onDestroy`에서 WebView JS handler/프레임/네비게이션을 언바인딩.
  - `PelsFragmentCleanup.onDetach/onDestroy` 호출.

#### 3-4. CommonFragmentWebViewContainer를 사용하는 메뉴 Fragment 설계 예시

1. **전용 메뉴 Fragment를 얇게 하나 두는 방식**
   - 예) `PelsOperatingFragment`처럼 완전 네이티브가 아니라,
     “WebView 기반 메뉴”인 경우:
     - `class PelsSomeWebMenuFragment : Fragment(), PelsFragmentStaticRefReleasable { ... }`
     - 레이아웃에서 `CommonFragmentWebViewContainer`를 childFragment로 두거나,
       `onViewCreated`에서 `childFragmentManager`를 통해 attach.
     - 또는 `PelsMainFragmentRegistry`에서 곧바로 `CommonFragmentWebViewContainer` 인스턴스를 생성해 메뉴 Fragment로 사용 가능.
2. **메뉴별 설정 포인트**
   - `baseUrlProvider`를 메뉴별로 재설정 (예: 환경별 host 분리).
   - `explicitHomeUrl`를 메뉴별로 지정하여 고정 엔트리 포인트 설정.
   - 필요 시 JS Bridge 훅(onBridge...)을 구현해 Web→Android 동작을 분기.

> 요약: WebView로 구성된 메뉴는 **CommonFragmentWebViewContainer + 메뉴별 설정(호스트/경로/Bridge 훅)** 으로
> 구현하고, 네이티브 UI 메뉴는 기존 Fragment 패턴(`PelsOperatingFragment` 등)을 따른다.

---

### 4. 어떤 경우에 어떤 방식을 쓸지

- **네이티브 Fragment 선호 케이스**
  - 리스트/검색/정렬/필터 등 복잡한 상태 관리가 필요한 화면
  - 앱 내부 ViewModel/Repository와 강하게 결합된 업무 로직
  - 오프라인/캐싱/로컬 데이터 활용이 많은 화면

- **CommonFragmentWebViewContainer 선호 케이스**
  - 이미 Web 시스템이 존재하고, 동일 UI를 앱 안에서 재사용하고 싶은 경우
  - 메뉴마다 크게 다른 Web 화면이지만 같은 호스트를 쓰는 경우
  - JS Bridge를 통해 Web↔Native 연계만 얇게 얹으면 되는 단순한 케이스

---

### 5. 신규 메뉴 도입 시 추천 절차

1. **메뉴 성격 판단**
   - “완전 네이티브가 좋다” → 새로운 Fragment + ViewModel 패턴 적용
   - “기존 Web 기반 화면 재사용” → CommonFragmentWebViewContainer 활용
2. **Registry/Navigator 연동**
   - `PelsMainFragmentRegistry`에 메뉴 타입별 Fragment 생성 로직 추가
   - `PelsMainFragmentNavigator.showMenu()`가 새 메뉴를 다루도록 확장
3. **메모리/정리 패턴 반영**
   - `PelsFragmentStaticRefReleasable` 구현 여부 검토
   - `PelsFragmentTaskStrategy` 필요 시 구현
   - `PelsFragmentCleanup` 호출 누락 여부 점검

