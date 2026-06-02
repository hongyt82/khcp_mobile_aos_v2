package com.procedure.mobile.psTest.api

import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

interface PSApiService {
    /***
     * 포커스택 테스트 api
     */
    //리스트 조회
    @GET("Exam_Search_M.do")
    suspend fun examSearchM(

    ): Response<String>

    //문서 파일 정보 (overly.xml, constraints.xml, pdf url)
    @GET("Exam_Json_M.do")
    suspend fun examJsonM(
        @Query("TST_UNQ_KY_VAL") tstUnqKyVal: Int //시험고유키
    ): Response<String>

    //url 파일 다운로드
    @GET
    @Streaming
    suspend fun downloadFile(
        @Url fileUrl: String
    ): Response<ResponseBody>

    //overlay.xml 등록
    @Multipart
    @POST("CheckJsonSave_M.do")
    suspend fun checkJsonSaveM(
        @Part("TST_UNQ_KY_VAL") tstUnqKyVal: RequestBody, //시험고유키
        @Part("USER_ID") userId: RequestBody,
        @Part("USER_NM") userNm: RequestBody,
        @Part("PDF_PATH") pdfPath: RequestBody,
        @Part("FRM_OVER_JSON") frmOverJson: RequestBody,
        @Part("FRM_CONS_JSON") frmConsJson: RequestBody,
    ): Response<String>

    /***
     * stroke 관련 api
    ***/
    @GET("/api/strokes")
    suspend fun getStrokes(
        @Query("TST_UNQ_KY_VAL") tstUnqKyVal: Int
    ): Response<ResponseBody>

    @Multipart
    @POST("/api/strokes")
    suspend fun uploadStroke(
        @Part("meta") meta: RequestBody,
        @Part path: MultipartBody.Part
    ): Response<String>

    @HTTP(method = "DELETE", path = "/api/strokes", hasBody = true)
    suspend fun deleteStroke(
        @Body body: RequestBody
    ): Response<String>

    @Multipart
    @POST("/api/strokes/bulk")
    suspend fun updateStrokeList(
        @Part("meta") meta: RequestBody,
        @Part files: List<MultipartBody.Part>
    ): Response<String>
}

data class StrokeRequest(
    val TST_UNQ_KY_VAL: Int,
    val PAGE_NO : Int,
    val STROKE_SEQ: UInt,
    val STROKE_COLOR: Int?=null,
    val STROKE_WIDTH: Float?=null,
    val CREPR_ID: String?=null,
    val CRE_DT: String?=null,
    var DLTPR_ID: String?=null,
    var DLT_DT: String?=null
)


data class ExamJsonResponse(
    val FRM_OVER_JSON: String,
    val FRM_CONS_JSON: String,
    val PDF_PATH: String
)


data class ExamResponse(
    val examList: List<ExamItem>
)

data class ExamItem(

    /* =========================
     * 절차서 / 문서 기본 정보
     * ========================= */
    val PRCDOC_NO: String?,        // 절차서 번호
    val PRCDOC_NM: String?,        // 절차서명
    val PRCDOC_RVSN_NO: String?,   // 절차서 버전
    val PRCDOC_TYP: String?,       // 절차서 유형
    val PRCDOC_CFY: String?,       // 절차서 구분
    val PRCDOC_CFY_NM: String?,    // 절차서 구분명
    val DOC_TYP: String?,          // 문서 유형
    val DOC_PART_NO: String?,      // 문서 부분 번호
    val FRM_UNQ_KY_VAL: Int?,      // 서식 고유 Key
    val TST_UNQ_KY_VAL: Int?,      // 시험 고유 Key

    /* =========================
     * 시험 / 점검 정보
     * ========================= */
    val TITL_NM: String?,          // 시험/점검 제목
    val PRSTS_CFY: String?,        // 진행 상태 구분
    val PRSTS_CFY_NM: String?,     // 진행 상태명
    val ATWT_RQST_YN: String?,     // 입회 요청 여부
    val MNTRG_YN: String?,         // 모니터링 여부
    val LISTNUM: Int?,             // 리스트 번호

    /* =========================
     * 점검 시간 정보
     * ========================= */
    val CHCK_DT: String?,          // 점검 일자
    val CHCK_STRT_DT: String?,     // 점검 시작 시간
    val CHCK_END_DT: String?,      // 점검 종료 시간

    /* =========================
     * 담당자 정보
     * ========================= */
    val CHKPR_ID: String?,         // 수행자 ID
    val CHKPR_FNM: String?,        // 수행자 이름
    val CNMR_ID: String?,          // 확인자 ID
    val CNMR_FNM: String?,         // 확인자 이름
    val WRKOR_NO: String?,         // 작업자 번호

    /* =========================
     * 등록 / 시스템 정보
     * ========================= */
    val RG_DT: String?,            // 등록 일시
    val FM_RG_DT: String?,         // 서식 등록 일자
    val FNAME1: String?,           // 파일명 (또는 첨부명)

    /* =========================
     * 일부 Row 전용 필드
     * ========================= */
    val REGPR_ID: String? = null,  // 등록자 ID
    val REGPR_NM: String? = null   // 등록자명
)

@Serializable
data class StrokeMeta(
    val CHCK_SNO: Long,
    val PAGE_NO: Int,
    val STROKE_SEQ: Int,
    val STROKE_COLOR: Int,
    val STROKE_WIDTH: Float,
    val CREPR_ID: String,
    val CRE_DT: String,
    val DLT_DT: String? = null
)

@Serializable
data class StrokeResponse(
    val resultCd: String,
    val resultMsg: String
)

//val baseUrl = "http://10.53.0.21:7200/"
//var baseUrl = "http://10.53.0.21:8200/"
val baseUrl = "http://218.157.239.4:18080/mpps/"
val baseUrlStroke = "http://192.168.0.234:8084/"
val baseUrlLogIn = "http://10.53.0.21/"

fun createRetrofitService(): PSApiService {
    val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(ScalarsConverterFactory.create())
        .build()

    return retrofit.create(PSApiService::class.java)
}

fun createRetrofitServiceStroke(): PSApiService {
    val retrofit = Retrofit.Builder()
        .baseUrl(baseUrlStroke)
        .addConverterFactory(ScalarsConverterFactory.create())
        .build()

    return retrofit.create(PSApiService::class.java)
}

fun createLogInRetrofitService(): PSApiService {
    val retrofit = Retrofit.Builder()
        .baseUrl(baseUrlLogIn)
        .addConverterFactory(ScalarsConverterFactory.create())
        .build()

    return retrofit.create(PSApiService::class.java)
}

fun createRetrofitUploadService(): PSApiService {
    val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    return retrofit.create(PSApiService::class.java)
}