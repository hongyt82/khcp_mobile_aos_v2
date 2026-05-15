package com.pels.mobile.api.module

import com.pels.mobile.api.base.PelsApiClientBase
import com.pels.mobile.api.base.PelsBaseApi
import com.pels.mobile.api.data.dto.request.PelsLoginMRequest
import com.pels.mobile.api.data.dto.response.PelsLoginMResponse
import com.pels.mobile.api.data.dto.request.PelsExamSearchMRequest
import com.pels.mobile.api.data.dto.response.PelsExamSearchMItemResponse
import com.pels.mobile.api.data.dto.request.PelsExamDetailMRequest
import com.pels.mobile.api.data.dto.response.PelsExamDetailMResponse
import com.pels.mobile.api.data.dto.request.PelsExamCfyUpdateMRequest
import com.pels.mobile.api.data.dto.response.PelsExamCfyUpdateMResponse
import com.pels.mobile.api.data.dto.request.PelsExamJsonSaveMRequest
import com.pels.mobile.api.data.dto.request.PelsExamEtcFileListMRequest
import com.pels.mobile.api.data.dto.response.PelsExamJsonSaveMResponse
import com.pels.mobile.api.data.dto.response.PelsExamEtcFileListMItemResponse
import com.pels.mobile.api.data.dto.response.PelsFileUploadResponse
import com.pels.mobile.api.data.dto.response.parseExamEtcFileListMResponseJson
import com.pels.mobile.api.retrofit.client.PelsRetrofitProvider
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import java.io.IOException

/**
 * PELS 안에서 사용하는 API 연동 모듈 모두 이곳에 선언되어 있으며 향후에도
 * 추가되면 이곳에 배치
 */
class PelsApi : PelsBaseApi() {

    private var service = PelsApiClientBase.getMainService()

    fun resetService() {
        PelsRetrofitProvider.reset()
        service = PelsApiClientBase.getMainService()
    }

    /**
     * 수행기록 단말기 API 1번 -> 사용자 정보 조회
     */
    suspend fun login(request: PelsLoginMRequest): Result<PelsLoginMResponse?> = execute {
        service.loginM(request.userId).execute()
    }

    /**
     * 수행기록 단말기 API 2번 -> 시험정보 목록 조회
     */
    suspend fun examSearchM(request: PelsExamSearchMRequest): Result<List<PelsExamSearchMItemResponse>?> =
        execute {
            service.examSearchM(request.userId).execute()
        }

    /**
     * 나의 업로드파일 조회 (Exam_EtcFileList_M.do, GET, USER_ID).
     *
     * 응답 필드: PWPL_ID, CHCK_SNO. 이후 시험상세조회 API로 PDF/JSON 수신에 CHCK_SNO 등을 사용한다.
     * 본문이 JSON 배열이거나 단일 객체일 수 있어 문자열로 수신 후 파싱한다.
     * 10 서버에서 어떻게 동작하는지 알기위해 내용 추가
     */
    suspend fun examEtcFileListM(request: PelsExamEtcFileListMRequest): Result<List<PelsExamEtcFileListMItemResponse>?> =
        runWithRetry {
            val response = service.examEtcFileListM(request.userId).execute()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code()}: ${response.message()}")
            }
            val raw = response.body()?.string().orEmpty()
            parseExamEtcFileListMResponseJson(raw)
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(it) }
        )

    /**
     * 수행기록 단말기 API 3번 -> 시험정보 상세 조회
     */
    suspend fun examDetailM(request: PelsExamDetailMRequest): Result<PelsExamDetailMResponse?> =
        execute {
            service.examDetailM(request.chckSno, request.pwplId).execute()
        }

    /**
     * 수행기록 단말기 API 4번 -> 시험 진행상태 변경
     *
     * PRSTS_CFY: R(준비), F(수행), C(완료)
     */
    suspend fun examCfyUpdateM(request: PelsExamCfyUpdateMRequest): Result<PelsExamCfyUpdateMResponse?> =
        execute {
            service.examCfyUpdateM(request.chckSno, request.pwplId, request.prstsCfy.code).execute()
        }

    /**
     * 수행기록 단말기 API 5번 -> 시험 JSON 저장
     */
    suspend fun examJsonSaveM(request: PelsExamJsonSaveMRequest): Result<PelsExamJsonSaveMResponse?> =
        execute {
            service.examJsonSaveM(request.chckSno, request.pwplId, request.frmOverJson).execute()
        }

    suspend fun downloadFile(fileUrl: String): Result<ResponseBody?> = execute {
        service.downloadFile(fileUrl).execute()
    }

    /**
     * FileUpload.do 테스트용 업로드.
     *
     * - [multipartFile]은 `MultipartBody.Part.createFormData(...)`로 생성한다.
     * - host는 [PelsApiConfig.baseUrl]을 사용한다. (별도 10.53.0.21:8200 고정 사용 안 함)
     */
    suspend fun fileUpload(multipartFile: MultipartBody.Part): Result<PelsFileUploadResponse?> =
        execute {
            service.fileUpload(multipartFile).execute()
        }
}
