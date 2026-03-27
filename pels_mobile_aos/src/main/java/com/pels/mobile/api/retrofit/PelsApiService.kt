package com.pels.mobile.api.retrofit

import com.pels.mobile.api.data.SampleItem
import com.pels.mobile.api.data.SamplePostRequest
import com.pels.mobile.api.data.SamplePostResponse
import com.pels.mobile.api.data.dto.response.PelsLoginMResponse
import com.pels.mobile.api.data.dto.response.PelsExamSearchMItemResponse
import com.pels.mobile.api.data.dto.response.PelsExamDetailMResponse
import com.pels.mobile.api.data.dto.response.PelsExamCfyUpdateMResponse
import com.pels.mobile.api.data.dto.response.PelsExamJsonSaveMResponse
import com.pels.mobile.api.data.dto.response.PelsFileUploadResponse
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

/**
 * Retrofit API 서비스 인터페이스 (견본).
 * 새 API 추가 시 GET(@Path, @Query)·POST(@Body, @Header) 예시를 참고해 정의한다.
 * suspend 함수, 반환 타입 Response<T> 또는 T.
 */
interface PelsApiService {

    // ========== GET 예시 ==========

    /** GET 예시 1: Path 단건 조회 */
    @GET("items/{id}")
    suspend fun getItem(@Path("id") id: Int): Response<SampleItem>

    /**
     * GET 예시 2: Query 파라미터만 사용 (목록 조회)
     * 사용: getItemList(type = "A", page = 1)
     */
    @GET("items")
    suspend fun getItemList(
        @Query("type") type: String? = null,
        @Query("page") page: Int? = null,
        @Query("size") size: Int? = null
    ): Response<List<SampleItem>>

    /** GET 예시 3: Path + Query */
    @GET("items/{category}/list")
    suspend fun getListByCategory(
        @Path("category") category: String,
        @Query("sort") sort: String? = null
    ): Response<List<SampleItem>>

    /** GET 예시 4: 스트리밍 (파일 다운로드) */
    @GET("items/{id}/download")
    @Streaming
    suspend fun downloadItem(@Path("id") id: Int): Response<ResponseBody>

    // ========== POST 예시 ==========

    /** POST 예시 1: Body 요청/응답 */
    @POST("items")
    suspend fun createItem(@Body request: SamplePostRequest): Response<SamplePostResponse>

    /** POST 예시 2: Body + 커스텀 헤더 */
    @POST("items/upload")
    @Headers("Content-Type: application/json")
    suspend fun uploadItem(
        @Header("X-Custom-Id") customId: String,
        @Body request: SamplePostRequest
    ): Response<SamplePostResponse>

    /** POST 예시 3: 응답 본문 없음 */
    @POST("items/{id}/action")
    suspend fun executeAction(
        @Path("id") id: Int,
        @Body request: SamplePostRequest
    ): Response<Unit>

    // ========== LOGIN (이미지 기준: Login_M.do) ==========
    /**
     * Login_M.do (GET)
     *
     * - request: USER_ID query param
     * - response: 이미지 기준 JSON object
     *
     * 최종 호출 URL = [PelsApiConfig.baseUrl] + "Login_M.do" (+ query)
     */
    @GET("Login_M.do")
    suspend fun loginM(
        @Query("USER_ID") userId: String
    ): Response<PelsLoginMResponse>

    // ========== EXAM_SEARCH (Exam_Search_M.do) ==========
    /**
     * Exam_Search_M.do (GET)
     *
     * - request: USER_ID query param
     * - response: JSON array
     */
    @GET("Exam_Search_M.do")
    suspend fun examSearchM(
        @Query("USER_ID") userId: String
    ): Response<List<PelsExamSearchMItemResponse>>

    // ========== EXAM_DETAIL (Exam_Detail_M.do) ==========
    /**
     * Exam_Detail_M.do (GET)
     *
     * - request: CHCK_SNO query param
     * - response: JSON object
     */
    @GET("Exam_Detail_M.do")
    suspend fun examDetailM(
        @Query("CHCK_SNO") chckSno: Long
    ): Response<PelsExamDetailMResponse>

    // ========== EXAM_CFY_UPDATE (Exam_CFY_Update_M.do) ==========
    /**
     * Exam_CFY_Update_M.do (GET)
     *
     * - request:
     *   - CHCK_SNO
     *   - PRSTS_CFY (R/F/C)
     * - response: JSON object (callMethod/resultMsg/resultCd)
     */
    @GET("Exam_CFY_Update_M.do")
    suspend fun examCfyUpdateM(
        @Query("CHCK_SNO") chckSno: Long,
        @Query("PRSTS_CFY") prstsCfy: String
    ): Response<PelsExamCfyUpdateMResponse>

    // ========== EXAM_JSON_SAVE (Exam_JsonSave_M.do) ==========
    /**
     * Exam_JsonSave_M.do (POST)
     *
     * - request:
     *   - CHCK_SNO
     *   - FRM_OVER_JSON
     * - response: JSON object (callMethod/resultMsg/resultCd)
     */
    @FormUrlEncoded
    @POST("Exam_JsonSave_M.do")
    suspend fun examJsonSaveM(
        @Field("CHCK_SNO") chckSno: Long,
        @Field("FRM_OVER_JSON") frmOverJson: String
    ): Response<PelsExamJsonSaveMResponse>

    // ========== FILE_UPLOAD (FileUpload.do) ==========
    /**
     * FileUpload.do (Multipart POST)
     *
     * - host: [PelsApiConfig.baseUrl] (현재 앱에서 사용하는 API host)
     * - request: multipart/form-data (file part)
     * - response: JSON object { "FILE_PATH": "..." }
     */
    @Multipart
    @POST("FileUpload.do")
    suspend fun fileUpload(
        @Part file: MultipartBody.Part
    ): Response<PelsFileUploadResponse>

    /**
     * downloadFile(streaming)
     *
     * - request:
     *   - fileUrl     *
     * - response: ResponseBody -> 파일
     */
    @GET
    @Streaming
    suspend fun downloadFile(
        @Url fileUrl: String
    ): Response<ResponseBody>

}
