package com.pels.mobile.api.session

import com.pels.mobile.api.data.dto.response.PelsLoginMResponse

/**
 * 로그인 세션(사용자 정보) in-memory 저장소.
 *
 * - 디스크에 저장하지 않으므로 앱 프로세스가 내려가면 자동 소멸한다.
 * - Activity/Fragment 생명주기와 무관하게 어디서든 접근 가능하다.
 */
object PelsLoginSessionStore {

    @Volatile
    private var loginResponse: PelsLoginMResponse? = null

    fun setLoginResponse(response: PelsLoginMResponse) {
        loginResponse = response
    }

    fun getLoginResponse(): PelsLoginMResponse? = loginResponse

    fun clear() {
        loginResponse = null
    }
}

