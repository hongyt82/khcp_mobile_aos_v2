package com.pels.mobile.api.retrofit.client

import android.util.Log
import com.pels.mobile.api.retrofit.config.PelsApiConfig
import com.pels.mobile.api.retrofit.interceptor.PelsApiDummyBypassInterceptor
import com.pels.mobile.api.retrofit.interceptor.PelsApiLoggingInterceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * 전역 Retrofit·OkHttp 클라이언트 제공.
 * Dummy ByPass·로깅 인터셉터 및 타임아웃 적용. 재시도는 [PelsApiDispatcher]에서 처리한다.
 */
object PelsRetrofitProvider {

    @Volatile private var mainRetrofit: Retrofit? = null

    private fun okHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
//            .addInterceptor(PelsApiDummyBypassInterceptor())
            .addInterceptor(PelsApiLoggingInterceptor())
            .connectTimeout(PelsApiConfig.connectTimeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(PelsApiConfig.readTimeoutMs, TimeUnit.MILLISECONDS)
            .writeTimeout(PelsApiConfig.writeTimeoutMs, TimeUnit.MILLISECONDS)
            .callTimeout(PelsApiConfig.apiCallTimeOut, TimeUnit.MILLISECONDS)
            .build()
    }

    fun getMainRetrofit(): Retrofit {
        return mainRetrofit ?: synchronized(this) {
            mainRetrofit ?: Retrofit.Builder()
                .baseUrl(PelsApiConfig.baseUrl)
                .client(okHttpClient())
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .also { mainRetrofit = it }
        }
    }

    /** Base URL 변경 시 클라이언트 재생성 */
    fun reset() {
        mainRetrofit = null
    }
}
