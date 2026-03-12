package com.pels.mobile.api.retrofit

import com.pels.mobile.api.data.SampleItem
import com.pels.mobile.api.data.SamplePostRequest
import com.pels.mobile.api.data.SamplePostResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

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
}
