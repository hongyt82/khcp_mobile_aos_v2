## WebView 연동 전략도 (다중 인스턴스 + 공용 상태)

현재 적용된 WebView 구조와, JS Bridge/Native API/공용 상태 관리 전략을 한눈에 볼 수 있도록 정리한 문서입니다.

---

## 1. 전체 구조 개요

### 1.1 구성 요소

- **Activity**
  - `PelsMainActivity`
  - `PelsMainFragmentNavigator` 를 통해 메뉴별 Fragment 전환
  - 공용 ViewModel 들(`PelsMainViewModel`, 향후 `WebSharedViewModel` 등)의 **소유자(Owner)**

- **메뉴별 Fragment (루트)**
  - `CommonFragmentWebViewContainer` (운영절차서 / 지침서 / 협력사 메뉴)
  - `PelsDrawingFragment`, 기타 Native UI Fragment

- **WebView/네트워크/JSBridge 레이어**
  - `PelsWebView` (공용 WebView 뷰)
  - `PelsWebViewConfig` (`BASE_URL`, JS Bridge 이름)
  - `PelsWebViewNavigationController` (상단 Back/Forward/Home/Refresh)
  - `PelsWebViewBridgeHandler` (Web → Android JSBridge 파서)

- **상태/비즈니스 로직 레이어**
  - `PelsMainViewModel` (사이드바/헤더 등 메인 레이아웃 상태)
  - (확장 예정) `WebSharedViewModel` / 메뉴별 ViewModel  
    → WebView 로부터 전달받은 데이터를 저장·가공·공유

### 1.2 데이터 흐름 (고수준)

1. Navigation Drawer 에서 메뉴 선택
2. `PelsMainActivity` → `PelsMainFragmentNavigator.showMenu(menuType)`
3. `PelsMainFragmentRegistry.createFragmentForMenu(menuType)`
   - 운영/지침/협력사 메뉴: 각기 다른 `CommonFragmentWebViewContainer` 인스턴스 생성
4. `CommonFragmentWebViewContainer` 내부:
   - `PelsWebView` 초기화 (`BASE_URL`, 쿠키/세션, JSBridge 추가)
   - `loadSubPath("/Exam_Input.do")` 호출 → 실제 `BASE_URL + "/Exam_Input.do"` 로딩
   - `homeUrl` / `explicitHomeUrl` 설정
5. Web 페이지에서 `window.PelsAndroidBridge.postMessage(method, payload)` 호출
6. `PelsWebViewJsBridge` → `PelsWebViewBridgeHandler` →  
   `CommonFragmentWebViewContainer.onBridge*` 훅
7. 훅 내부에서 **공용 ViewModel / 메뉴별 ViewModel** 에 상태 업데이트
8. 다른 Fragment 들은 ViewModel 의 `LiveData/Flow` 를 관찰하여 UI 반영

---

## 2. 메뉴별 WebView 인스턴스 전략

### 2.1 메뉴별 1:1 WebView 인스턴스

- 운영절차서 / 지침서 / 협력사 메뉴 각각:
  - `CommonFragmentWebViewContainer()` 새 인스턴스를 사용
  - `baseUrlProvider = { PelsWebViewConfig.BASE_URL }`
  - `loadSubPath("/Exam_Input.do")` 로 최초 로딩
- 장점:
  - WebView 히스토리(Back/Forward)가 메뉴별로 완전히 분리
  - 상단 컨트롤러(Back/Forward/Home/Refresh) 동작이 메뉴 단위로 예측 가능
  - JS Bridge 콜백도 메뉴 인스턴스별로 독립 처리 가능

### 2.2 Home URL 전략

- `explicitHomeUrl` 설정 시:
  - Home/Retry 버튼은 항상 이 URL 로 이동
- `explicitHomeUrl` 미설정 시:
  - 최초 `loadSubPath` 로 계산된 URL 을 `homeUrl` 로 저장
  - Home/Retry 는 `homeUrl` 기준으로 동작
- 최종 우선순위:
  1. `explicitHomeUrl`
  2. `homeUrl` (최초 로딩 URL)
  3. `baseUrlProvider()` (`BASE_URL`)

---

## 3. JS Bridge → ViewModel 연계 전략

### 3.1 역할 분리

- `CommonFragmentWebViewContainer`
  - URL 조합/로딩 (`baseUrlProvider`, `loadSubPath`)
  - Home/Retry 동작 관리
  - 페이지 이벤트 (`onPageStarted`, `onPageFinished`) 훅 제공
  - JSBridge 이벤트(`onBridgeShowNativeAlert`, `onBridgeShowNativeInput`, `onBridgeCallNativeApi`) 훅 제공
  - **비즈니스 상태를 직접 저장하지 않음**

- ViewModel / Repository
  - WebView 에서 전달된 데이터를 **저장하고 가공**하는 책임
  - 여러 Fragment 에 공용으로 제공 (`activityViewModels()` 등)
  - Native API 호출(예: Retrofit/OkHttp) 수행 및 결과를 다시 WebView/다른 UI 로 전달

### 3.2 기본 패턴 예시

```kotlin
// 1) Activity 범위 공용 ViewModel (예시)
class WebSharedViewModel : ViewModel() {
    private val _webState = MutableLiveData<WebState>()
    val webState: LiveData<WebState> = _webState

    fun updateFromWeb(menuType: PelsMenuType, payload: WebPayload) {
        val current = _webState.value ?: WebState()
        _webState.value = current.copy(
            lastMenu = menuType,
            lastPayload = payload,
            updatedAt = System.currentTimeMillis()
        )
    }
}

// 2) PelsMainFragmentRegistry.createFragmentForMenu(...) 안에서 ViewModel 에 위임
fun createFragmentForMenu(menuType: PelsMenuType): Fragment = when (menuType) {
    PelsMenuType.DOC_OPERATING ->
        CommonFragmentWebViewContainer().apply {
            baseUrlProvider = { PelsWebViewConfig.BASE_URL }
            loadSubPath("Exam_Input.do")

            onBridgeCallNativeApi = { endpoint, method, params, raw ->
                val payload = WebPayload(endpoint, method, params, raw)
                sharedWebViewModel.updateFromWeb(menuType, payload)
            }
        }
    ...
}

// 3) 다른 Fragment 에서 공용 ViewModel 관찰
class SomeHeaderFragment : Fragment() {
    private val webSharedViewModel: WebSharedViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        webSharedViewModel.webState.observe(viewLifecycleOwner) { state ->
            binding.tvLastDoc.text = state.lastPayload?.docTitle ?: "-"
        }
    }
}
```

---

## 4. API 호출/응답에 따른 후속 동작 패턴

### 4.1 메뉴별로 다른 후속 동작

- 운영절차서 / 협력사 등 메뉴마다, Web 에서 온 요청에 대해 서로 다른 처리가 필요할 수 있음.
- 두 가지 패턴 중 하나를 선택:

1. **공용 ViewModel 안에서 `menuType` 으로 분기**

```kotlin
onBridgeCallNativeApi = { endpoint, method, params, raw ->
    sharedWebViewModel.handleWebApiRequest(menuType, endpoint, method, params, raw)
}
```

2. **메뉴별 ViewModel 로 직접 위임**

```kotlin
PelsMenuType.DOC_OPERATING ->
    CommonFragmentWebViewContainer().apply {
        ...
        onBridgeCallNativeApi = { endpoint, method, params, raw ->
            operatingViewModel.handleFromWeb(endpoint, method, params, raw)
        }
    }

PelsMenuType.DOC_PARTNER ->
    CommonFragmentWebViewContainer().apply {
        ...
        onBridgeCallNativeApi = { endpoint, method, params, raw ->
            partnerViewModel.handleFromWeb(endpoint, method, params, raw)
        }
    }
```

### 4.2 UI 반영

- ViewModel 내부에서 API 응답을 `LiveData/Flow` 로 노출
- 각 Fragment 에서는 해당 값을 관찰하여:
  - 헤더 영역 표시
  - 리스트 갱신
  - Dialog/Toast 노출
  등의 후속 UI 동작 수행

---

## 5. 전략 요약

- **WebView 인스턴스 전략**
  - 운영절차서 / 지침서 / 협력사 메뉴 각각이 `CommonFragmentWebViewContainer` 인스턴스를 1개씩 사용
  - 히스토리·상단 컨트롤은 WebView 단위로 독립

- **URL/HOST 전략**
  - `PelsWebViewConfig.BASE_URL` 하나에서 호스트·포트·스킴 관리
  - `loadSubPath(subPath, query)` 로 각 메뉴별 경로·쿼리만 분리
  - Home/Retry 는 `explicitHomeUrl` → `homeUrl` → `baseUrlProvider()` 순으로 결정

- **JS Bridge/상태 전략**
  - `CommonFragmentWebViewContainer` 는 이벤트를 **훅 형태로만 외부에 전달**
  - 공용/메뉴별 ViewModel 이 Web 에서 온 데이터를 저장·가공·공유
  - 여러 Fragment 가 같은 ViewModel 을 관찰하여 공통 상태를 공유

이 전략을 따르면, WebView 를 3개 이상으로 확장하더라도  
