package com.pels.mobile.api.retrofit.interceptor

import com.pels.mobile.api.dummy.PelsDummyResponseRegistry
import com.pels.mobile.api.retrofit.config.PelsApiConfig
import okhttp3.Interceptor
import okhttp3.Response

/**
 * [PelsApiConfig.dummyMode] 일 때 [PelsDummyResponseRegistry] 등록 응답으로 ByPass.
 * 등록이 없으면 실제 요청을 진행한다.
 */
class PelsApiDummyBypassInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        if (!PelsApiConfig.dummyMode) return chain.proceed(chain.request())

        val request = chain.request()
        val handler = PelsDummyResponseRegistry.get(request)
            ?: return chain.proceed(request)

        return handler.respond(request)
    }
}
