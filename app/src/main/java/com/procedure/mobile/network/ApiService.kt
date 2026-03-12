package com.procedure.mobile.network

import com.procedure.mobile.data.UserInfo
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.GET
import retrofit2.Response
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

interface ApiService {
    @GET("Sign_Search_M.do")
    suspend fun searchSign(
        @Query("PPCD") ppcd: String,
        @Query("REGPR_ID") regPrId: String = UserInfo.USER_ID ?: ""
    ): String

    @Multipart
    @POST("Sign_Result_M.do")
    suspend fun uploadSign(
        @Part("PPCD") ppcd: RequestBody,
        @Part("REGPR_ID") regPrId: RequestBody,
        @Part("REGPR_NM") regPrNm: RequestBody,
        @Part("SIGN_DATA") signData: RequestBody,
    ): ResponseBody

    @GET("Board_Insert_M.do")
    suspend fun addBoard(
        @Query("GRUP_CFY_CD") grupCfyCd: String,
        @Query("BLBR_TITL_NM") blbrTitlNm: String,
        @Query("BLBR_CTT") blbrCtt: String,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("USER_NM") userNm: String = UserInfo.USER_NAME ?: "",
        @Query("REGPR_ID") regPrId: String = UserInfo.USER_ID ?: "",
        @Query("REGPR_NM") regPrNm: String = UserInfo.USER_NAME ?: "",
        ): String

    @GET("Board_Update_M.do")
    suspend fun updateBoard(
        @Query("BLBR_UNQ_KY_VAL") blbrUnqKyVal: String,
        @Query("GRUP_CFY_CD") grupCfyCd: String,
        @Query("BLBR_TITL_NM") blbrTitlNm: String,
        @Query("BLBR_CTT") blbrCtt: String,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("USER_NM") userNm: String = UserInfo.USER_NAME ?: "",
        @Query("REGPR_ID") regPrId: String = UserInfo.USER_ID ?: "",
        @Query("REGPR_NM") regPrNm: String = UserInfo.USER_NAME ?: "",
    ): String

    @GET("Board_Search_M.do")
    suspend fun getBoardList(
        @Query("GRUP_CFY_CD") grupCfyCd: String
    ): String

    @GET("LoginJson.do")
    suspend fun getLogIn(@Query("LOGIN_ID") logInId: String): String

    @GET("Message_Search_M.do")
    suspend fun getChatMessage(
        @Query("TST_UNQ_KY_VAL") tstUnqKyVal: String,
        @Query("FRM_CFY") frmCfy: String
    ): ResponseBody

    @GET("Outcome_Item_History_M.do")
    suspend fun getOutcomeItemHistory(
        @Query("FRM_ID") frmId: String,
        @Query("FRM_UNQ_KY_VAL") frmUnqKyVal: Int,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: ""
    ): String

    @GET("Exam_Search_M.do")
    suspend fun getDocList(
        @Query("PRCDOC_CFY") prcDocCFY: String,
        @Query("PRSTS_CFY_M") prstsCfyM:String,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: ""

    ): String

    @GET("Exam_Search_M.do")
    suspend fun getCheckFormList(
        @Query("PRCDOC_CFY") prcDocCFY: String,
        @Query("FRM_UNQ_KY_VAL") frmUnqKyVal: String,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: ""
    ): String

    @GET("Form_Popup_M.do?PRCDOC_CFY=M")
    suspend fun getCheckFormTypeList(
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: ""
    ): String

    @GET("JobViewer_M.do")
    suspend fun getPjbData(
        @Query("TST_UNQ_KY_VAL") tstUnqKyVal: Int,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: ""
    ): String

    @GET("Etc_Form_Search_M.do?FRM_CFY=PDF")
    suspend fun getFormPDFList(@Query("USER_ID") userId: String = UserInfo.USER_ID ?: ""): String

    @GET("Etc_Outcome_Search_M.do?FRM_CFY=PDF")
    suspend fun getOutcomeFormPDFList(
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: ""
    ): String

    @GET("Outcome_Item_Search_M.do")
    suspend fun getOutcomeListData(
        @Query("TST_UNQ_KY_VAL") tstUnqKyVal: Int,
        @Query("FRM_UNQ_KY_VAL") frmUnqKyVal: Int
    ): String

    @GET("Words_Search_M.do")
    suspend fun getWordsList(
        @Query("PRCDOC_CFY") tstUnqKyVal: String,
        @Query("PRCDOC_UNQ_KY_VAL") frmUnqKyVal: Int
    ): String

    @GET("Exam_Insert_M.do")
    suspend fun createCheckForm(
        @Query("FRM_UNQ_KY_VAL") frmUnqKyVal: String,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("USER_NM") userNm: String = UserInfo.USER_NAME ?: "",
        @Query("CHCK_STRT_DT") chckStrtId: String,
        @Query("CHCK_END_DT") chckEndId: String,
        @Query("TITL_NM") titlNm: String,
        @Query("CHKPR_ID") chkprId: String,
        @Query("CHKPR_FNM") chkprFnm: String,
    ): String

    @GET("Exam_FormId_Result_M.do")
    suspend fun setToDb(
        @Query("TST_UNQ_KY_VAL") tstUnqKyVal: Int,
        @Query("FRM_ID") frmId: String,
        @Query("ATCT_CFY") atctCfy: String,
        @Query("AGMST_VAL") agmstVal: String?,
        @Query("REGPR_ID") regprId: String,
        @Query("REGPR_NM") regprNm: String,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: ""
    ): String

    @GET("Exam_CFY_Update.do")
    suspend fun setCfy(
        @Query("TST_UNQ_KY_VAL") tstUnqKyVal: Int,
        @Query("PRSTS_CFY") prstsCfy: String,
        @Query("FRM_PAGE_NO") frmPageNo: String = "",
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("REGPR_ID") regPrId: String = UserInfo.USER_ID ?: "",
        @Query("REGPR_NM") regPrNm: String = UserInfo.USER_NAME ?: "",
    ): String

    @Multipart
    @POST("Ozd_Upload.do")
    suspend fun uploadFile(
        @Part("TST_UNQ_KY_VAL") tstUnqKyVal: RequestBody,
        @Part("DIV") divV: RequestBody, // 신규면 INSERT, 수정이면 update
        @Part("CLASS") classV: RequestBody, // FRM:정주기, JOB:작업전회의, FRM_MNT:점검관리, ETC_FRM:일반양식
        @Part("REGPR_ID") regPrId: RequestBody,
        @Part("REGPR_NM") regPrNm: RequestBody,
        @Part("UNQ_ID") unqId: RequestBody,
        @Part("NOTN_DCR") notnDcr: RequestBody,
        @Part("NOTN_CTT") notnCtt: RequestBody,
        @Part("USER_ID") userId: RequestBody,
        @Part file: MultipartBody.Part
    ): ResponseBody

    @Multipart
    @POST("Ozd_Upload.do")
    suspend fun uploadFile9039(
        @Part("TST_UNQ_KY_VAL") tstUnqKyVal: RequestBody,
        @Part("DIV") divV: RequestBody, // 신규면 INSERT, 수정이면 update
        @Part("CLASS") classV: RequestBody, // FRM:정주기, JOB:작업전회의, FRM_MNT:점검관리, ETC_FRM:일반양식
        @Part("REGPR_ID") regPrId: RequestBody,
        @Part("REGPR_NM") regPrNm: RequestBody,
        @Part("UNQ_ID") unqId: RequestBody,
        @Part("NOTN_DCR") notnDcr: RequestBody,
        @Part("NOTN_CTT") notnCtt: RequestBody,
        @Part("USER_ID") userId: RequestBody,
        @Part file: MultipartBody.Part
    ): ResponseBody

    @Multipart
    @POST("Ozd_Upload.do")
    suspend fun uploadFileOutcome(
        @Part("UNQ_KY_VAL") unqKyVal: RequestBody,
        @Part("TST_UNQ_KY_VAL") tstUnqKyVal: RequestBody,
        @Part("DIV") divV: RequestBody, // 신규면 INSERT, 수정이면 update
        @Part("CLASS") classV: RequestBody, // FRM:정주기, JOB:작업전회의, FRM_MNT:점검관리, ETC_FRM:일반양식
        @Part("REGPR_ID") regPrId: RequestBody,
        @Part("REGPR_NM") regPrNm: RequestBody,
        @Part("UNQ_ID") unqId: RequestBody,
        @Part("NOTN_DCR") notnDcr: RequestBody,
        @Part("NOTN_CTT") notnCtt: RequestBody,
        @Part("USER_ID") userId: RequestBody,
        @Part("CHCK_YN") chckYn: RequestBody,
        @Part("RMK_NM") rmkNm: RequestBody,
        @Part file: MultipartBody.Part
    ): Response<ResponseBody>

    @Multipart
    @POST("Ozd_Upload.do")
    suspend fun uploadFMEFile(
        @Part("TST_UNQ_KY_VAL") tstUnqKyVal: RequestBody,
        @Part("DIV") divV: RequestBody, // 신규면 INSERT, 수정이면 update
        @Part("CLASS") classV: RequestBody, // FRM:정주기, JOB:작업전회의, FRM_MNT:점검관리, ETC_FRM:일반양식
        @Part("REGPR_ID") regPrId: RequestBody,
        @Part("REGPR_NM") regPrNm: RequestBody,
        @Part("UNQ_ID") unqId: RequestBody,
        @Part("UNQ_KY_VAL") unqKyVal: RequestBody,
        @Part("NOTN_DCR") notnDcr: RequestBody,
        @Part("NOTN_CTT") notnCtt: RequestBody,
        @Part("USER_ID") userId: RequestBody,
        @Part file: MultipartBody.Part
    ): Response<ResponseBody>

    @Multipart
    @POST("Ozd_Upload.do")
    suspend fun uploadPjbFile(
        @Part("TST_UNQ_KY_VAL") tstUnqKyVal: RequestBody,
        @Part("DIV") divV: RequestBody, // 신규면 INSERT, 수정이면 update
        @Part("CLASS") classV: RequestBody, // FRM:정주기, JOB:작업전회의, FRM_MNT:점검관리, ETC_FRM:일반양식
        @Part("REGPR_ID") regPrId: RequestBody,
        @Part("REGPR_NM") regPrNm: RequestBody,
        @Part("UNQ_ID") unqId: RequestBody,
        @Part("UNQ_KY_VAL") unqKyVal: RequestBody,
        @Part("USER_ID") userId: RequestBody,
        @Part file: MultipartBody.Part
    ): ResponseBody

    @Multipart
    @POST("Ozd_Upload.do")
    suspend fun uploadFormNoteFile(
        @Part("FRM_UNQ_KY_VAL") tstUnqKyVal: RequestBody,
        @Part("UNQ_KY_VAL") unqKyVal: RequestBody,
        @Part("DIV") divV: RequestBody, // 신규면 INSERT, 수정이면 update
        @Part("CLASS") classV: RequestBody, // FRM:정주기, JOB:작업전회의, FRM_MNT:점검관리, ETC_FRM:일반양식
        @Part("REGPR_ID") regPrId: RequestBody,
        @Part("REGPR_NM") regPrNm: RequestBody,
        @Part("UNQ_ID") unqId: RequestBody,
        @Part("TITL_NM") titlNm: RequestBody,
        @Part("FRM_CFY") frmCfy: RequestBody,
        @Part("USER_ID") userId: RequestBody,
        @Part file: MultipartBody.Part
    ): ResponseBody
}

//val baseUrl = "http://10.53.0.21:7200/"
//var baseUrl = "http://10.53.0.21:8200/"
//val baseUrlLogIn = "http://10.53.0.21/"

var baseUrl = "http://218.157.239.4:18080/"
val baseUrlLogIn = "http://218.157.239.4/"



fun createRetrofitService(): ApiService {
    val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(ScalarsConverterFactory.create())
        .build()

    return retrofit.create(ApiService::class.java)
}

fun createLogInRetrofitService(): ApiService {
    val retrofit = Retrofit.Builder()
        .baseUrl(baseUrlLogIn)
        .addConverterFactory(ScalarsConverterFactory.create())
        .build()

    return retrofit.create(ApiService::class.java)
}

fun createRetrofitUploadService(): ApiService {
    val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    return retrofit.create(ApiService::class.java)
}