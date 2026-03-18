package com.pels.mobile.api

import com.pels.mobile.api.base.PelsApiClientBase
import com.pels.mobile.api.module.PelsSampleApi
import com.pels.mobile.api.module.PelsApi
import com.pels.mobile.api.retrofit.PelsApiService

/**
 * API 레이어 단일 진입점.
 *
 * - 기본 구현: [PelsApiClientBase], 전역 실행기 [dispatcher] (재시도·로깅·타임아웃 공통).
 * - 확장 모듈: [sampleApi] (PelsApiService 견본 연동).
 * - [getService] 로 Retrofit [PelsApiService] 직접 사용 가능.
 */
object PelsApiClient {

    /** 기본 구현체. 확장 모듈은 이 베이스를 상속해 전개한다. */
    fun base(): PelsApiClientBase = PelsApiClientBase

    /** 샘플 API 모듈 (getItem, getItemList, createItem 등 견본) */
    fun sampleApi(): PelsSampleApi = sampleApiInstance

    /** PELS API 모듈 (Login_M, Exam_Search_M 등) */
    fun pelsApi(): PelsApi = pelsApiInstance

    /** 전역 요청 큐 (재시도·실행) */
    fun dispatcher() = PelsApiClientBase.dispatcher()

    /** PelsApiService 인스턴스 (인터셉터·타임아웃 적용) */
    fun getService(): PelsApiService = PelsApiClientBase.getMainService()

    /** Base URL 변경 시 클라이언트 재생성 */
    fun reset() = PelsApiClientBase.reset()

    private val sampleApiInstance by lazy { PelsSampleApi() }
    private val pelsApiInstance by lazy { PelsApi() }
}
