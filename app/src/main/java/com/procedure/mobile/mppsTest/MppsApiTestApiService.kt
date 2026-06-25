package com.procedure.mobile.mppsTest

import com.procedure.mobile.psTest.api.PSApiService
import com.procedure.mobile.psTest.api.baseUrl
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query


interface MppsApiTestApiService {
    /***
     * 포커스택 테스트 api
     */
    //로그인
    @GET("Login_M.do")
    suspend fun loginM(
        @Query("USER_ID") userId: String
    ): Response<String>

    //리스트 조회
    @GET("Form_Search_M.do")
    suspend fun formSearchM(
        @Query("USER_ID") userId: String,
        @Query("PRCDOC_CFY") prcDocCfy: String
    ): Response<String>

    //리스트 조회
    @GET("Etc_Form_Search_M.do")
    suspend fun etcFormSearchM(
        @Query("USER_ID") userId: String
    ): Response<String>

    //리스트 조회
    @GET("Exam_Search_M.do")
    suspend fun examSearchM(
        @Query("PRCDOC_CFY") prcDocCfy: String,
        @Query("PRSTS_CFY_M") prstsCfyM: String
    ): Response<String>

    //문서 조회
    @GET("Exam_Detail_M.do")
    suspend fun examDetailM(
        @Query("PWPL_ID") pwplId: String,
        @Query("CHCK_SNO") chckSId: String
    ): Response<String>

    //공지 사항 조회 (GRUP_CFY_CD - A:고장신고,B:자료실, C:공지사항)
    @GET("Board_Search_M.do")
    suspend fun boardSearchM(
        @Query("GRUP_CFY_CD") grupCfyCd: String
    ): Response<String>


//    //문서 파일 정보 (overly.xml, constraints.xml, pdf url)
//    @GET("Exam_Json_M.do")
//    suspend fun examJsonM(
//        @Query("TST_UNQ_KY_VAL") tstUnqKyVal: Int //시험고유키
//    ): Response<String>
//
//    //url 파일 다운로드
//    @GET
//    @Streaming
//    suspend fun downloadFile(
//        @Url fileUrl: String
//    ): Response<ResponseBody>
//
//    //overlay.xml 등록
//    @Multipart
//    @POST("CheckJsonSave_M.do")
//    suspend fun checkJsonSaveM(
//        @Part("TST_UNQ_KY_VAL") tstUnqKyVal: RequestBody, //시험고유키
//        @Part("USER_ID") userId: RequestBody,
//        @Part("USER_NM") userNm: RequestBody,
//        @Part("PDF_PATH") pdfPath: RequestBody,
//        @Part("FRM_OVER_JSON") frmOverJson: RequestBody,
//        @Part("FRM_CONS_JSON") frmConsJson: RequestBody,
//    ): Response<String>
}

val baseMppsUrl = "http://10.53.0.21:7200/mpps/"

fun createRetrofitServiceMppsTest(): MppsApiTestApiService {
    val retrofit = Retrofit.Builder()
        .baseUrl(baseMppsUrl)
        .addConverterFactory(ScalarsConverterFactory.create())
        .build()

    return retrofit.create(MppsApiTestApiService::class.java)
}