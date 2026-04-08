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

        /**
         * BugReport 기능 활성화 여부.
         * - true: 크래시/ANR 감시 및 로컬 bugReport 저장 활성화
         * - false: 완전 비활성화 (기존 앱 동작 영향 최소화 목적)
         */
        const val BUG_REPORT_ENABLED = "bug_report_enabled"

        /**
         * ANR-WatchDog 활성화 여부 (BugReport 기능이 켜져 있어야만 적용).
         * - true: UI thread hang 감시하여 ANR 순간 스택을 로컬에 저장
         * - false: ANR-WatchDog 미사용 (크래시 핸들링만 선택적으로 사용 가능)
         */
        const val BUG_REPORT_ANR_WATCHDOG_ENABLED = "bug_report_anr_watchdog_enabled"

        /**
         * 앱 내부 에러 로그 파일 누적 저장 기능 활성화 여부.
         * - true: PelsAppLog.e(...) 호출을 파일로 누적 (BugReport와 별개)
         * - false: 미수집
         *
         * 응급(Urgent) 화면에서만 제어하는 것을 전제로 한다.
         */
        const val BUG_REPORT_ERROR_LOG_ENABLED = "bug_report_error_log_enabled"
    }
}
