package com.pels.mobile.preferences

/**
 * SharedPreferences 키 (용도별).
 * PrefsNames 와 짝으로 사용 (예: SESSION 파일 → Session 키).
 */
object PelsPrefsKeys {

    /** 세션 (PrefsNames.SESSION) */
    object Session {
        const val LAST_ACTIVE_MS = "last_active_ms"
    }

    /** 사용자 (PrefsNames.USER) */
    object User {
        const val EMPLOYEE_ID = "employee_id"
    }

    /** 앱 설정 (PrefsNames.APP) */
    object App {
        /** OnBoarding 완료 여부. true 이면 설치 후 최초 실행이 아님. */
        const val ONBOARDING_COMPLETED = "onboarding_completed"
    }
}
