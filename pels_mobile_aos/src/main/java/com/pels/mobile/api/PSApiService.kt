package com.pels.mobile.api

import com.pels.mobile.frame.config.PelsGlobalConfig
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
    @POST("/pels/api/strokes/insert")
    fun uploadStroke(
        @Part("meta") meta: RequestBody,
        @Part path: MultipartBody.Part
    ): Call<String>

    @POST("/pels/api/strokes/delete")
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

    @POST("/pels/api/pages/insert")
    fun updatePage(
        @Body request: RequestBody
    ): Call<String>

    @POST("/pels/api/pages/delete")
    fun deletePage(
        @Body body: RequestBody
    ): Call<String>

    @POST("/pels/api/images/bulk")
    fun updatePictureList(
        @Body body: RequestBody
    ): Call<String>

    @POST("/pels/api/images/insert")
    fun updatePicture(
        @Body request: RequestBody
    ): Call<String>

    @POST("/pels/api/images/delete")
    fun deletePicture(
        @Body body: RequestBody
    ): Call<String>
}

fun createRetrofitServiceStroke(): PSApiService {
    val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    val client = OkHttpClient.Builder()
        .addInterceptor(logging)
        .build()

    val retrofit = Retrofit.Builder()
        .baseUrl(PelsGlobalConfig.getTimeStampApiUrl())
        //.client(client)
        .addConverterFactory(ScalarsConverterFactory.create())
        .addConverterFactory(
            GsonConverterFactory.create()
        )
        .build()

    return retrofit.create(PSApiService::class.java)
}
