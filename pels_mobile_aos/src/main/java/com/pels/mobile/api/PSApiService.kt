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
        @Query("chckSno") chckSno: Int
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

data class TIME_STAMP_ITEM(
    val EVENT_SNO: Long,
    val EVENT_TYP: Int, //1 : 페이지 추가, 2 : 페이지 삭제, 3 : 스트로크 추가, 4 : 스트로크 삭제, 5: 사진추가, 6: 사진삭제, 7: 사진 이동
    val TST_UNQ_KY_VAL: Long,
    val PAGE_NO: Int,
    val PAGE_ADD_SEQ: Int,
    val PDF_PAGE_NO: Int,
    val USER_ID:String,
    val EVENT_DT:String,
    val STROKE:TSI_STROKE?=null,
    val IMAGE:TSI_IMAGE?=null,
)

enum class TSI_TYPE(val value: Int) {
    PAGE_ADD(1),
    PAGE_DEL(2),
    STROKE_ADD(3),
    STROKE_DEL(4),
    IMAGE_ADD(5),
    IMAGE_DEL(6),
    IMAGE_MOVE(7);
}

data class TSI_STROKE(
    val POS_X:Int,
    val POS_Y:Int,
    val STROKE_COLOR:Int,
    val STROKE_WIDTH:Float,
)

data class TSI_IMAGE(
    val POS_X:Int,
    val POS_Y:Int,
    val WIDTH:Int,
    val HEIGHT:Int,
    val FILE_URL:String?=null
)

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



//@Serializable
//data class StrokeMeta(
//    val CHCK_SNO: Long,
//    val PAGE_NO: Int,
//    val STROKE_SEQ: Int,
//    val STROKE_COLOR: Int,
//    val STROKE_WIDTH: Float,
//    val CREPR_ID: String,
//    val CRE_DT: String,
//    val DLT_DT: String? = null
//)
//
//@Serializable
//data class StrokeResponse(
//    val resultCd: String,
//    val resultMsg: String
//)

//val baseUrl = "http://10.53.0.21:7200/"
//var baseUrl = "http://10.53.0.21:8200/"
val baseUrl = "http://218.157.239.4:18080/"
val baseUrlStroke = "http://192.168.0.124:8084/"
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