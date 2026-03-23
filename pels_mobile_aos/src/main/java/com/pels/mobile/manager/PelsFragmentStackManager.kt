package com.pels.mobile.manager

import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager

/**
 * MainActivity 의 Fragment Stack 전용 매니저.
 * 캐시(싱글톤 재사용), 표시 전환(add/hide), replace+BackStack 관리를 구조화한다.
 *
 * @param fragmentManager Activity의 supportFragmentManager
 * @param containerId Fragment가 붙을 컨테이너 뷰 ID (예: R.id.contentContainer)
 */
class PelsFragmentStackManager(
    private val fragmentManager: FragmentManager,
    private val containerId: Int
) {
    /**
     * Fragment 타입별 싱글톤 캐시 (한 개씩만 생성·재사용).
     * 메뉴별 루트 Fragment 등에 사용한다.
     */
    private val fragmentCache = mutableMapOf<String, Fragment>()

    /** 태그로 현재 FragmentManager에 추가된 Fragment 조회 */
    fun getFragmentByTag(tag: String): Fragment? =
        fragmentManager.findFragmentByTag(tag)

    /** 타입별 캐시된 Fragment 맵 (싱글톤 인스턴스 조회용) */
    fun getCachedFragments(): Map<String, Fragment> =
        fragmentCache.toMap()

    /** 현재 표시 중인 Fragment 목록 (hide된 것 포함, FragmentManager에 추가된 것만) */
    fun getActiveFragments(): List<Fragment> =
        fragmentManager.fragments

    /**
     * 캐시에서 태그에 해당하는 Fragment를 반환하고, 없으면 [factory]로 생성해 캐시에 넣은 뒤 반환.
     */
    fun getOrPutCached(tag: String, factory: () -> Fragment): Fragment =
        fragmentCache.getOrPut(tag, factory)

    /**
     * 기존 Fragment들을 모두 hide 한 뒤, [tag]에 해당하는 [fragment]를 add 또는 show.
     * 이미 추가된 경우 show만 수행한다.
     */
    fun showFragment(tag: String, fragment: Fragment) {
        if (fragmentManager.isStateSaved) return
        fragmentManager.executePendingTransactions()
        val transaction = fragmentManager.beginTransaction()
        transaction.setReorderingAllowed(true)
        fragmentManager.fragments.forEach { transaction.hide(it) }
        val existing = fragmentManager.findFragmentByTag(tag)
        if (existing == null) {
            transaction.add(containerId, fragment, tag)
        } else {
            transaction.show(existing)
        }
        transaction.commitNowAllowingStateLoss()
    }

    /**
     * [containerId]를 [fragment]로 replace 하고 [backStackName]으로 BackStack에 넣는다.
     * 상세 화면 등 스택 전용 Fragment용. (캐시에는 넣지 않음)
     *
     * @param args Fragment에 전달할 arguments (선택)
     */
    fun replaceAndAddToBackStack(tag: String, fragment: Fragment, backStackName: String, args: Bundle? = null) {
        if (args != null) fragment.arguments = args
        fragmentManager.beginTransaction()
            .replace(containerId, fragment, tag)
            .addToBackStack(backStackName)
            .commit()
    }

    /** BackStack에 항목이 있으면 true */
    fun canPopBackStack(): Boolean =
        fragmentManager.backStackEntryCount > 0

    /** BackStack 한 단계 pop */
    fun popBackStack() {
        fragmentManager.popBackStack()
    }
}
