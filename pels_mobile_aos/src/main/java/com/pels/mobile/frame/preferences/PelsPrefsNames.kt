package com.pels.mobile.frame.preferences

/**
 * SharedPreferences 파일명 (용도별).
 * 어디서든 동일 이름으로 접근할 때 사용.
 */
object PelsPrefsNames {
    /** 세션 · 자동 로그아웃 */
    const val SESSION = "pels_session"

    /** 사용자 정보 (사번, 프로필 등) */
    const val USER = "pels_user"

    /** 앱 설정 (UI/기능 옵션 등) */
    const val APP = "pels_app"
}
