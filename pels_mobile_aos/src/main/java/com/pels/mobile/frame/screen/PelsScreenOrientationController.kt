package com.pels.mobile.frame.screen

/**
 * Activity/Fragment 가 화면 회전을 동적으로 제어할 수 있도록 하는 인터페이스.
 * 방향 값은 [ScreenOrientation] 상수 사용 (예: [ScreenOrientation.PORTRAIT]).
 */
interface PelsScreenOrientationController {

    /**
     * 특정 방향으로 고정.
     * @param orientation [ScreenOrientation.PORTRAIT], [ScreenOrientation.LANDSCAPE] 등
     */
    fun lockOrientation(orientation: Int)

    /**
     * Activity 생성 시점의 기본 방향으로 복원.
     */
    fun restoreDefaultOrientation()
}

