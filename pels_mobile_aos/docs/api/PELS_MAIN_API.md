# PELS 수행기록 단말기 API (PelsApiService)

Base URL: `PelsGlobalConfig.getPelsAipUrl()`

Retrofit 인터페이스: `api/retrofit/PelsApiService.kt`  
비즈니스 래퍼: `api/module/PelsApi.kt`  
진입점: `PelsApiClient.pelsApi()`

---

## API 목록 요약

| # | 메서드 | 경로 | HTTP | 용도 |
|---|--------|------|------|------|
| 1 | `loginM` | `Login_M.do` | GET | 사용자 정보 조회(로그인) |
| 2 | `examSearchM` | `Exam_Search_M.do` | GET | 시험정보 목록 조회 |
| 3 | `examEtcFileListM` | `Exam_EtcFileList_M.do` | GET | 나의 업로드파일 목록 |
| 4 | `examDetailM` | `Exam_Detail_M.do` | GET | 시험정보 상세(PDF·JSON) |
| 5 | `examCfyUpdateM` | `Exam_CFY_Update_M.do` | GET | 시험 진행상태 변경 |
| 6 | `examJsonSaveM` | `Exam_JsonSave_M.do` | POST | 시험 Overlay JSON 저장 |
| 7 | `fileUpload` | `FileUpload.do` | POST (multipart) | 이미지 파일 업로드 |
| 8 | `downloadFile` | `@Url` (전체 URL) | GET (streaming) | PDF·첨부 파일 다운로드 |

---

## 1. Login_M.do — 사용자 정보 조회

### 요청

| 항목 | 값 |
|------|-----|
| HTTP | `GET` |
| URL | `{baseUrl}Login_M.do` |
| Content-Type | — (Query only) |

**Query Parameters**

| 파라미터 | 타입 | 필수 | DTO 필드 | 설명 |
|----------|------|------|----------|------|
| `USER_ID` | String | Y | `PelsLoginMRequest.userId` | 사번 |

**요청 DTO**: `PelsLoginMRequest(userId: String)`

### 응답

**응답 DTO**: `PelsLoginMResponse` (JSON Object)

| JSON 필드 | Kotlin 필드 | 타입 | 설명 |
|-----------|-------------|------|------|
| `USER_ID` | `userId` | String? | 사번 |
| `USER_NAME` | `userName` | String? | 이름 |
| `DEPT_NM` | `deptNm` | String? | 부서명 |
| `DEPT_CD` | `deptCode` | String? | 부서코드 |
| `PLANT` | `plant` | String? | 발전소 코드 |
| `PLANT_DESC` | `plantDesc` | String? | 발전소 설명 |
| `UNIT_TYPE` | `unitType` | String? | 단위 유형 |
| `TYPE_CD` | `typeCd` | String? | 유형 코드 |
| `PCODE` | `pcode` | String? | P코드 |
| `TYPE_DESC` | `typeDesc` | String? | 유형 설명 |
| `JIKJE1`~`JIKJE5` | `jikje1`~`jikje5` | String? | 직제 정보 |
| `JJTXT`, `JJTXT1`~`JJTXT5` | `jjtxt`, `jjtxt1`~`jjtxt5` | String? | 직제 텍스트 |
| `STATUS` | `status` | String? | `"f"`이면 미등록 사번으로 처리 |

**클라이언트 성공 조건** (`PelsLoginViewModel`):

- HTTP 성공 + `status != "f"` + `userId`, `userName` 비어 있지 않음
- 성공 시 `PelsLoginSessionStore.setLoginResponse(resp)` 저장

**호출 위치**: `PelsLoginViewModel.performLogin`, `PelsIntroActivity`(SSO 경로 시 세션 저장)

---

## 2. Exam_Search_M.do — 시험정보 목록 조회

### 요청

| 항목 | 값 |
|------|-----|
| HTTP | `GET` |
| URL | `{baseUrl}Exam_Search_M.do` |

**Query Parameters**

| 파라미터 | 타입 | 필수 | DTO 필드 |
|----------|------|------|----------|
| `USER_ID` | String | Y | `PelsExamSearchMRequest.userId` |

### 응답

**응답**: JSON **배열** → `List<PelsExamSearchMItemResponse>`

| JSON 필드 | Kotlin 필드 | 타입 | 설명 |
|-----------|-------------|------|------|
| `PRCDOC_NM` | `prcDocTitl` | String? | 절차서명 |
| `PRCDOC_RVSN_NO` | `prcDocRvsnNo` | String? | 개정번호 |
| `PRCDOC_SNO` | `prcDocSno` | Long? | 절차서 일련번호 |
| `PRCDOC_NO` | `prcDocNo` | String? | 절차서 번호 |
| `PRT_NO` | `prtNo` | String? | 부품번호 |
| `CHKPR_ID` | `chkprId` | String? | 점검자 ID |
| `CHKPR_FNM` | `chkprFnm` | String? | 점검자명 |
| `CHCK_TITL` | `chckTitl` | String? | 시험 제목 |
| `CHCK_DT` | `chckDt` | String? | 시험 일자 |
| `CHCK_SNO` | `chckSno` | Long | 시험 고유키 |
| `FM_CHCK_STRT_DT` | `fmChckStrtDt` | String? | 시험 시작(포맷) |
| `CHCK_STRT_DT` | `chckStrtDt` | String? | 시험 시작일 |
| `CHCK_END_DT` | `chckEndDt` | String? | 시험 종료일 |
| `LISTNUM` | `listnum` | Long? | 목록 번호 |
| `PRSTS_CFY_NM` | `prstsCfyNm` | String? | 진행상태명 |
| `PRSTS_CFY` | `prstsCfy` | String? | 진행상태 (`R`/`F`/`C`) |
| `DOC_TYP_CD` | `docTypCd` | String? | 문서유형 코드 |
| `PWPL_ID` | `pwplId` | String? | 발전소 ID |
| `FM_RG_DT` | `fmRgDt` | String? | 등록일 |
| `FRM_NM` | `frmNm` | String? | 양식명 |

**매핑**: `toExamItem()` → 앱 내부 `ExamItem` 모델

**호출 위치**: `PelsMyDocListViewModel` (내 검색이력)

---

## 3. Exam_EtcFileList_M.do — 나의 업로드파일 목록

### 요청

| 항목 | 값 |
|------|-----|
| HTTP | `GET` |
| URL | `{baseUrl}Exam_EtcFileList_M.do` |

**Query Parameters**

| 파라미터 | 타입 | 필수 | DTO 필드 |
|----------|------|------|----------|
| `USER_ID` | String | Y | `PelsExamEtcFileListMRequest.userId` |

### 응답

서버가 **JSON 배열** 또는 **단일 객체**로 응답할 수 있어 `ResponseBody`로 수신 후 `parseExamEtcFileListMResponseJson()`으로 파싱합니다.

**응답 DTO** (`PelsExamEtcFileListMItemResponse`):

| JSON 필드 | Kotlin 필드 | 타입 | 설명 |
|-----------|-------------|------|------|
| `PWPL_ID` | `pwplId` | String? | 발전소 코드 |
| `CHCK_SNO` | `chckSno` | Long? | 시험 고유키 (상세 조회 키) |

**호출 위치**: 테스트 Activity (`PelsTestExamEtcFileListApiActivity`). 운영 WebView 메뉴와 연동 예정.

---

## 4. Exam_Detail_M.do — 시험정보 상세 조회

### 요청

| 항목 | 값 |
|------|-----|
| HTTP | `GET` |
| URL | `{baseUrl}Exam_Detail_M.do` |

**Query Parameters**

| 파라미터 | 타입 | 필수 | DTO 필드 |
|----------|------|------|----------|
| `CHCK_SNO` | Long | Y | `PelsExamDetailMRequest.chckSno` |
| `PWPL_ID` | String | Y | `PelsExamDetailMRequest.pwplId` |

### 응답

**응답 DTO**: `PelsExamDetailMResponse` (JSON Object)

| JSON 필드 | Kotlin 필드 | 타입 | 설명 |
|-----------|-------------|------|------|
| `PRCDOC_SNO` | `prcdocSno` | Long? | 절차서 일련번호 |
| `CHCK_DT` | `chckDt` | String? | 시험 일자 |
| `CHCK_START_DT` | `chckStartDt` | String? | 시험 시작 |
| `CHCK_END_DT` | `chckEndDt` | String? | 시험 종료 |
| `OWNER_ID` | `ownerId` | String? | 소유자 ID |
| `FM_RG_DT` | `fmRgDt` | String? | 등록일 |
| `PRT_NO` | `prtNo` | String? | 부품번호 |
| `TITL_NM` | `titlNm` | String? | 제목 |
| `FRM_OVER_JSON` | `frmOverJson` | String? | Overlay JSON (대용량 문자열) |
| `CHKPR_ID` | `chkprId` | String? | 점검자 ID |
| `CHKPR_FNM` | `chkprFnm` | String? | 점검자명 |
| `PDF_PATH` | `pdfPath` | String? | PDF 다운로드 URL/경로 |
| `PRCDOC_NO` | `prcDocNo` | String? | 절차서 번호 |
| `PRCDOC_RVSN_NO` | `prcDocRvsnNo` | String? | 개정번호 |
| `DOC_TYP_CD` | `docTypCd` | String? | 문서유형 |
| `PRCDOC_NM` | `prcDocNm` | String? | 절차서명 |
| `PWPL_ID` | `pwplId` | String? | 발전소 ID |
| `CHCK_TITL` | `chckTitl` | String? | 시험 제목 |
| `PRSTS_CFY_NM` | `prstsCfyNm` | String? | 진행상태명 |
| `FRM_CONS_JSON` | `frmConsJson` | String? | 구성 JSON |
| `FM_CHCK_STRT_DT` | `fmChckStrtDt` | String? | 시험 시작(포맷) |
| `FM_CHCK_END_DT` | `fmChckEndDt` | String? | 시험 종료(포맷) |
| `PRSTS_CFY` | `prstsCfy` | String? | 진행상태 |
| `FRM_NM` | `frmNm` | String? | 양식명 |

**후속 처리**: `PDF_PATH` → `downloadFile(fileUrl)`로 PDF 바이너리 수신

**호출 위치**: `PelsMainViewModel`, `PelsMyDocListViewModel`, `PelsPdfDownloadViewModel`

---

## 5. Exam_CFY_Update_M.do — 시험 진행상태 변경

### 요청

| 항목 | 값 |
|------|-----|
| HTTP | `GET` |
| URL | `{baseUrl}Exam_CFY_Update_M.do` |

**Query Parameters**

| 파라미터 | 타입 | 필수 | DTO 필드 | 설명 |
|----------|------|------|----------|------|
| `CHCK_SNO` | Long | Y | `chckSno` | 시험 고유키 |
| `PWPL_ID` | String | Y | `pwplId` | 발전소 ID |
| `PRSTS_CFY` | String | Y | `prstsCfy.code` | `R` 준비 / `F` 수행 / `C` 완료 |

**요청 DTO**: `PelsExamCfyUpdateMRequest(chckSno, pwplId, prstsCfy: PelsPrstsCfy)`

### 응답

**응답 DTO**: `PelsExamCfyUpdateMResponse`

| JSON 필드 | Kotlin 필드 | 타입 | 설명 |
|-----------|-------------|------|------|
| `callMethod` | `callMethod` | String? | 메서드명 (예: `Exam_CFY_Update`) |
| `resultMsg` | `resultMsg` | String? | 결과 메시지 |
| `resultCd` | `resultCd` | Boolean? | `true` = 성공 |

**클라이언트 성공 조건**: `resultCd == true`

**호출 위치**: `DocUploadQueueManager.sendStatusDocument` (큐 타입 `DS`)

---

## 6. Exam_JsonSave_M.do — 시험 Overlay JSON 저장

### 요청

| 항목 | 값 |
|------|-----|
| HTTP | `POST` |
| URL | `{baseUrl}Exam_JsonSave_M.do` |
| Content-Type | `application/x-www-form-urlencoded` |

**Form Fields**

| 필드 | 타입 | 필수 | DTO 필드 | 설명 |
|------|------|------|----------|------|
| `CHCK_SNO` | Long | Y | `chckSno` | 시험 고유키 |
| `PWPL_ID` | String | Y | `pwplId` | 발전소 ID |
| `FRM_OVER_JSON` | String | Y | `frmOverJson` | Overlay JSON 전체 문자열 |

**요청 DTO**: `PelsExamJsonSaveMRequest(chckSno, pwplId, frmOverJson)`

### 응답

**응답 DTO**: `PelsExamJsonSaveMResponse` (구조는 `PelsExamCfyUpdateMResponse`와 동일)

| JSON 필드 | 타입 | 설명 |
|-----------|------|------|
| `callMethod` | String? | 메서드명 (예: `Exam_JsonSave`) |
| `resultMsg` | String? | 결과 메시지 |
| `resultCd` | Boolean? | `true` = 성공 |

**클라이언트 성공 조건**: `resultCd == true`

**호출 위치**: `DocUploadQueueManager.sendUploadDocument` (큐 타입 `DU`, 로컬 overlay 파일 내용 전송)

---

## 7. FileUpload.do — 이미지 파일 업로드

### 요청

| 항목 | 값 |
|------|-----|
| HTTP | `POST` |
| URL | `{baseUrl}FileUpload.do` |
| Content-Type | `multipart/form-data` |

**Multipart Parts**

| Part 이름 | 타입 | 설명 |
|-----------|------|------|
| `file` | `MultipartBody.Part` | JPEG 이미지 (`image/jpeg`) |

### 응답

**응답 DTO**: `PelsFileUploadResponse`

| JSON 필드 | Kotlin 필드 | 타입 | 설명 |
|-----------|-------------|------|------|
| `FILE_PATH` | `FILE_PATH` | String? | 서버에 저장된 파일 경로/URL |

**후속 처리**: 반환된 `FILE_PATH`를 `ImageUploadInfo.url`에 설정 후 overlay에 반영

**호출 위치**: `DocUploadQueueManager.sendUploadImageFile` (큐 타입 `DI`)

---

## 8. downloadFile — 파일 스트리밍 다운로드

### 요청

| 항목 | 값 |
|------|-----|
| HTTP | `GET` |
| URL | `@Url fileUrl` — **전체 URL** (baseUrl 미접두) |
| Annotation | `@Streaming` |

**Query/Body**: 없음 (URL에 포함된 경로·파라미터 사용)

### 응답

| 타입 | 설명 |
|------|------|
| `ResponseBody` | PDF·첨부 파일 바이너리 스트림 |

**호출 위치**: `PelsMainViewModel`, `PelsMyDocListViewModel`, `PelsPdfDownloadViewModel`  
(`Exam_Detail_M` 응답의 `PDF_PATH` 등을 인자로 사용)

---

## 테스트 샘플 API (PelsSampleApi)

`PelsApiService`에 정의된 `items/*` 엔드포인트는 Retrofit 사용 패턴 견본입니다.  
운영 비즈니스 로직과 무관하며 `PelsApiClient.sampleApi()`로 접근합니다.

| 메서드 | HTTP | 경로 | 요청 | 응답 |
|--------|------|------|------|------|
| `getItem` | GET | `items/{id}` | Path `id` | `SampleItem` |
| `getItemList` | GET | `items?type&page&size` | Query | `List<SampleItem>` |
| `createItem` | POST | `items` | `SamplePostRequest` Body | `SamplePostResponse` |
| `downloadItem` | GET | `items/{id}/download` | Path `id` | `ResponseBody` (streaming) |
