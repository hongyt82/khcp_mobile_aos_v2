# 타임스탬프·스트로크 API (PSApiService)

Base URL: `PelsGlobalConfig.getTimeStampApiUrl()`

Retrofit 인터페이스: `api/PSApiService.kt`  
호출 주체: `manager/StrokeSendQueueManager.kt`  
팩토리: `createRetrofitServiceStroke()`

PDF 뷰어에서 발생하는 필기·페이지 추가/삭제·이미지 첨부 이벤트를 서버에 동기화합니다.  
이벤트는 로컬 DB(`StrockeDBHelper`)에 큐잉된 뒤 순차·배치 전송됩니다.

---

## API 목록 요약

| 메서드 | HTTP | 경로 | 용도 |
|--------|------|------|------|
| `getStrokes` | GET | `/pels/api/strokes` | 스트로크 조회 |
| `uploadStroke` | POST (multipart) | `/pels/api/strokes/insert` | 스트로크 단건 추가 |
| `deleteStroke` | POST | `/pels/api/strokes/delete` | 스트로크 단건 삭제 |
| `updateStrokeList` | POST (multipart) | `/pels/api/strokes/bulk` | 스트로크 배치 추가/삭제 |
| `updatePage` | POST | `/pels/api/pages/insert` | 페이지 단건 추가 |
| `deletePage` | POST | `/pels/api/pages/delete` | 페이지 단건 삭제 |
| `updatePageList` | POST | `/pels/api/pages/bulk` | 페이지 배치 |
| `updatePicture` | POST | `/pels/api/images/insert` | 이미지 단건 추가/변경/이동 |
| `deletePicture` | POST | `/pels/api/images/delete` | 이미지 단건 삭제 |
| `updatePictureList` | POST | `/pels/api/images/bulk` | 이미지 배치 |

응답 타입: 대부분 `Call<String>` (HTTP 2xx = 성공, 본문은 단순 문자열)

---

## 공통 요청 본문: TIME_STAMP_ITEM

모든 이벤트는 `TIME_STAMP_ITEM` JSON으로 직렬화됩니다 (`datas/TIME_STAMP_ITEM.kt`).

| JSON 필드 | 타입 | 설명 |
|-----------|------|------|
| `EVENT_TYP_SQNO` | Int | 이벤트 유형 (아래 `TSI_TYPE` 참조) |
| `PWPL_ID` | String | 발전소 ID |
| `CHCK_SNO` | Long | 시험(문서) 고유키 |
| `PAGE_CNT` | Int | 페이지 번호 |
| `INSRTN_PAGE_CNT` | Int | 추가 페이지 시퀀스 (없으면 0) |
| `USER_ID` | String | 사용자 ID |
| `USER_FNM` | String | 사용자 이름 |
| `CHKPR_BLNG_JBPS_NM` | String? | 추가 수행자 이름 |
| `EVENT_CRTE_DT` | String | 이벤트 발생 시각 (한국 시간) |
| `PDF_PAGE_CNT` | Int | PDF 원본 페이지 번호 (없으면 0) |
| `STRK_SEQ` | Int? | 스트로크 시퀀스 (스트로크 이벤트 시) |
| `STROKE` | Object? | 스트로크 메타 (`TSI_STROKE`) |
| `IMG_ID` | String? | 이미지 컨테이너 ID |
| `IMAGE` | Object? | 이미지 메타 (`TSI_IMAGE`) |

### EVENT_TYP_SQNO (TSI_TYPE)

| 값 | enum | 설명 |
|----|------|------|
| 1 | `PAGE_ADD` | 페이지 추가 |
| 2 | `PAGE_DEL` | 페이지 삭제 |
| 3 | `STROKE_ADD` | 스트로크 추가 |
| 4 | `STROKE_DEL` | 스트로크 삭제 |
| 5 | `IMAGE_ADD` | 사진 컨테이너 추가 |
| 6 | `IMAGE_CHANGE_URL` | 사진 URL 변경 |
| 7 | `IMAGE_MOVE` | 사진 이동 |
| 8 | `IMAGE_DEL` | 사진 삭제 |

### STROKE (TSI_STROKE)

| 필드 | 타입 | 설명 |
|------|------|------|
| `X_CRDNT` | Float | 시작점 X |
| `Y_CRDNT` | Float | 시작점 Y |
| `LINE_SNO` | Int | 선 색상 |
| `LINE_ETT` | Float | 선 두께 |

### IMAGE (TSI_IMAGE)

| 필드 | 타입 | 설명 |
|------|------|------|
| `X_CRDNT` | Float | X 좌표 |
| `Y_CRDNT` | Float | Y 좌표 |
| `WDTH_NUMV` | Float | 너비 |
| `HDTH_NUMV` | Float | 높이 |
| `URL_INFO` | String? | URL 변경 시 이미지 URL |

---

## 1. GET /pels/api/strokes — 스트로크 조회

### 요청

| Query | 타입 | 설명 |
|-------|------|------|
| `CHCK_SNO` | Int | 시험 고유키 |

### 응답

`ResponseBody` (바이너리/JSON — 앱 내 직접 호출부는 제한적)

---

## 2. POST /pels/api/strokes/insert — 스트로크 추가

### 요청 (multipart/form-data)

| Part | 이름 | Content-Type | 설명 |
|------|------|--------------|------|
| meta | `meta` | `application/json; charset=utf-8` | `TIME_STAMP_ITEM` JSON (`EVENT_TYP_SQNO=3`, `STROKE` 포함) |
| file | `file` | `application/octet-stream` | 좌표 바이너리 (Short 배열, Little Endian) |

**좌표 바이너리**: `PathDeltaData.points`의 각 Short를 `ByteBuffer(LITTLE_ENDIAN)`으로 직렬화

**파일명 규칙**: `{PWPL_ID}_{CHCK_SNO}_{PAGE_CNT}_{STRK_SEQ}.bin`

### 응답

`String` (HTTP 2xx)

---

## 3. POST /pels/api/strokes/delete — 스트로크 삭제

### 요청

| 항목 | 값 |
|------|-----|
| Content-Type | `application/json; charset=utf-8` |
| Body | `TIME_STAMP_ITEM` (`EVENT_TYP_SQNO=4`, `STRK_SEQ` 포함, `STROKE` 없음) |

### 응답

`String` (HTTP 2xx)

---

## 4. POST /pels/api/strokes/bulk — 스트로크 배치

### 요청 (multipart/form-data)

| Part | 이름 | 설명 |
|------|------|------|
| meta | `meta` | `TIME_STAMP_ITEM` **배열** JSON |
| files | `files` (복수) | 추가 이벤트(`STROKE_ADD`)마다 좌표 바이너리 Part |

삭제 이벤트(`STROKE_DEL`)는 meta 배열에만 포함되고 파일 Part는 없습니다.

### 응답

`String` (HTTP 2xx)

---

## 5. POST /pels/api/pages/insert — 페이지 추가

### 요청

| 항목 | 값 |
|------|-----|
| Content-Type | `application/json; charset=utf-8` |
| Body | `TIME_STAMP_ITEM` (`EVENT_TYP_SQNO=1`) |

페이지 정보 소스: `PagePPCEventInfo` (`PAGE_NO`, `PAGE_ADD_SEQ`, `PDF_PAGE_NO`)

### 응답

`String` (HTTP 2xx)

---

## 6. POST /pels/api/pages/delete — 페이지 삭제

### 요청

Body: `TIME_STAMP_ITEM` (`EVENT_TYP_SQNO=2`)

### 응답

`String` (HTTP 2xx)

---

## 7. POST /pels/api/pages/bulk — 페이지 배치

### 요청

Body: `TIME_STAMP_ITEM` **배열** JSON (최대 100건 배치)

### 응답

`String` (HTTP 2xx)

---

## 8. POST /pels/api/images/insert — 이미지 추가/변경/이동

### 요청

Body: `TIME_STAMP_ITEM` with:

- `EVENT_TYP_SQNO`: 5(추가), 6(URL변경), 7(이동)
- `IMG_ID`: 첨부 컨테이너 ID
- `IMAGE`: `TSI_IMAGE` (좌표·크기·`URL_INFO`)

소스: `AttachmentPPCEventInfo`

### 응답

`String` (HTTP 2xx)

---

## 9. POST /pels/api/images/delete — 이미지 삭제

### 요청

Body: `TIME_STAMP_ITEM` (`EVENT_TYP_SQNO=8`, `IMG_ID` 포함)

### 응답

`String` (HTTP 2xx)

---

## 10. POST /pels/api/images/bulk — 이미지 배치

### 요청

Body: `TIME_STAMP_ITEM` **배열** JSON (최대 100건)

### 응답

`String` (HTTP 2xx)

---

## 큐 처리 우선순위

`StrokeSendQueueManager.processQueue()` 배치 모드:

1. 페이지 이벤트 (단건 또는 bulk, 최대 100)
2. 이미지 이벤트 (단건 또는 bulk, 최대 100)
3. 스트로크 이벤트 (단건 또는 bulk, 최대 100)

실패 시 WorkManager 기반 재시도 (`StrokeSendQueueWorker`).  
오류는 `PelsPSApiBugReporter`로 BugReport에 기록됩니다.

---

## 이벤트 발생 → API 매핑

| PDF 뷰어 이벤트 (`CtrlLog`) | TSI_TYPE | API |
|-----------------------------|----------|-----|
| `DOControlType.DRAWING` (점 있음) | `STROKE_ADD` (3) | `strokes/insert` |
| `DOControlType.DRAWING` (점 없음) | `STROKE_DEL` (4) | `strokes/delete` |
| `DOControlType.ADD_PAGE` | `PAGE_ADD` (1) | `pages/insert` |
| `DOControlType.REMOVE_PAGE` | `PAGE_DEL` (2) | `pages/delete` |
| `ATTACHMENT ADD` | `IMAGE_ADD` (5) | `images/insert` |
| `ATTACHMENT CHANGE_URL` | `IMAGE_CHANGE_URL` (6) | `images/insert` |
| `ATTACHMENT CHANGE_LAYOUT` | `IMAGE_MOVE` (7) | `images/insert` |
| `ATTACHMENT REMOVE` | `IMAGE_DEL` (8) | `images/delete` |
