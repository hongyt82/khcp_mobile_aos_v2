package com.pels.mobile.frame.config

/**
 * 세션/자동 로그아웃 설정. (현재는 세션 만료에 대한 사항이 어떻게 추가될지 몰라 일단은 현재의 로직 구성으로 잡힌다는 전제아래 / 초기값 비활성화)
 *
 * 향후 "일정 시간 후 Login부터 보이게" 요구 시 아래 옵션만 변경하여 적용.
 * - [ENABLE_AUTO_LOGOUT] true 로 설정 시, [AUTO_LOGOUT_IDLE_MS] 경과 후 앱 재진입 시 Login 화면으로 이동.
 * - MainActivity 에서 포그라운드 진입 시 점검·갱신, 만료 시 로그아웃 플로우 호출.
 */
object PelsSessionConfig {
    /** true 로 바꾸면 세션 타임아웃 후 자동 로그아웃(Login 표시) 동작 */
    const val ENABLE_AUTO_LOGOUT: Boolean = false

    /** 세션 만료로 간주하는 유휴 시간(ms). 예: 15분 = 15 * 60 * 1000 */
    const val AUTO_LOGOUT_IDLE_MS: Long = 1 * 60 * 1000L
}
