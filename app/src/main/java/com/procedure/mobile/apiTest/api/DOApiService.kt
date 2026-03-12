package com.procedure.mobile.apiTest.api

import com.procedure.mobile.apiTest.api.data.DOLoginRequest
import com.procedure.mobile.apiTest.api.data.DOLoginResult
import com.procedure.mobile.apiTest.api.data.DOPdfInfo
import com.procedure.mobile.apiTest.api.data.DORefreshTokenRequest
import com.procedure.mobile.apiTest.api.data.DORefreshTokenResult
import com.procedure.mobile.apiTest.api.data.DOTemplate
import com.procedure.mobile.apiTest.api.data.DOTemplateData
import com.procedure.mobile.apiTest.api.data.DOTemplateResponse
import com.procedure.mobile.apiTest.api.data.DOUpdateTemplateResponse
import com.procedure.mobile.network.ApiService
import com.procedure.mobile.network.baseUrl
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface DOApiService {
    @POST("auth/token")
    suspend fun login(
        @Body request: DOLoginRequest
    ): DOLoginResult

    @POST("auth/refresh")
    suspend fun refresh(
        @Body request: DORefreshTokenRequest
    ): Response<DORefreshTokenResult>

    // 토큰 무효화
    @POST("auth/revoke")
    suspend fun revoke(
        @Body request: DORefreshTokenRequest
    ): Response<Unit>

    // PDF 목록 조회
    @GET("pdf")
    suspend fun getPdfList(
        @Query("docType") docType: String? = null,
        @Query("fromDate") fromDate: String? = null,
        @Query("toDate") toDate: String? = null,
        @Query("name") name: String? = null
    ): Response<List<DOPdfInfo>>

    // PDF 정보 조회
    @GET("pdf/{id}")
    suspend fun getPdfInfo(
        @Path("id") id: Int
    ): Response<DOPdfInfo>

    // PDF 다운로드
    @GET("pdf/{id}/download")
    @Streaming
    suspend fun downloadPdf(
        @Path("id") id: Int
    ): Response<ResponseBody>

    // POF Overlay.json 조회
    @GET("pdf/{pdfId}/template")
    suspend fun getTemplate(
        @Path("pdfId") pdfId: Int
    ): Response<DOTemplateResponse>

    @POST("pdf/{pdfId}/template")
    suspend fun uploadTemplate(
        @Path("pdfId") pdfId: Int,
        @Body data: DOTemplateData
    ): Response<DOUpdateTemplateResponse>


}


