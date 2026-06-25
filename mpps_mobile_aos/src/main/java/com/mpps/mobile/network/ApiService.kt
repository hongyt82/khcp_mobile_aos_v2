package com.mpps.mobile.network

import com.mpps.mobile.data.UserInfo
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
    @GET("Login_M.do")
    suspend fun getLogIn(
        @Query("USER_ID") userId: String
    ): String

    @GET("Form_Search_M.do")
    suspend fun formSearch(
        @Query("USER_ID") userId: String,
        @Query("PRCDOC_CFY") prcDocCFY: String //P정주기 M점검지
    ): String

    @GET("MyForm_Insert_M.do")
    suspend fun myFormInsert(
        @Query("USER_ID") userId: String,
        @Query("PRCDOC_CRTE_NO") prcDocCFY: String //절차서 생성 번호
    ): String

    @GET("MyForm_Delete_M.do")
    suspend fun myFormDelete(
        @Query("USER_ID") userId: String,
        @Query("PRCDOC_CRTE_NO") prcDocCFY: String //절차서 생성 번호
    ): String

    @GET("Exam_Search_M.do") //진행중 시험목록(전체)
    suspend fun examSearch(
        @Query("FRM_CRTE_NO") frmCrteNo: String, //서식생성번호
        @Query("PRSTS_CFY_M") prstsCfyM:String //진행상태구분
    ): String

    @GET("Exam_Json_M.do") //문서 불러오기
    suspend fun examJson(
        @Query("CHCK_NO") chckNo: String //점검번호
    ): String

    @GET("Exam_JsonSave_M.do") //문서 등록
    suspend fun examJsonSave(
        @Query("CHCK_NO") chckNo: String, //점검번호
        @Query("USER_ID") userId: String,
        @Query("USER_NM") userNm: String,
        @Query("WRTE_JSON_DCR") wrteJsonDcr: String,
        @Query("CMP_JSON_DCR") cmpJsonDcr: String? = null,
    ): String

    @GET("Exam_Insert_M.do") //정주기/점검지 시험 등록
    suspend fun examInsert(
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("USER_NM") userNm: String = UserInfo.USER_NAME ?: "",
        @Query("FRM_CRTE_NO") frmCrteNo: String, //서식생성번호
        @Query("CHCK_STRT_DT") chckStrtId: String, //점검시작일자
        @Query("CHCK_END_DT") chckEndId: String, //점검종료일자
        @Query("CHCK_TITL") chckTitl: String, //점검제목
        @Query("WRK_ORDER_NO") wrkOrderNo: String, //작업오더번호
        @Query("CHKPR_ID") chkprId: String, //점검자ID
        @Query("CHKPR_FNM") chkprFnm: String, //점검자성명
        @Query("CNMR_ID") cnmrId: String, //확인자 ID
        @Query("CNMR_FNM") cnmrFnm: String //확인자 성명
    ): String

    @GET("Exam_Update_M.do") //정주기/점검지 시험 수정
    suspend fun examUpdate(
        @Query("CHCK_NO") chckNO: String,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("USER_NM") userNm: String = UserInfo.USER_NAME ?: "",
        @Query("FRM_CRTE_NO") frmCrteNo: String, //서식생성번호
        @Query("CHCK_STRT_DT") chckStrtId: String, //점검시작일자
        @Query("CHCK_END_DT") chckEndId: String, //점검종료일자
        @Query("CHCK_TITL") chckTitl: String, //점검제목
        @Query("WRK_ORDER_NO") wrkOrderNo: String, //작업오더번호
        @Query("CHKPR_ID") chkprId: String, //점검자ID
        @Query("CHKPR_FNM") chkprFnm: String, //점검자성명
        @Query("CNMR_ID") cnmrId: String, //확인자 ID
        @Query("CNMR_FNM") cnmrFnm: String //확인자 성명
    ): String

    @GET("Exam_CFY_Update.do") //정주기/점검지 진행상태 수정
    suspend fun examCfyUpdate(
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("USER_NM") userNm: String = UserInfo.USER_NAME ?: "",
        @Query("CHCK_NO") chckNo: Int,
        @Query("PRSTS_CFY") prstsCfy: String, //진행상태구분?
        @Query("FRM_PAGE_NO") frmPageNo: String //페이지 번호?
    ): String

    @GET("Board_Search_M.do")
    suspend fun boardSearch(
        @Query("GRUP_CFY_CD") grupCfyCd: String //A고장신고 B자료실 C공지사항
    ): String

    @GET("Board_Insert_M.do")
    suspend fun boardInsert(
        @Query("GRUP_CFY_CD") grupCfyCd: String,  //A고장신고 B자료실 C공지사항
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("USER_NM") userNm: String = UserInfo.USER_NAME ?: "",
        @Query("FAQ_TITL") faqTitl: String, //게시판 제목
        @Query("BLBR_CTT") blbrCtt: String, //게시판 내용
    ): String

    @GET("Board_Update_M.do")
    suspend fun boardUpdate(
        @Query("GRUP_CFY_CD") grupCfyCd: String, //A고장신고 B자료실 C공지사항
        @Query("CRTE_NO") crteNo: String,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("USER_NM") userNm: String = UserInfo.USER_NAME ?: "",
        @Query("FAQ_TITL") faqTitl: String, //게시판 제목
        @Query("BLBR_CTT") blbrCtt: String, //게시판 내용
    ): String

    @GET("Exam_JobJson_M.do") //작업전회의 조회
    suspend fun examJobJson(
        @Query("CHCK_NO") chckNo: String, //점검번호
        @Query("CRTE_NO") crteNo: String  //고유번호
    ): String

    @GET("Exam_JobJsonSave_M.do") //작업전회의 저장
    suspend fun examJobJsonSave(
        @Query("CHCK_NO") chckNo: String, //점검번호
        @Query("CRTE_NO") crteNo: String,  //고유번호
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("USER_NM") userNm: String = UserInfo.USER_NAME ?: "",
        @Query("WRTE_JSON_DCR") wrteJsonDcr: String,
        @Query("CMP_JSON_DCR") cmpJsonDcr: String? = null,
    ): String

    @GET("Form_Draw_M.do") //도면조회
    suspend fun formDraw(
        @Query("FRM_ID") frmId: String //서식ID
    ): String

    @GET("Exam_QRJson_M.do")
    suspend fun examQRJson(
        @Query("PRCDOC_NO") prcDocNo: String, //절차서 번호
        @Query("PRCDOC_ATTT_DOC_NM") prcDocAtttDocNm: String, //절차서 첨부 문서명
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: "",
        @Query("USER_NM") userNm: String = UserInfo.USER_NAME ?: ""
    ): String


    //////////////////////////////////////////////////////////////////////////////////////////
    //이전
    //////////////////////////////////////////////////////////////////////////////////////////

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

    @GET("Message_Search_M.do")
    suspend fun getChatMessage(
        @Query("CHCK_SNO") tstUnqKyVal: String,
        @Query("FRM_CFY") frmCfy: String
    ): ResponseBody

    @GET("Outcome_Item_History_M.do")
    suspend fun getOutcomeItemHistory(
        @Query("FRM_ID") frmId: String,
        @Query("FRM_UNQ_KY_VAL") frmUnqKyVal: Int,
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
        @Query("CHCK_SNO") tstUnqKyVal: Int,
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
        @Query("CHCK_SNO") tstUnqKyVal: Int,
        @Query("FRM_UNQ_KY_VAL") frmUnqKyVal: Int
    ): String

    @GET("Words_Search_M.do")
    suspend fun getWordsList(
        @Query("PRCDOC_CFY") tstUnqKyVal: String,
        @Query("PRCDOC_UNQ_KY_VAL") frmUnqKyVal: Int
    ): String



    @GET("Exam_FormId_Result_M.do")
    suspend fun setToDb(
        @Query("CHCK_SNO") tstUnqKyVal: Int,
        @Query("FRM_ID") frmId: String,
        @Query("ATCT_CFY") atctCfy: String,
        @Query("AGMST_VAL") agmstVal: String?,
        @Query("REGPR_ID") regprId: String,
        @Query("REGPR_NM") regprNm: String,
        @Query("USER_ID") userId: String = UserInfo.USER_ID ?: ""
    ): String



    @Multipart
    @POST("Ozd_Upload.do")
    suspend fun uploadFile(
        @Part("CHCK_SNO") tstUnqKyVal: RequestBody,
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
        @Part("CHCK_SNO") tstUnqKyVal: RequestBody,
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
        @Part("CHCK_SNO") tstUnqKyVal: RequestBody,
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
        @Part("CHCK_SNO") tstUnqKyVal: RequestBody,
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
        @Part("CHCK_SNO") tstUnqKyVal: RequestBody,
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

val baseUrl = "http://10.53.0.21:7200/mpps/"
//var baseUrl = "http://10.53.0.21:8200/"
val baseUrlLogIn = "http://10.53.0.21:7200/mpps/"

//var baseUrl = "http://218.157.239.4:18080/"
//val baseUrlLogIn = "http://218.157.239.4/"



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