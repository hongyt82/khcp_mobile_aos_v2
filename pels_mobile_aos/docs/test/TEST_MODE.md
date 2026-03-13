# PELS 테스트 모드 (`com.pels.mobile.test`) 전면 정리

이 문서는 `pels_mobile_aos` 모듈의 테스트 전용 화면/패키지(`com.pels.mobile.test`)를 분석하여,
현재 제공되는 테스트 기능과 확장(신규 테스트 추가) 방법을 정리한다.

## 1) 테스트 모드 진입 경로

- **진입점**: `com.pels.mobile.test.PelsTestEntryTrigger`
  - 디버그 빌드에서만 동작한다.
  - 로그인 화면 등에서 “하단 로고 롱프레스” 이벤트에 `attachTrigger(activity, logoView)`를 연결하면,
    비밀번호 입력 다이얼로그 표시 → 비밀번호가 맞으면 `PelsTestActivity`로 이동한다.
- **비밀번호**: `PelsGlobalConfig.TEST_ENTRY_PASSWORD`

## 2) 테스트 모드 메인 허브

- **허브 Activity**: `com.pels.mobile.test.PelsTestActivity`
  - `res/layout/activity_test.xml`의 버튼(섹션) 목록을 통해 상세 테스트 Activity로 이동한다.
  - 하단에 **“기능(Feature) 섹션”**이 있으며, 신규 테스트 추가 시 이 섹션을 확장하는 것을 권장한다.

## 3) 테스트 공통 베이스

- **베이스 Activity**: `com.pels.mobile.test.PelsTestBaseActivity`
  - 테스트 화면은 일반 화면과 시스템바 처리 정책이 달라서,
    `decorFitsSystemWindows(true)` + `PelsBaseActivity`의 인셋 보정 로직을 비활성화한다.
  - 공통 툴바 설정은 `setupTestToolbar(toolbar, title)`로 처리한다.

## 4) 현재 제공되는 테스트 목록(섹션)과 목적

아래 항목들은 `PelsTestActivity`에서 바로 진입 가능한 테스트들이다.

### 네트워크/통신

- **NetworkMonitor 상태**: `PelsTestNetworkMonitorActivity`
  - `PelsNetworkMonitor.state`를 observe 하여 상태(GOOD/WEAK/BLOCKED/UNKNOWN)를 표시한다.
- **네트워크 Ping / 도메인 접속 점검**: `PelsTestPingActivity`
  - 단말 네트워크 상태 표시 + 입력한 URL/host에 대해 DNS 해석 + TCP 연결 시도 결과를 로그처럼 출력한다.

### 유틸/레이아웃

- **DimensionUtils (dp ⇄ px)**: `PelsTestDimensionUtilsActivity`
  - density, dp→px, px→dp 변환 결과를 표시한다.
- **ViewLayoutUtils (레이아웃 정보 읽기)**: `PelsTestViewLayoutUtilsActivity`
  - 특정 View의 레이아웃 정보(width/height/padding/margin/onScreen)를 읽어 화면에 출력한다.

### API

- **API (com.pels.mobile.api)**: `PelsTestApiActivity`
  - `PelsApiClient.sampleApi()`를 통해 GET/POST 샘플 호출을 수행하고 결과를 누적 표시한다.

### Preferences

- **SearchMatch EditText · Preferences**: `PelsTestSearchMatchAndPrefsActivity`
  - `PelsSearchMatchEditText`의 “일치 여부” 동작 확인
  - `PelsSharedPrefsProvider` 기반 Preferences 저장/읽기 테스트
- **Encrypted Preferences (preferences.enc)**: `PelsTestEncPrefsActivity`
  - `PelsEncSharedPrefsProvider` 기반 암호화 SharedPreferences 저장/읽기 테스트

### 리스트/어댑터 패턴

- **Identified List (정렬·필터·선택·삭제)**: `PelsTestIdentifiedListActivity`
  - 더미 데이터를 로드한 뒤 정렬/필터/선택/삭제 전반 동작을 검증한다.
  - 내부적으로 `com.pels.mobile.test.adapter`, `com.pels.mobile.test.viewmodel` 구성요소를 사용한다.

### Task/내비게이션 전략

- **Fragment Task Strategy (PelsFragmentTaskStrategy)**: `PelsTestTaskStrategyActivity`
  - Fragment가 `PelsFragmentTaskStrategy`를 구현하고, 버튼으로 상황(onAppExitConfirmed/onEnterBackground 등)을 시뮬레이션한다.
  - `com.pels.mobile.test.fragment.TestTaskStrategyFragment`를 호스팅한다.
- **Task Navigator (PelsTaskNavigator)**: `PelsTestTaskNavigatorActivity`
  - `PelsTaskNavigator`의 clearTask/startLoginAndClearTask/startClearTop 등 메서드를 버튼으로 호출해 동작을 확인한다.

### 메모리/GC 정리 패턴

- **GC 메모리 해제**: `PelsTestGcCleanupActivity`
  - Fragment/DialogFragment를 통해 binding 해제, 정적 참조 해제 등 “정리(cleanup) 패턴”이 제대로 동작하는지 확인한다.
  - `com.pels.mobile.test.fragment.TestGcCleanupFragment`, `TestGcCleanupDialogFragment`를 사용한다.

### WebView JS Bridge

- **WebView JS Bridge 예시(개념/실험용)**: `PelsTestWebViewBridgeActivity`
  - `assets/test_webview_bridge.html`를 로드하고, 합의된 method/payload 규약으로 JS↔Android 브리지를 시험한다.
  - Alert/Input/Native API 호출 메시지 흐름을 확인할 수 있다.
- **ANDROID JS BRIDGE (실무용)**: `PelsTestAndroidJsBridgeActivity`
  - `assets/test_pels_android_js_bridge.html`을 로드하고,
    실무 브리지 파일(`pels_android_js_bridge.js`) 기준 규약으로 브리지를 시험한다.

## 5) AndroidManifest 등록 현황

테스트 Activity들은 모두 `AndroidManifest.xml`에 명시적으로 등록되어 있으며,
외부로 노출되지 않도록 `exported="false"`로 유지되어 있다.

## 6) 신규 테스트(기능) 추가 가이드 (작업자 선언/구성 방법)

현재 프로젝트의 테스트 모드 확장 방식은 “**허브 화면에 버튼 추가 + 클릭 시 Activity 이동**” 패턴이다.
아래 순서대로 추가하면 가장 충돌이 적다.

### A. 새로운 테스트 Activity 만들기

- **권장 위치**: `com.pels.mobile.test.actdetail`
- **베이스 클래스**: `PelsTestBaseActivity`
- **레이아웃**: `res/layout/activity_test_<기능명>.xml`
- **툴바**: `setupTestToolbar(binding.toolbar, getString(R.string....))`
- **업버튼 동작**: `onSupportNavigateUp()`에서 `finish()` 처리

### B. AndroidManifest 등록

`pels_mobile_aos/src/main/AndroidManifest.xml`의 테스트 영역에 아래처럼 등록한다.

- `android:exported="false"` 유지
- `android:theme="@style/Theme.Pels.Main"` 유지

### C. 테스트 허브(`PelsTestActivity`)에 노출(선언)

신규 테스트는 다음 3군데에 “선언”하면 된다.

- **1) 문자열 추가**: `res/values/strings.xml`
  - 버튼 라벨(섹션 이름) 문자열을 만든다.
- **2) 버튼 추가**: `res/layout/activity_test.xml`
  - `@+id/test_section_<기능명>` 버튼을 추가한다.
- **3) 클릭 연결**: `PelsTestActivity.onActivityCreate()`
  - `binding.testSection<...>.setOnClickListener { startActivity(Intent(this, NewActivity::class.java)) }`

### D. 진입 트리거(필요 시)

로그인 화면이나 특정 화면에서 테스트 모드 진입을 열어야 한다면,
대상 화면에서 `PelsTestEntryTrigger.attachTrigger(activity, logoView)`를 연결한다.

> 주의: 디버그 빌드에서만 동작하도록 이미 가드가 걸려 있으므로,
> 릴리즈 빌드에 테스트 진입 동선이 노출되는 것을 방지할 수 있다.

## 7) 운영 팁(권장 규칙)

- 테스트 Activity는 “실험/검증” 목적이므로 **외부 의존/권한**을 최소화하고,
  가능한 한 “현재 앱의 인프라(네트워크/Prefs/WebView/Task)”를 직접 호출해 재현 가능한 케이스로 만든다.
- 테스트 목록이 늘어나면 섹션별(네트워크/Prefs/WebView/Task/기타)로 그룹화해서 `activity_test.xml`을 정리한다.

