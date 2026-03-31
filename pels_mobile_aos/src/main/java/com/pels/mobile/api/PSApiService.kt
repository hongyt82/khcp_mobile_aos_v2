package com.pels.mobile.api

import com.pels.mobile.datas.ExamItem
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

interface PSApiService {
    /***
     * stroke 관련 api
     ***/
    @GET("/api/strokes")
    suspend fun getStrokes(
        @Query("CHCK_SNO") chckSno: Int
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

    @POST("/api/strokes/bulk")
    suspend fun updateStrokeList(
        @Part("meta") meta: RequestBody,
        @Part files: List<MultipartBody.Part>
    ): Response<String>

    @POST("/api/pages/bulk")
    suspend fun updatePageList(
        @Body body: RequestBody
    ): Response<String>

    @POST("/api/pages")
    suspend fun updatePage(
        @Body request: RequestBody
    ): Response<String>

    @HTTP(method = "DELETE", path = "/api/pages", hasBody = true)
    suspend fun deletePage(
        @Body body: RequestBody
    ): Response<String>

    @POST("/api/pictures/bulk")
    suspend fun updatePictureList(
        @Body body: RequestBody
    ): Response<String>

    @POST("/api/pictures")
    suspend fun updatePicture(
        @Body body: RequestBody
    ): Response<String>

    @HTTP(method = "DELETE", path = "/api/pictures", hasBody = true)
    suspend fun deletePicture(
        @Body body: RequestBody
    ): Response<String>
}

data class TIME_STAMP_ITEM(
    val EVENT_TYP_SQNO: Int, //1 : 페이지 추가, 2 : 페이지 삭제, 3 : 스트로크 추가, 4 : 스트로크 삭제, 5: 사진추가, 6: 사진삭제, 7: 사진 이동
    val PWPL_ID: String, //PLANT 발전소 id
    val CHCK_SNO: Long, //문서번호
    val PAGE_CNT: Int, //페이지번호
    val INSRTN_PAGE_CNT: Int, //add 시퀀스 페이지번호
    val USER_ID:String, //사용자 id
    val EVENT_CRTE_DT:String, //이벤트 발생 일시
    val PDF_PAGE_CNT: Int?=null, //Pdf 페이지
    val STRK_SEQ:Int?=null,
    val STROKE:TSI_STROKE?=null,
    val IMG_ID: String?=null,
    val IMAGE:TSI_IMAGE?=null,
)

enum class TSI_TYPE(val value: Int) {
    PAGE_ADD(1),
    PAGE_DEL(2),
    STROKE_ADD(3),
    STROKE_DEL(4),
    IMAGE_ADD(5),
    IMAGE_DEL(6),
    IMAGE_CHANGE_URL(7),
    IMAGE_MOVE(8);
}

data class TSI_STROKE(
    val X_CRDNT:Float,
    val Y_CRDNT:Float,
    val LINE_SNO:Int, //컬러
    val LINE_ETT:Float //두께
)

data class TSI_IMAGE(
    val X_CRDNT:Float,
    val Y_CRDNT:Float,
    val WDTH_NUMV:Float,
    val HDTH_NUMV:Float,
    val URL_INFO:String?=null
)

val baseUrlStroke = "http://192.168.0.234:8484/"

fun createRetrofitServiceStroke(): PSApiService {
    val retrofit = Retrofit.Builder()
        .baseUrl(baseUrlStroke)
        .addConverterFactory(ScalarsConverterFactory.create())
        .build()

    return retrofit.create(PSApiService::class.java)
}