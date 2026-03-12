package com.pels.mobile.api.base

import com.pels.mobile.api.retrofit.PelsApiService
import com.pels.mobile.api.retrofit.client.PelsRetrofitProvider
import retrofit2.Retrofit

/**
 * API 기본 구현체 진입점.
 * OkHttp/Retrofit·재시도·로깅을 공유하며, 확장 모듈(PelsSampleApi 등)은 이 베이스로 요청을 실행한다.
 */
object PelsApiClientBase {

    /** Retrofit 인스턴스 (인터셉터·타임아웃 적용) */
    fun getMainRetrofit(): Retrofit = PelsRetrofitProvider.getMainRetrofit()

    /** PelsApiService 인스턴스 */
    fun getMainService(): PelsApiService = getMainRetrofit().create(PelsApiService::class.java)

    /** 전역 요청 큐 (재시도·실행) */
    fun dispatcher(): PelsApiDispatcher = PelsApiDispatcher

    /** Base URL 변경 시 클라이언트 재생성 */
    fun reset() = PelsRetrofitProvider.reset()
}
