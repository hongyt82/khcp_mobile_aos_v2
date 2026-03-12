package com.pels.mobile.manager.lifecycle

/**
 * Fragment가 정적(static/companion) 참조를 보유할 때, 앱 종료·제거 시 GC가 가능하도록
 * 해제 책임을 공통으로 정의하는 인터페이스.
 *
 * **적용 대상**
 * - 단일 인스턴스: `companion object { private var instance: FooFragment? }`
 * - 캐시 맵: `companion object { private val instanceMap = mutableMapOf<String, FooFragment>() }`
 *
 * **적용 방법**
 * 1. Fragment에서 [PelsFragmentStaticRefReleasable] 구현
 * 2. [releaseStaticRefOnDestroy]에서 자신의 정적 참조 해제 (instance = null 또는 removeFromCache(키))
 * 3. (선택) [releaseStaticRefOnDetach]에서 isRemoving 시 동일 해제로 조기 해제
 * 4. onDestroy() / onDetach()에서 [PelsFragmentCleanup] 호출로 공용 프레임 연결
 *
 * ```kotlin
 * override fun onDetach() {
 *     super.onDetach()
 *     PelsFragmentCleanup.onDetach(this)
 * }
 * override fun onDestroy() {
 *     super.onDestroy()
 *     PelsFragmentCleanup.onDestroy(this)
 * }
 * ```
 */
interface PelsFragmentStaticRefReleasable {

    /**
     * Fragment가 destroy 될 때 호출됨.
     * 정적 인스턴스 또는 캐시 맵에서 자신을 제거하여 GC 대상이 되도록 한다.
     * 앱 종료(Activity.finish()) 시 반드시 호출되므로 여기서 해제하면 누수 방지.
     */
    fun releaseStaticRefOnDestroy()

    /**
     * Fragment가 detach 될 때 호출됨. [isRemoving]이 true이면 이 Fragment만 제거되는 경우.
     * 단일 인스턴스/캐시 맵에서 자신을 제거하면, 메뉴 전환 등으로 제거 시 조기 해제 가능.
     * 기본은 no-op; 필요 시 override.
     */
    fun releaseStaticRefOnDetach(isRemoving: Boolean) {}
}
