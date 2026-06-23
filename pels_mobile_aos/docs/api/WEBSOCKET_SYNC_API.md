# WebSocket 실시간 동기화 API

PDF 뷰어 협업(페이지 동기화·폼 값 공유·채팅)에 사용하는 WebSocket 프로토콜입니다.
수행기록에서는 현재 동기화 서버는 음영지역에 대한 제약이 있어서 지원 기능 항목에서는 제외되었지만 
향후에 무선망이 각 사업소별로 어느정도 보편화 된 이후에나 사용이 가능하지 않을까 예상함.

| 항목 | 소스 |
|------|------|
| 연결 관리 | `api/syncapi/websocket/DOWebSocketConnection.kt` |
| 메시지 빌더 | `api/syncapi/websocket/DOWebSocketMessageBuilder.kt` |
| 수신 처리 | `DOWebSocketEventHandler`, `DORoomStateMessageHandler` |
| 채팅 | `api/syncapi/chats/` |

---

## 연결 정보

| 항목 | 값 (코드 기본값)                                                 |
|------|------------------------------------------------------------|
| URL | `예시 > ws://192.168.0.83:8600 URL 은 배포된 서버에 주소에 기준으로 설정 필요` |
| Room ID | `CHCK_SNO` (시험 고유키 문자열)                                    |
| 프로토콜 | OkHttp WebSocket                                           |

서버가 동일 `roomId` + `clientKey` 중복 연결을 감지하면 close code `4000`으로 연결을 끊을 수 있습니다 (`onDuplicateRoom` 콜백).

---

## 메시지 공통 구조

모든 전송 메시지는 JSON 문자열이며 최상위 필드는 다음과 같습니다.

| 필드 | 타입 | 설명 |
|------|------|------|
| `roomId` | String | 협업 방 ID (`CHCK_SNO`) |
| `type` | String | `request` / `broadcast` / `chat` |
| `value` | Object? | `broadcast`, `chat` 시 페이로드 |

---

## 1. type: request — 방 입장 요청

### 요청 (클라이언트 → 서버)

```json
{
  "roomId": "{CHCK_SNO}",
  "type": "request"
}
```

**빌더**: `DOWebSocketMessageBuilder.buildRequest(roomId)`

### 응답

서버 측 방 상태·동기화 데이터는 `DORoomStateMessageHandler`에서 수신 처리합니다.

---

## 2. type: broadcast — 이벤트 브로드캐스트

### 2-1. movePage — 페이지 이동 동기화

#### 요청

```json
{
  "roomId": "{CHCK_SNO}",
  "type": "broadcast",
  "value": {
    "event": "movePage",
    "page": "{pageNumber}"
  }
}
```

| value 필드 | 타입 | 설명 |
|------------|------|------|
| `event` | String | `"movePage"` 고정 |
| `page` | String | 이동할 페이지 번호 (문자열) |

**빌더**: `buildBroadcastMovePage(roomId, page)`

---

### 2-2. setForm — 폼 컨트롤 값 동기화

#### 요청

```json
{
  "roomId": "{CHCK_SNO}",
  "type": "broadcast",
  "value": {
    "event": "setForm",
    "formId": "{controlId}",
    "value": "{controlValue}",
    "page": {pageNumber},
    "type": "{ctrlType}"
  }
}
```

| value 필드 | 타입 | 필수 | 설명 |
|------------|------|------|------|
| `event` | String | Y | `"setForm"` 고정 |
| `formId` | String | Y | 컨트롤 ID |
| `value` | String | Y | 컨트롤 값 |
| `page` | Int | Y | 페이지 번호 |
| `type` | String | N | 컨트롤 타입 (`checkbox`, `text`, `calendar` 등) |

**빌더**: `buildBroadcastSetForm(roomId, formId, value, page, ctrlType)`

---

## 3. type: chat — 채팅 메시지

### 요청

```json
{
  "roomId": "{CHCK_SNO}",
  "type": "chat",
  "value": {
    "senderDept": "{dept}",
    "senderId": "{userId}",
    "senderName": "{userName}",
    "message": "{text}",
    "createdAt": "{timestamp}"
  }
}
```

| value 필드 | 타입 | 설명 |
|------------|------|------|
| `senderDept` | String? | 발신자 부서 |
| `senderId` | String? | 발신자 ID |
| `senderName` | String? | 발신자 이름 |
| `message` | String | 메시지 본문 |
| `createdAt` | String | 생성 시각 |

**빌더**: `buildChat(roomId, senderDept, senderId, senderName, message, createdAt)`

**처리**: `DOChatMessageSender` / `DOChatMessageRecvHandler` / `DOChatViewModel`

---

## REST API와의 관계

| 구분 | WebSocket | REST (PSApiService / PelsApi) |
|------|-----------|-------------------------------|
| 필기·페이지·이미지 영구 저장 | — | `PSApiService` 타임스탬프 API |
| 실시간 페이지·폼 동기화 | `broadcast` | — |
| Overlay JSON 영구 저장 | — | `Exam_JsonSave_M.do` |
| 채팅 | `chat` | — |

WebSocket은 **실시간 협업 상태 공유**, REST는 **영구 데이터 저장·조회** 역할로 분리되어 있습니다.
