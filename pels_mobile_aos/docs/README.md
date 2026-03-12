## docs 개요 (pels_mobile_aos)

이 디렉터리는 **pels_mobile_aos(Android 클라이언트)** 프로젝트 전반에 대한 설계/가이드 문서를 모아 둔 곳입니다.  
하위 폴더 별로 관심사(액티비티, 프래그먼트, 네트워크, WebView 등)를 나누어 정리했습니다.

---

## 1. 상위 구조

- `actionbar/` : 액션바/툴바 관련 가이드
- `activity/` : `Activity` 수명주기, 첫 실행 온보딩, Drawer/SideBar, 키보드 처리 등 Activity 전반
- `app/` : 앱 런타임, 종료/정리, StatusBar, 시스템 윈도우 인셋 등 **앱 전체 공통 동작**
- `fragment/` : Fragment 간 결과 전달, Task 전략 등 Fragment 전용 규약
- `retrofit/` : API 계층 설계, Retrofit/네트워크 모니터, 세션/오토로그아웃, Ping 진단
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
3. **네트워크/세션**
   - `retrofit/API_LAYER_AND_CONFIG.md`, `retrofit/API_LAYER_USAGE.md` : Retrofit API 계층 구조
   - `retrofit/NETWORK_MONITOR.md`, `retrofit/SESSION_AUTO_LOGOUT.md` : 네트워크 상태/세션 만료 처리
   - `retrofit/PING_TEST_AND_NETWORK_DIAGNOSTICS.md` : 네트워크 진단용 Ping 프레임
4. **WebView/JSBridge (웹 연동 사용 시 필수)**
   - `webview/WEBVIEW_DEVELOPERS_GUIDE.md` : WebView 전반 설계 + 새 화면 만들기 가이드
   - `webview/WEBVIEW_MULTI_INSTANCE_AND_JS_BRIDGE.md` : 메뉴별 WebView 다중 인스턴스/JSBridge 프레임
   - `webview/WEBVIEW_URL_HANDLING_AND_HOST_FILTERING.md` : 내부/외부 URL 처리 전략
   - `webview/WEBVIEW_JS_BRIDGE.md`, `webview/ANDROID_JS_BRIDGE_DELIVERY.md` : JSBridge 규약/전달 시나리오

필요에 따라 관심 있는 영역의 폴더로 바로 들어가 세부 문서를 읽으면 됩니다.

---

## 3. 문서 사용 가이드

- **코드 변경 전**  
  관련 영역의 문서를 한 번 훑어보고, 기존 패턴과 일관되게 구현합니다.
- **새 기능 추가 시**  
  기존 문서로 설명되지 않는 새로운 패턴/규약이 생겼다면,  
  해당 폴더에 새로운 `.md` 파일을 추가하거나, 기존 문서를 업데이트하세요.
- **WebView/네트워크/세션처럼 영향 범위가 큰 변경**  
  - `app/`, `retrofit/`, `webview/` 세 폴더의 문서를 함께 참고하여,  
    전체 아키텍처에 미치는 영향을 고려한 뒤 작업하는 것을 권장합니다.

이 `README.md` 는 **docs 디렉터리의 목차/지도 역할**만 합니다.  
세부 구현/패턴은 각 하위 폴더의 문서에서 확인해 주세요.
