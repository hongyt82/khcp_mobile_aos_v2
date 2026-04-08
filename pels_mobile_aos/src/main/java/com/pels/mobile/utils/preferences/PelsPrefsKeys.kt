package com.pels.mobile.utils.preferences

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

        /**
         * 앱 "최초 접속(첫 포그라운드 진입)" 시각 (epoch millis).
         *
         * - 설치 후 최초 실행 1회성 기록이 아니라, 해당 prefs 키가 비어 있을 때만 기록한다.
         * - 표시 포맷은 TimeUtils(yyyy-MM-dd HH:mm) 사용.
         */
        const val FIRST_OPEN_AT_MS = "first_open_at_ms"

        /**
         * 앱 "마지막 종료(백그라운드 전환)" 시각 (epoch millis).
         *
         * - ProcessLifecycleOwner.onStop 시점에 갱신된다.
         * - 표시 포맷은 TimeUtils(yyyy-MM-dd HH:mm) 사용.
         */
        const val LAST_CLOSE_AT_MS = "last_close_at_ms"
    }
}
