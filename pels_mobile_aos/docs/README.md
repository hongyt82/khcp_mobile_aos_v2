## docs 개요 (pels_mobile_aos)

이 디렉터리는 **pels_mobile_aos(Android 클라이언트)** 프로젝트 전반에 대한 설계/가이드 문서를 모아 둔 곳입니다.  
하위 폴더 별로 관심사(액티비티, 프래그먼트, 네트워크, WebView 등)를 나누어 정리했습니다.

---

## 1. 상위 구조

- `actionbar/` : 액션바/툴바 관련 가이드
- `activity/` : `Activity` 수명주기, 첫 실행 온보딩, Drawer/SideBar, 키보드 처리 등 Activity 전반
- `api/` : **API 요청·응답 스펙** (PELS 수행기록, 타임스탬프·스트로크, WebSocket 동기화, 호출 위치 매핑)
- `app/` : 앱 런타임, 종료/정리, StatusBar, 시스템 윈도우 인셋 등 **앱 전체 공통 동작**
- `fragment/` : Fragment 간 결과 전달, Task 전략 등 Fragment 전용 규약
- `utils/` : Dimension/Preference/Keystore/Logging 등 공용 유틸리티
- `views/` : 커스텀 뷰/레이아웃, 리스트/필터/정렬 등 UI 컴포넌트
- `webview/` : WebView/JSBridge/URL 필터링/다중 인스턴스 전략 등 WebView 전용 가이드

각 폴더 안의 `.md` 파일은 해당 영역을 처음 보는 개발자도 **맥락을 빠르게 이해하고 구현을 시작할 수 있도록** 작성되어 있습니다.

---

## 2. 추천 읽기 순서 (새 참여자용)

1. **앱 전반 구조**
   - `app/APP_RUNTIME.md` : 앱이 어떻게 시작·종료되는지, 베이스 액티비티/세션 구조
   - `app/SYSTEM_WINDOW_INSETS_AND_BASE_ACTIVITY.md` : StatusBar/NavigationBar, 인셋 처리 공통 전략
2. **화면 구조**
   - `activity/ACTIVITY_LIFECYCLE.md` : Activity 기준 화면 전환/수명주기
   - `fragment/FRAGMENT_DIALOG_RESULT_FLOW.md` : Dialog/Fragment 간 데이터 교환
   - `views/LIST_ADAPTER.md`, `views/FILTER_SORT_NOTICE.md` : 리스트/필터/정렬 패턴
3. **네트워크/API**
   - `api/README.md` : API 문서 목차·Base URL·공통 실행 규칙
   - `api/PELS_MAIN_API.md` : Login, Exam_Search, Exam_Detail, JSON 저장, 파일 업로드 등
   - `api/TIMESTAMP_STROKE_API.md` : 필기·페이지·이미지 타임스탬프 REST API
   - `api/WEBSOCKET_SYNC_API.md` : 실시간 협업 WebSocket 메시지 형식
   - `api/API_CALL_SITES.md` : 화면·매니저별 API 호출 위치
4. **WebView/JSBridge (웹 연동 사용 시 필수)**
   - `webview/WEBVIEW_DEVELOPERS_GUIDE.md` : WebView 전반 설계 + 새 화면 만들기 가이드
   - `webview/WEBVIEW_MULTI_INSTANCE_AND_JS_BRIDGE.md` : 메뉴별 WebView 다중 인스턴스/JSBridge 프레임
   - `webview/WEBVIEW_URL_HANDLING_AND_HOST_FILTERING.md` : 내부/외부 URL 처리 전략
   - `webview/WEBVIEW_JS_BRIDGE.md`, `webview/ANDROID_JS_BRIDGE_DELIVERY.md` : JSBridge 규약/전달 시나리오

필요에 따라 관심 있는 영역의 폴더로 바로 들어가 세부 문서를 읽으면 됩니다.

---

## 3. Activity → Fragment 전환 동선 개요

이 프로젝트에서 **화면 전개의 중심 축**은 `PelsMainActivity` 와 `PelsMainFragmentNavigator` 입니다.
로그인 이후의 대부분 화면은 다음 흐름을 따릅니다.

- `PelsLoginActivity` → 로그인 성공 → `PelsMainActivity` 진입
- `PelsMainActivity` 내부에서:
  - 사이드바 메뉴/헤더 영역에서 메뉴 선택 → `PelsMainFragmentNavigator.showMenu(menuType)`
  - 네비게이터는 `PelsMainFragmentRegistry` 를 통해 메뉴 타입별 Fragment 인스턴스를 생성/캐시
  - `PelsFragmentStackManager` 가 실제 Fragment 교체·표시·BackStack 관리 수행
  - 일부 상세 화면(예: 운영절차서 상세)은 `showOperatingDocDetail` 처럼 `replace + addToBackStack` 패턴으로 전개

이때 Fragment 는 두 가지 방식으로 구성됩니다.

- **네이티브 UI 기반 Fragment**  
  예: `PelsOperatingFragment`, `PelsWorkInfoFragment`  
  - XML 레이아웃 + RecyclerView/ViewModel + DialogFragment 를 조합해 Android 네이티브 화면으로 구성
  - 종료/앱 내 초기화 시 상태를 리셋해야 하는 화면은 `PelsFragmentTaskStrategy` 를 구현하고,
    `PelsMainFragmentNavigator.notifyAppExitConfirmed()` / `notifyInAppExitOrReset()` 호출 흐름을 통해 일괄 정리
- **공용 WebView 컨테이너 기반 Fragment**  
  예: `CommonFragmentWebViewContainer` 를 직접 메뉴 Fragment 로 사용하거나, 메뉴 전용 Fragment 안에서 child 로 포함  
  - 상단 Back/Forward/Refresh/Home 버튼 + 로딩/에러/재시도 UI 를 공통 프레임으로 제공
  - `baseUrlProvider`, `loadSubPath`, JS Bridge 훅(onBridgeShowNativeAlert/Input/CallNativeApi) 등으로
    Web ↔ Android 연계 및 URL 전개를 제어

자세한 구조도·동선/연관 관계는 아래 문서를 함께 참고하면 됩니다.

- `app/APP_RUNTIME.md` : 앱 시작(로그인) → MainActivity → 종료/세션 흐름
- `activity/ACTIVITY_LIFECYCLE.md` : Activity 중심 전환/수명주기와 MainActivity 역할
- `fragment/FRAGMENT_TASK_STRATEGY.md` : Fragment 캐시, Task 전략, 종료/초기화 시 동작
- `fragment/FRAGMENT_NATIVE_AND_WEBVIEW_GUIDE.md` : 네이티브 Fragment vs `CommonFragmentWebViewContainer` 기반 WebView 화면 구성 가이드

---

## 4. 문서 사용 가이드

- **코드 변경 전**  
  관련 영역의 문서를 한 번 훑어보고, 기존 패턴과 일관되게 구현합니다.
- **새 기능 추가 시**  
  기존 문서로 설명되지 않는 새로운 패턴/규약이 생겼다면,  
  해당 폴더에 새로운 `.md` 파일을 추가하거나, 기존 문서를 업데이트하세요.
- **WebView/네트워크/API처럼 영향 범위가 큰 변경**  
  - `app/`, `api/`, `webview/` 세 폴더의 문서를 함께 참고하여,  
    전체 아키텍처에 미치는 영향을 고려한 뒤 작업하는 것을 권장합니다.

이 `README.md` 는 **docs 디렉터리의 목차/지도 역할**만 합니다.  
세부 구현/패턴은 각 하위 폴더의 문서에서 확인해 주세요.
