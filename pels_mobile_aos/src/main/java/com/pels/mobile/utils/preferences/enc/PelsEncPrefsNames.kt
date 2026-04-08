package com.pels.mobile.utils.preferences.enc

/**
 * 암호화 SharedPreferences 파일명 (용도별).
 * 평문 [com.pels.mobile.utils.preferences.PelsPrefsNames] 와 별도로 관리.
 */
object PelsEncPrefsNames {
    /** 세션 (암호화) */
    const val SESSION = "pels_enc_session"

    /** 사용자 정보 (암호화) */
    const val USER = "pels_enc_user"

    /** 앱 설정 (암호화) */
    const val APP = "pels_enc_app"
}
