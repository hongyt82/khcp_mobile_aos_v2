package com.pels.mobile.api.dummy

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.util.concurrent.ConcurrentHashMap

/**
 * Dummy 모드 시 요청 경로/메소드별 ByPass 응답 등록·조회.
 * [PelsApiConfig.dummyMode] = true 일 때 사용. 스펙 확정 후 false 로 전환.
 */
object PelsDummyResponseRegistry {

    private val handlers = ConcurrentHashMap<String, PelsDummyHandler>()

    /** 키: "METHOD /path" (예: "GET /items", "POST /items") */
    fun key(method: String, path: String): String = "$method $path"

    /** 경로·메소드에 Dummy 응답 등록 */
    fun register(method: String, path: String, handler: PelsDummyHandler) {
        handlers[key(method, path)] = handler
    }

    /** 등록된 Dummy 핸들러 반환 (없으면 null). 경로 정확 일치 후 prefix 패턴(끝 *) 검사 */
    fun get(request: Request): PelsDummyHandler? {
        val path = request.url.encodedPath
        val method = request.method
        return handlers[key(method, path)]
            ?: handlers[key(method, path.trimEnd('/'))]
            ?: handlers["$method *"]
            ?: prefixMatch(method, path)
    }

    private fun prefixMatch(method: String, path: String): PelsDummyHandler? {
        for ((k, handler) in handlers) {
            if (!k.startsWith("$method ")) continue
            val patternPath = k.removePrefix("$method ")
            if (patternPath.endsWith("*") && path.startsWith(patternPath.dropLast(1))) return handler
            if (patternPath.endsWith("/") && path.startsWith(patternPath) && path != patternPath) return handler
        }
        return null
    }

    /** 등록 해제 */
    fun unregister(method: String, path: String) {
        handlers.remove(key(method, path))
    }

    fun clear() = handlers.clear()

    /** Dummy 응답 생성: Request -> Response */
    fun interface PelsDummyHandler {
        fun respond(request: Request): Response
    }

    /** JSON 문자열로 200 응답 생성 */
    fun json200(request: Request, json: String, contentType: String = "application/json"): Response {
        val body = json.toResponseBody(contentType.toMediaType())
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body)
            .build()
    }
}
