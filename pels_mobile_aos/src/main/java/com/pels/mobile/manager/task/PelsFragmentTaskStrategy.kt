package com.pels.mobile.manager.task

/**
 * Fragment 섹션별 Task 전략 프레임.
 *
 * 앱 생명주기·사용자 액션에 따라 섹션(Fragment) 단위로 선택적으로 초기화/복원 정책을 적용할 때 사용한다.
 * 필요한 이벤트만 override 하면 된다.
 *
 * **유형별 전략**
 * - [onAppExitConfirmed] : 사용자가 "앱 종료" 다이얼로그에서 확인을 눌렀을 때. (종료 전 호출)
 * - [onInAppExitOrReset] : 앱 내 종료/초기화 버튼 등으로 로그인 화면으로 갈 때 (예: startLoginAndClearTask 직전)
 * - [onEnterBackground] : 앱이 백그라운드로 갈 때 (선택 구현, 상태 유지 vs 일부 해제)
 * - [onProcessNewStart] : 프로세스가 새로 시작된 직후 (선택 구현, 보통은 새 ViewModel이라 불필요)
 */
interface PelsFragmentTaskStrategy {

    /**
     * 사용자가 "앱 종료" 확인을 눌렀을 때 호출된다.
     * 해당 섹션의 리스트·검색 결과 등 세션 상태를 초기화하여,
     * 다음 진입 시 "문서검색 전" 초기 화면이 보이도록 할 수 있다.
     */
    fun onAppExitConfirmed() {}

    /**
     * 앱 내 종료/초기화(예: 로그아웃, 세션 만료)로 로그인 화면으로 이동하기 직전에 호출된다.
     * 해당 섹션의 상태를 초기화할 때 사용한다.
     */
    fun onInAppExitOrReset() {}

    /**
     * 앱이 백그라운드로 갈 때 호출된다.
     * 상태 유지가 기본이면 no-op, 일부만 해제하려면 override.
     */
    fun onEnterBackground() {}

    /**
     * 프로세스가 새로 시작된 직후(Activity 재생성 등) 호출된다.
     * 보통은 ViewModel이 새로 생성되므로 override 불필요.
     */
    fun onProcessNewStart() {}
}

