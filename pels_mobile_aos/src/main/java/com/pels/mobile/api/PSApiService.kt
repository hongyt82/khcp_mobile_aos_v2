package com.pels.mobile.api

import com.pels.mobile.utils.config.PelsGlobalConfig
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Call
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

/**
 * Stroke 관련 API. [Call] + [Call.execute] 로 사용해 R8 환경에서 suspend/Continuation 제네릭 이슈를 피한다.
 */
interface PSApiService {
    @GET("/pels/api/strokes")
    fun getStrokes(
        @Query("CHCK_SNO") chckSno: Int
    ): Call<ResponseBody>

    @Multipart
    @POST("/pels/api/strokes")
    fun uploadStroke(
        @Part("meta") meta: RequestBody,
        @Part path: MultipartBody.Part
    ): Call<String>

    @HTTP(method = "DELETE", path = "/pels/api/strokes", hasBody = true)
    fun deleteStroke(
        @Body body: RequestBody
    ): Call<String>

    @Multipart
    @POST("/pels/api/strokes/bulk")
    fun updateStrokeList(
        @Part("meta") meta: RequestBody,
        @Part files: List<MultipartBody.Part>
    ): Call<String>

    @POST("/pels/api/pages/bulk")
    fun updatePageList(
        @Body body: RequestBody
    ): Call<String>

    @POST("/pels/api/pages")
    fun updatePage(
        @Body request: RequestBody
    ): Call<String>

    @HTTP(method = "DELETE", path = "/pels/api/pages", hasBody = true)
    fun deletePage(
        @Body body: RequestBody
    ): Call<String>

    @POST("/pels/api/images/bulk")
    fun updatePictureList(
        @Body body: RequestBody
    ): Call<String>

    @POST("/pels/api/images")
    fun updatePicture(
        @Body request: RequestBody
    ): Call<String>

    @HTTP(method = "DELETE", path = "/pels/api/images", hasBody = true)
    fun deletePicture(
        @Body body: RequestBody
    ): Call<String>
}

data class TIME_STAMP_ITEM(
    val EVENT_TYP_SQNO: Int, //1 : 페이지 추가, 2 : 페이지 삭제, 3 : 스트로크 추가, 4 : 스트로크 삭제, 5: 사진추가, 6: 사진삭제, 7: 사진 이동
    val PWPL_ID: String, //PLANT 발전소 id
    val CHCK_SNO: Long, //문서번호
    val PAGE_CNT: Int, //페이지번호
    val INSRTN_PAGE_CNT: Int, //add 시퀀스 페이지번호
    val USER_ID:String, //사용자 id
    val EVENT_CRTE_DT:String, //이벤트 발생 일시
    val PDF_PAGE_CNT: Int, //Pdf 페이지
    val STRK_SEQ:Int?=null,
    val STROKE:TSI_STROKE?=null,
    val IMG_ID: String?=null,
    val IMAGE:TSI_IMAGE?=null,
)

enum class TSI_TYPE(val value: Int) {
    NONE(0),
    PAGE_ADD(1),
    PAGE_DEL(2),
    STROKE_ADD(3),
    STROKE_DEL(4),
    IMAGE_ADD(5),
    IMAGE_CHANGE_URL(6),
    IMAGE_MOVE(7),
    IMAGE_DEL(8);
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



fun createRetrofitServiceStroke(): PSApiService {
    val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    val client = OkHttpClient.Builder()
        .addInterceptor(logging)
        .build()

    val retrofit = Retrofit.Builder()
        .baseUrl(PelsGlobalConfig.PELS_TIME_STAMP_API_URL)
        //.client(client)
        .addConverterFactory(ScalarsConverterFactory.create())
        .addConverterFactory(
            GsonConverterFactory.create()
        )
        .build()

    return retrofit.create(PSApiService::class.java)
}
