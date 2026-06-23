# API 호출 위치 매핑

각 API가 앱의 어느 화면·매니저에서 호출되는지 정리한 문서입니다.  

---

## PELS 수행기록 API (PelsApi)

| API | 호출 클래스 | 트리거 / 용도 |
|-----|-------------|---------------|
| `login` (`Login_M.do`) | `PelsLoginViewModel` | 로그인 화면 사번 입력 후 로그인 |
| `login` | `PelsIntroActivity` | SSO 성공 시 세션 저장 (API 직접 호출 아님, SSO 데이터 사용) |
| `examSearchM` | `PelsMyDocListViewModel` | 내 검색이력 메뉴 목록 로드 |
| `examEtcFileListM` | `PelsTestExamEtcFileListApiActivity` | 테스트 화면 수동 호출 |
| `examDetailM` | `PelsMainViewModel` | 문서 열기 시 상세·PDF 경로 조회 |
| `examDetailM` | `PelsMyDocListViewModel` | 내 검색이력에서 문서 선택 |
| `examDetailM` | `PelsPdfDownloadViewModel` | 대기/진행/완료 문서 목록에서 PDF 다운로드 |
| `examCfyUpdateM` | `DocUploadQueueManager` | 문서 상태 변경 큐 (`DS` 타입, R/F/C) |
| `examJsonSaveM` | `DocUploadQueueManager` | Overlay JSON 저장 큐 (`DU` 타입) |
| `fileUpload` | `DocUploadQueueManager` | 카메라/갤러리 이미지 업로드 큐 (`DI` 타입) |
| `downloadFile` | `PelsMainViewModel` | PDF·첨부 파일 스트리밍 다운로드 |
| `downloadFile` | `PelsMyDocListViewModel` | 내 검색이력 PDF 다운로드 |
| `downloadFile` | `PelsPdfDownloadViewModel` | 작업문서 PDF 다운로드 |

---

## 타임스탬프 API (PSApiService)

| API | 호출 클래스 | 트리거 / 용도 |
|-----|-------------|---------------|
| `uploadStroke` | `StrokeSendQueueManager` | PDF 필기 추가 |
| `deleteStroke` | `StrokeSendQueueManager` | PDF 필기 삭제 |
| `updateStrokeList` | `StrokeSendQueueManager` | 필기 이벤트 배치 (≤100건) |
| `updatePage` | `StrokeSendQueueManager` | 페이지 추가 |
| `deletePage` | `StrokeSendQueueManager` | 페이지 삭제 |
| `updatePageList` | `StrokeSendQueueManager` | 페이지 이벤트 배치 |
| `updatePicture` | `StrokeSendQueueManager` | 이미지 추가/URL변경/이동 |
| `deletePicture` | `StrokeSendQueueManager` | 이미지 삭제 |
| `updatePictureList` | `StrokeSendQueueManager` | 이미지 이벤트 배치 |
| `getStrokes` | — | 인터페이스 정의만 존재, 앱 내 직접 호출부 없음 |

**이벤트 진입점**: PDF 뷰어 `CtrlLog` → `StrokeSendQueueManager.enqueue()`

---

## WebSocket

| 메시지 유형 | 호출 경로 | 트리거 |
|-------------|-----------|--------|
| `request` | `DOWebSocketConnection.start()` 이후 | PDF 협업 방 입장 |
| `broadcast movePage` | `DOWebSocketMessageBuilder` | 페이지 이동 동기화 |
| `broadcast setForm` | `DOWebSocketMessageBuilder` | 폼 컨트롤 값 동기화 |
| `chat` | `DOChatMessageSender` | 협업 채팅 전송 |

---

---

## 테스트 Activity 매핑

| Activity | API 메서드 |
|----------|------------|
| `PelsTestLoginApiActivity` | `login` |
| `PelsTestExamSearchApiActivity` | `examSearchM` |
| `PelsTestExamEtcFileListApiActivity` | `examEtcFileListM` |
| `PelsTestExamDetailApiActivity` | `examDetailM` |
| `PelsTestExamCfyUpdateApiActivity` | `examCfyUpdateM` |
| `PelsTestExamJsonSaveApiActivity` | `examJsonSaveM` |
| `PelsTestFileUploadCameraActivity` | `sampleApi().fileUpload` |
| `PelsTestCameraCaptureAndUploadActivity` | `sampleApi().fileUpload` |

---

## 세션·클라이언트 재생성

| 이벤트 | 동작 |
|--------|------|
| 로그인 성공 | `PelsLoginSessionStore.setLoginResponse` |
| 로그인 화면 진입 | `PelsApiClient.pelsApi().resetService()` |
| Base URL 변경 | `PelsApiClient.reset()` |
| 타임스탬프 URL 변경 | `StrokeSendQueueManager.resetApiService()` |

이후 API 호출 시 `USER_ID` 등은 `PelsLoginSessionStore`에서 조회합니다.
