package com.pels.mobile.views.webview

import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import org.json.JSONObject

/**
 * JS Bridge payload(JSON 문자열) 파싱 공용 유틸.
 *
 * - Web → Android 로 전달된 payload(raw JSON 문자열)를 해석할 때
 *   Activity/Fragment 마다 중복되는 JSONObject 파싱 코드를 이곳으로 모은다.
 */
object PelsWebViewJsonUtils {

    /** Alert payload 에서 message 추출. 실패 시 null */
    fun parseAlertMessage(payload: String?): String? =
        try {
            payload?.let { JSONObject(it).optString("message", null) }
        } catch (_: Exception) {
            null
        }

    /** Input payload 에서 field / value 추출. 실패 시 둘 다 빈 문자열 */
    fun parseInputFieldAndValue(payload: String?): Pair<String, String> {
        val json = try {
            payload?.let { JSONObject(it) }
        } catch (_: Exception) {
            null
        }
        val field = json?.optString("field").orEmpty()
        val value = json?.optString("value").orEmpty()
        return field to value
    }

    data class ApiPayload(
        val endpoint: String?,
        val method: String?,
        val params: JSONObject?
    )

    /** API payload 파싱. 실패 시 null 반환 */
    fun parseApiPayload(payload: String?): ApiPayload? {
        val json = try {
            payload?.let { JSONObject(it) }
        } catch (_: Exception) {
            null
        } ?: run {
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "PelsWebViewJsonUtils.parseApiPayload: invalid payload"
            )
            return null
        }

        return ApiPayload(
            endpoint = json.optString("endpoint", null),
            method = json.optString("method", null),
            params = json.optJSONObject("params")
        )
    }

    /**
     * params JSONObject 를 쿼리 스트링("k1=v1&k2=v2")으로 변환.
     * - params 가 null 이면 빈 문자열 반환.
     */
    fun buildQueryFromParams(paramsObj: JSONObject?): String {
        if (paramsObj == null) return ""
        val queryBuilder = StringBuilder()
        val names = paramsObj.keys()
        var first = true
        while (names.hasNext()) {
            val key = names.next()
            val value = paramsObj.optString(key)
            if (!first) queryBuilder.append("&") else first = false
            queryBuilder.append(key).append("=").append(value)
        }
        return queryBuilder.toString()
    }

    // ------------------------------------------------------------------------
    // 범용 JSON 헬퍼들
    // ------------------------------------------------------------------------

    /**
     * payload(JSON 문자열)에서 지정한 key 의 문자열 값을 가져온다.
     *
     * - 예외 발생 시 [default] 반환.
     */
    fun getString(payload: String?, key: String, default: String? = null): String? =
        try {
            payload?.let { JSONObject(it).optString(key, default) } ?: default
        } catch (_: Exception) {
            default
        }

    /**
     * payload(JSON 문자열)에서 지정한 key 의 정수 값을 가져온다.
     *
     * - 예외 발생 시 [default] 반환.
     */
    fun getInt(payload: String?, key: String, default: Int = 0): Int =
        try {
            payload?.let { JSONObject(it).optInt(key, default) } ?: default
        } catch (_: Exception) {
            default
        }

    /**
     * payload(JSON 문자열)에서 지정한 key 의 boolean 값을 가져온다.
     *
     * - 예외 발생 시 [default] 반환.
     */
    fun getBoolean(payload: String?, key: String, default: Boolean = false): Boolean =
        try {
            payload?.let { JSONObject(it).optBoolean(key, default) } ?: default
        } catch (_: Exception) {
            default
        }

    /**
     * payload(JSON 문자열)를 Map<String, String> 으로 변환.
     *
     * - 각 value 는 JSONObject.optString(key, "") 결과.
     * - payload 가 null 이거나 파싱 실패 시 빈 Map 반환.
     */
    fun toStringMap(payload: String?): Map<String, String> {
        val json = try {
            payload?.let { JSONObject(it) }
        } catch (_: Exception) {
            null
        } ?: return emptyMap()

        return toStringMap(json)
    }

    /**
     * JSONObject 를 Map<String, String> 으로 변환.
     *
     * - value 는 optString(key, "") 결과.
     * - obj 가 null 이면 빈 Map 반환.
     */
    fun toStringMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        return buildMap {
            val names = obj.keys()
            while (names.hasNext()) {
                val key = names.next()
                put(key, obj.optString(key, ""))
            }
        }
    }

    // ------------------------------------------------------------------------
    // payload 유효성 검사용 헬퍼들
    // ------------------------------------------------------------------------

    /**
     * payload 가 "올바른 JSON 객체" 인지 여부만 간단히 검사.
     *
     * - null 이거나 파싱 실패 시 false.
     * - 배열(JSONArray) 이 아니라 JSONObject 여야 true.
     */
    fun isValidJsonObject(payload: String?): Boolean {
        if (payload == null) return false
        return try {
            JSONObject(payload)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * payload 에 필수 key 들이 모두 존재하는지 검사.
     *
     * - JSON 파싱 실패 시 [requiredKeys] 전체를 "누락된 key" 로 간주하여 반환.
     * - 반환값이 비어 있으면, 모든 필수 key 가 존재한다고 볼 수 있다.
     *
     * 사용 예:
     *   val missing = validateRequiredKeys(payload, "endpoint", "method", "params")
     *   if (missing.isNotEmpty()) {
     *       // Web 으로부터 전달된 payload 가 비정상 (필수 key 누락)
     *   }
     */
    fun validateRequiredKeys(payload: String?, vararg requiredKeys: String): Set<String> {
        if (requiredKeys.isEmpty()) return emptySet()

        val json = try {
            payload?.let { JSONObject(it) }
        } catch (_: Exception) {
            null
        } ?: return requiredKeys.toSet()

        val missing = mutableSetOf<String>()
        for (key in requiredKeys) {
            if (!json.has(key)) {
                missing += key
            }
        }
        return missing
    }
}

