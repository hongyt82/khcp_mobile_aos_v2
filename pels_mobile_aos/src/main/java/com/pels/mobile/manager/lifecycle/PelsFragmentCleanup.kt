package com.pels.mobile.manager.lifecycle

import androidx.fragment.app.Fragment
import com.pels.mobile.utils.config.PelsAppLog
import com.pels.mobile.utils.config.PelsLogTags

/**
 * Fragment 정적 참조 해제를 공용으로 실행하는 진입점.
 *
 * 정적/캐시 참조를 가진 Fragment는 [PelsFragmentStaticRefReleasable]을 구현하고,
 * 생명주기에서 아래 두 메서드만 호출하면 된다.
 *
 * - [onDetach]: onDetach() 마지막에 [PelsFragmentCleanup.onDetach] 호출
 * - [onDestroy]: onDestroy() 마지막에 [PelsFragmentCleanup.onDestroy] 호출
 *
 * GC 해제 실행 여부는 [PelsLogTags.GC_CLEANUP] 태그로 로그에 남으며, 디버그 빌드에서 확인할 수 있다.
 */
object PelsFragmentCleanup {

    private const val TAG = PelsLogTags.GC_CLEANUP

    /**
     * Fragment가 detach 될 때 호출.
     * [PelsFragmentStaticRefReleasable] 구현 시 [releaseStaticRefOnDetach]를 호출한다.
     *
     * 사용: Fragment.onDetach() 마지막에 호출
     * ```kotlin
     * override fun onDetach() {
     *     super.onDetach()
     *     PelsFragmentCleanup.onDetach(this)
     * }
     * ```
     */
    @JvmStatic
    fun onDetach(fragment: Fragment) {
        val name = fragment.javaClass.simpleName
        val isRemoving = fragment.isRemoving
        PelsAppLog.d(TAG, "[onDetach] fragment=$name isRemoving=$isRemoving")
        val releasable = fragment as? PelsFragmentStaticRefReleasable
        if (releasable != null) {
            PelsAppLog.d(TAG, "[onDetach] fragment=$name releaseStaticRefOnDetach(invoked)")
            releasable.releaseStaticRefOnDetach(isRemoving)
        }
    }

    /**
     * Fragment가 destroy 될 때 호출.
     * [PelsFragmentStaticRefReleasable] 구현 시 [releaseStaticRefOnDestroy]를 호출한다.
     *
     * 사용: Fragment.onDestroy() 마지막에 호출
     * ```kotlin
     * override fun onDestroy() {
     *     super.onDestroy()
     *     PelsFragmentCleanup.onDestroy(this)
     * }
     * ```
     */
    @JvmStatic
    fun onDestroy(fragment: Fragment) {
        val name = fragment.javaClass.simpleName
        PelsAppLog.d(TAG, "[onDestroy] fragment=$name")
        val releasable = fragment as? PelsFragmentStaticRefReleasable
        if (releasable != null) {
            PelsAppLog.d(TAG, "[onDestroy] fragment=$name releaseStaticRefOnDestroy(invoked)")
            releasable.releaseStaticRefOnDestroy()
        }
    }
}
