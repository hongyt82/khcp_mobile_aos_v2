package com.pels.mobile.api.base

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext
import retrofit2.Response

/**
 * API 모듈 추상 베이스. [PelsApiClientBase]·[dispatcher] 기반으로 확장한다.
 * 서브클래스(예: PelsSampleApi)는 [execute]로 Retrofit 호출 시 재시도·로깅·타임아웃이 일괄 적용된다.
 */
abstract class PelsBaseApi {

    /** 전역 요청 큐 */
    protected val dispatcher: PelsApiDispatcher
        get() = PelsApiClientBase.dispatcher()

    /** 실행 컨텍스트 (필요 시 오버라이드) */
    protected open val context: CoroutineContext = Dispatchers.IO

    /** Retrofit Response 실행 후 body 반환. 성공 시 Result.success(body), 실패 시 Result.failure. */
    protected suspend fun <T> execute(
        block: suspend () -> Response<T>
    ): Result<T?> = dispatcher.execute(context, block)

    /** 재시도만 적용해 블록 결과를 그대로 반환할 때 사용 */
    protected suspend fun <T> runWithRetry(
        block: suspend () -> T
    ): Result<T> = dispatcher.runWithRetry(context, block)

    /** Dispatcher의 CoroutineScope (필요 시 활용) */
    fun getScope(): CoroutineScope = dispatcher.getScope()
}
