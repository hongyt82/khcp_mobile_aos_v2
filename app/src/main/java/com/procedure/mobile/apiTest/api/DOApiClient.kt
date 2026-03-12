package com.procedure.mobile.apiTest.api

import com.procedure.mobile.apiTest.api.DOApiClientLogin.getRetrofit
import com.procedure.mobile.apiTest.api.data.DORefreshTokenRequest
import com.procedure.mobile.data.GlobalData
import com.procedure.mobile.data.TokenManager
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit



object DOApiClientLogin {
    @Volatile
    private var retrofit: Retrofit? = null

    fun getService(): DOApiService {
        return getRetrofit().create(DOApiService::class.java)
    }

    private fun getRetrofit(): Retrofit {
        val baseUrl = GlobalData.BASE_URL

        return retrofit ?: synchronized(this) {
            retrofit ?: Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(provideOkHttpClientLogin())
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .also { retrofit = it }
        }
    }

    fun reset() {
        retrofit = null // ⭐ IP 변경 시 호출
    }
}


object DOApiClient {
    @Volatile
    private var retrofit: Retrofit? = null

    fun getService(): DOApiService {
        return getRetrofit().create(DOApiService::class.java)
    }

    private fun getRetrofit(): Retrofit {
        val baseUrl = GlobalData.BASE_URL

        return DOApiClient.retrofit ?: synchronized(this) {
            DOApiClient.retrofit ?: Retrofit.Builder()
                .baseUrl(GlobalData.BASE_URL)
                .client(provideOkHttpClient()) //로그용 -> release시 삭제
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .also { DOApiClient.retrofit = it }
        }
    }

    fun reset() {
        DOApiClient.retrofit = null // ⭐ IP 변경 시 호출
    }
}

object DOApiClientPdf {
    @Volatile
    private var retrofit: Retrofit? = null

    fun getService(): DOApiService {
        return getRetrofit().create(DOApiService::class.java)
    }

    private fun getRetrofit(): Retrofit {
        val baseUrl = GlobalData.BASE_URL

        return DOApiClientPdf.retrofit ?: synchronized(this) {
            DOApiClientPdf.retrofit ?: Retrofit.Builder()
                .baseUrl(GlobalData.BASE_URL)
                .client(providePdfOkHttpClient())
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .also { DOApiClientPdf.retrofit = it }
        }
    }

    fun reset() {
        DOApiClientPdf.retrofit = null // ⭐ IP 변경 시 호출
    }
}

private fun provideRefreshOkHttpClient(): OkHttpClient {
    return OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
}

private fun provideRefreshRetrofit(): Retrofit {
    return Retrofit.Builder()
        .baseUrl(GlobalData.BASE_URL)
        .client(provideRefreshOkHttpClient())
        .addConverterFactory(GsonConverterFactory.create())
        .build()
}

private val refreshApi: DOApiService by lazy {
    provideRefreshRetrofit().create(DOApiService::class.java)
}

fun provideOkHttpClientLogin(): OkHttpClient {
    val logging = HttpLoggingInterceptor { msg ->
        // Timber 쓰면 Timber.tag("HTTP").d(msg) 식으로 바꿔도 됨
        android.util.Log.d("HTTP", msg)
    }.apply {
        level = HttpLoggingInterceptor.Level.BODY
        // 민감정보는 가리는 게 안전
        redactHeader("Authorization")
        redactHeader("Cookie")
    }

    return OkHttpClient.Builder()
        .addInterceptor(logging) // 일반 인터셉터
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
}

fun provideOkHttpClient(): OkHttpClient {
    val logging = HttpLoggingInterceptor { msg ->
        // Timber 쓰면 Timber.tag("HTTP").d(msg) 식으로 바꿔도 됨
        android.util.Log.d("HTTP", msg)
    }.apply {
        level = HttpLoggingInterceptor.Level.HEADERS
        // 민감정보는 가리는 게 안전
        redactHeader("Authorization")
        redactHeader("Cookie")
    }

    return OkHttpClient.Builder()
        .addInterceptor(logging) // 일반 인터셉터
        .addInterceptor(AuthInterceptor())
        .authenticator(TokenAuthenticator(refreshApi))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
}

fun providePdfOkHttpClient(): OkHttpClient {
    return OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor())
        .authenticator(TokenAuthenticator(refreshApi))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS) // PDF는 여유
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
}

//fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit =
//    Retrofit.Builder()
//        .baseUrl("https://api.example.com/")
//        .client(okHttpClient)
//        .addConverterFactory(GsonConverterFactory.create())
//        .build()

class AuthInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        // refresh API는 토큰 제외
        if (request.url.encodedPath.contains("/auth/refresh")) {
            return chain.proceed(request)
        }

        val token = TokenManager.getBearerToken()

        val newRequest = request.newBuilder().apply {
            token?.let { addHeader("Authorization", it) }
            addHeader("Accept", "application/json")
        }.build()

        return chain.proceed(newRequest)
    }
}

class TokenAuthenticator(
    private val authApi: DOApiService
) : Authenticator {

    @Synchronized
    override fun authenticate(
        route: Route?,
        response: Response
    ): Request? {

        // 이미 재시도한 요청이면 중단
        if (responseCount(response) >= 2) {
            TokenManager.clearTokens()
            return null
        }

        val refreshToken = TokenManager.getRefreshToken()
        if (refreshToken.isEmpty()) return null

        val refreshResponse = runBlocking {
            authApi.refresh(
                DORefreshTokenRequest(refreshToken)
            )
        }

        if (!refreshResponse.isSuccessful) {
            TokenManager.clearTokens()
            return null
        }

        val newTokens = refreshResponse.body()!!
        TokenManager.saveTokens(
            newTokens.accessToken
        )

        return response.request.newBuilder()
            .header(
                "Authorization",
                "Bearer ${newTokens.accessToken}"
            )
            .build()
    }

    private fun responseCount(response: Response): Int {
        var result = 1
        var prior = response.priorResponse
        while (prior != null) {
            result++
            prior = prior.priorResponse
        }
        return result
    }
}
