package com.pels.mobile.api.retrofit.interceptor

import com.pels.mobile.api.retrofit.config.PelsApiConfig
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import okhttp3.Interceptor
import okhttp3.Response
import okio.Buffer
import java.nio.charset.Charset

/**
 * 요청/응답 디버그 로깅. [PelsApiConfig.debugLogging] = true 일 때만 출력.
 */
class PelsApiLoggingInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        if (!PelsApiConfig.debugLogging) return chain.proceed(chain.request())

        val request = chain.request()
        val t0 = System.nanoTime()

        logRequest(request)

        val response = chain.proceed(request)
        val t1 = System.nanoTime()

        logResponse(response, request, (t1 - t0) / 1_000_000)

        return response
    }

    private fun logRequest(request: okhttp3.Request) {
        val sb = StringBuilder()
        sb.append("--> ").append(request.method).append(" ").append(request.url)
        request.headers.forEach { (name, value) ->
            if (name.equals("Authorization", ignoreCase = true)) sb.append("\n  $name: ***")
            else sb.append("\n  $name: $value")
        }
        request.body?.let { body ->
            val buffer = Buffer()
            body.writeTo(buffer)
            val charset = body.contentType()?.charset(Charset.forName("UTF-8")) ?: Charset.forName("UTF-8")
            sb.append("\n  body: ").append(buffer.readString(charset))
        }
        sb.append("\n--> END ")
        PelsAppLog.d(PelsLogTags.HTTP, sb.toString())
    }

    private fun logResponse(response: Response, request: okhttp3.Request, elapsedMs: Long) {
        val sb = StringBuilder()
        sb.append("<-- ").append(response.code).append(" ").append(request.url).append(" (${elapsedMs}ms)")
        response.headers.forEach { (name, value) -> sb.append("\n  $name: $value") }
        response.body?.let { body ->
            val source = body.source()
            source.request(Long.MAX_VALUE)
            val buffer = source.buffer
            val charset = body.contentType()?.charset(Charset.forName("UTF-8")) ?: Charset.forName("UTF-8")
            sb.append("\n  body: ").append(buffer.clone().readString(charset))
        }
        sb.append("\n<-- END ")
        PelsAppLog.d(PelsLogTags.HTTP, sb.toString())
    }
}
