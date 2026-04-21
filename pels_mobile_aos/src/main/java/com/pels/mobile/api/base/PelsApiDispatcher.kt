package com.pels.mobile.api.base

import com.pels.mobile.api.retrofit.config.PelsApiConfig
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.CoroutineContext

/**
 * API 요청 전역 실행기. 재시도·예외 변환을 일괄 적용한다.
 * Activity, Fragment, ViewModel 등 어디서든 동일하게 사용한다.
 */
object PelsApiDispatcher {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** 공유 CoroutineScope (필요 시 사용) */
    fun getScope(): CoroutineScope = scope

    /** suspend 블록을 재시도 정책으로 실행. 성공 시 Result.success(T), 실패 시 Result.failure. */
    suspend fun <T> runWithRetry(
        context: CoroutineContext = Dispatchers.IO,
        block: suspend () -> T
    ): Result<T> = withContext(context) {
        var lastException: Throwable? = null
        val maxAttempts = 1 + PelsApiConfig.retryMaxCount

        for (attempt in 1..maxAttempts) {
            try {
                val result = block()
                return@withContext Result.success(result)
            } catch (e: Throwable) {
                lastException = e
                if (PelsApiConfig.debugLogging) {
                    PelsAppLog.d(PelsLogTags.HTTP, "PelsApiDispatcher retry attempt $attempt/$maxAttempts: ${e.message}")
                }
                if (attempt < maxAttempts && isRetryable(e)) {
                    kotlinx.coroutines.delay(PelsApiConfig.retryDelayMs)
                } else {
                    return@withContext Result.failure(e)
                }
            }
        }
        Result.failure(lastException ?: IOException("Unknown"))
    }

    /** Retrofit Response 실행 후 body 반환 (재시도 적용). */
    suspend fun <T> execute(
        context: CoroutineContext = Dispatchers.IO,
        block: suspend () -> Response<T>
    ): Result<T?> = runWithRetry(context) {
        val response = block()
        if (response.isSuccessful) response.body()
        else throw IOException("HTTP ${response.code()}: ${response.message()}")
    }.let { result ->
        result.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(it) }
        )
    }

    private fun isRetryable(e: Throwable): Boolean {
        if (e is IOException) return true
        if (e is java.net.SocketTimeoutException) return true
        return e.cause?.let { isRetryable(it) } ?: false
    }
}
