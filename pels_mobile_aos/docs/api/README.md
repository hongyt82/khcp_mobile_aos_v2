# API 문서 개요 (pels_mobile_aos)

이 디렉터리는 **소스 코드를 수정하지 않고** 현재 구현 기준으로 API 요청·응답 스펙을 정리한 문서입니다.  
실제 엔드포인트·DTO·호출부는 `src/main/java/com/pels/mobile/api/` 이하에 정의되어 있습니다.

---

## 1. API 계층 구조

```
PelsApiClient (단일 진입점)
├── pelsApi()     → PelsApi          → PelsApiService   (수행기록 단말기 API)
├── sampleApi()   → PelsSampleApi    → PelsApiService   (견본/테스트용)
├── getService()  → PelsApiService 직접 접근
└── dispatcher() → 재시도·타임아웃·로깅 공통 처리

PSApiService (별도 Retrofit 인스턴스)
└── StrokeSendQueueManager → 필기·페이지·이미지 타임스탬프 동기화

DOWebSocketConnection
└── 실시간 협업(페이지 이동·폼 값·채팅) WebSocket
```

| 구분 | Retrofit 인터페이스 | Base URL 설정 | 모듈 래퍼 |
|------|---------------------|---------------|-----------|
| 수행기록·문서 API | `PelsApiService` | `PelsApiConfig.baseUrl` → `PelsGlobalConfig.getPelsAipUrl()` | `PelsApi` |
| 타임스탬프·스트로크 API | `PSApiService` | `PelsGlobalConfig.getTimeStampApiUrl()` | `StrokeSendQueueManager` |
| 실시간 동기화 | OkHttp WebSocket | `DOWebSocketConnection.wsUrl` (기본 `ws://192.168.0.83:8600`) | `DOWebSocketMessageBuilder` |

---

## 2. Base URL (현재 코드 기준)

`PelsGlobalConfig.isProductionMode`에 따라 Debug/Release URL이 분기됩니다.

| 용도 | Debug (`!isProductionMode`) | Release (`isProductionMode`) |
|------|----------------------------|------------------------------|
| PELS API (`getPelsAipUrl`) | `http://10.53.0.21:7200/pels/` | `http://10.53.0.21:8200/pels/` |
| 타임스탬프 API (`getTimeStampApiUrl`) | `http://10.53.0.21:7200/pels/` | `http://10.53.0.21:8200/pels/` |

`isLocalTest = true`일 때는 외부 테스트 IP(`218.157.239.4:19090` 등)로 대체됩니다.

최종 호출 URL 예: `{baseUrl}Login_M.do?USER_ID=...`

---

## 3. 공통 실행 규칙

| 항목 | 값/동작 | 소스 |
|------|---------|------|
| HTTP 클라이언트 | OkHttp + Gson | `PelsRetrofitProvider` |
| 호출 방식 | `Call<T>.execute()` (suspend 래핑) | `PelsBaseApi.execute` |
| 연결 타임아웃 | 20초 | `PelsApiConfig.connectTimeoutMs` |
| 읽기/쓰기 타임아웃 | 300초 | `PelsApiConfig.readTimeoutMs` |
| 재시도 | 최대 2회, 1초 간격 | `PelsApiConfig.retryMaxCount` |
| Dummy 모드 | `dummyMode=true` 시 로컬 응답 ByPass | `PelsApiDummyBypassInterceptor` |
| 성공 판정 (PELS API) | HTTP 2xx + body 파싱 성공 | `PelsApiDispatcher` |
| 성공 판정 (상태 변경·JSON 저장) | `resultCd == true` | `DocUploadQueueManager` 등 |

---

## 4. 문서 목록

| 문서 | 내용 |
|------|------|
| [PELS_MAIN_API.md](PELS_MAIN_API.md) | Login, Exam_Search, Exam_Detail, 상태변경, JSON 저장, 파일 업로드·다운로드 |
| [TIMESTAMP_STROKE_API.md](TIMESTAMP_STROKE_API.md) | 필기·페이지·이미지 타임스탬프 REST API (`PSApiService`) |
| [WEBSOCKET_SYNC_API.md](WEBSOCKET_SYNC_API.md) | 실시간 협업 WebSocket 메시지 형식 |
| [API_CALL_SITES.md](API_CALL_SITES.md) | 화면·매니저별 API 호출 위치 매핑 |

---

## 5. DTO 파일 위치

| 구분 | 경로 |
|------|------|
| 요청 DTO | `api/data/dto/request/` |
| 응답 DTO | `api/data/dto/response/` |
| 타임스탬프 본문 | `datas/TIME_STAMP_ITEM.kt` |
| Retrofit 선언 | `api/retrofit/PelsApiService.kt`, `api/PSApiService.kt` |
| 비즈니스 래퍼 | `api/module/PelsApi.kt` |

---

## 6. 관련 테스트 Activity

`test/actdetail/` 아래에서 개별 API를 수동 호출·검증할 수 있습니다.

| Activity | API |
|----------|-----|
| `PelsTestLoginApiActivity` | `Login_M.do` |
| `PelsTestExamSearchApiActivity` | `Exam_Search_M.do` |
| `PelsTestExamEtcFileListApiActivity` | `Exam_EtcFileList_M.do` |
| `PelsTestExamDetailApiActivity` | `Exam_Detail_M.do` |
| `PelsTestExamCfyUpdateApiActivity` | `Exam_CFY_Update_M.do` |
| `PelsTestExamJsonSaveApiActivity` | `Exam_JsonSave_M.do` |
| `PelsTestFileUploadCameraActivity` | `FileUpload.do` (sampleApi 경유) |
