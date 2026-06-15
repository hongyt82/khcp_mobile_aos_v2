package com.pels.mobile.manager

import android.os.Bundle
import androidx.fragment.app.FragmentManager
import com.pels.mobile.datas.OperatingDocItem
import com.pels.mobile.manager.task.PelsFragmentTaskStrategy
import com.pels.mobile.frame.model.PelsMenuType
import com.pels.mobile.views.webview.CommonFragmentWebViewContainer

/**
 * MainActivity 의 Fragment 전환을 한 곳에서 수행하는 네비게이터.
 *
 * - [FragmentStackManager]: 캐시·표시·BackStack
 * - [PelsMainFragmentRegistry]: 태그·팩토리
 *
 * MainActivity 는 이 클래스만 용도별로 호출하면 되며,
 * 새 화면 전환 유형이 생기면 여기에 메서드만 추가하면 된다.
 *
 * @param fragmentManager Activity 의 supportFragmentManager
 * @param containerId Fragment 가 붙을 컨테이너 뷰 ID (예: R.id.contentContainer)
 */
class PelsMainFragmentNavigator(
    fragmentManager: FragmentManager,
    containerId: Int
) {
    private val stackManager = PelsFragmentStackManager(fragmentManager, containerId)

    // ----- 용도별 전환 API -----

    /** 최초 진입·'현재 작업 정보' 메뉴: WorkInfoFragment 표시 (캐시 후 show) */
    fun showWorkInfo() {
        val tag = PelsMainFragmentRegistry.Tags.Menu.WORK_INFO
        val fragment =
            stackManager.getOrPutCached(tag) { PelsMainFragmentRegistry.createWorkInfoFragment() }
        stackManager.showFragment(tag, fragment)
    }

    /** 사이드바 메뉴 선택: 메뉴별 단일 인스턴스 Fragment 캐시 후 표시 */
    fun showMenu(menuType: PelsMenuType) {
        val tag = PelsMainFragmentRegistry.Tags.Menu.forMenu(menuType)
        val fragment = stackManager.getOrPutCached(tag) {
            PelsMainFragmentRegistry.createFragmentForMenu(menuType)
        }
        stackManager.showFragment(tag, fragment)
        if (fragment is CommonFragmentWebViewContainer) {
            PelsMainFragmentRegistry.currentWebViewContainer = fragment
        }
    }

    /**
     * 운영절차서 리스트 → 상세(첨부 PDF 목록). replace + addToBackStack.
     * Fragment 등 외부에서 호출 가능하도록 public.
     */
    fun showOperatingDocDetail(docItem: OperatingDocItem) {
        val tag = PelsMainFragmentRegistry.Tags.Detail.OPERATING_DOC_DETAIL
        val fragment = PelsMainFragmentRegistry.createOperatingDocDetailFragment()
        val args = Bundle().apply { putParcelable(PelsMainFragmentRegistry.Args.ARG_DOC, docItem) }
        stackManager.replaceAndAddToBackStack(
            tag,
            fragment,
            PelsMainFragmentRegistry.BackStack.OPERATING_DETAIL,
            args
        )
    }

    // ----- BackStack (Back 키 처리용) -----

    fun canPopBackStack(): Boolean = stackManager.canPopBackStack()
    fun popBackStack() = stackManager.popBackStack()

    // ----- Fragment Task 전략 (앱 종료 / 앱 내 초기화 등) -----

    /** 캐시된 Fragment 중 [PelsFragmentTaskStrategy] 구현체에 앱 종료 확인 알림 */
    fun notifyAppExitConfirmed() {
        stackManager.getCachedFragments().values.forEach {
            (it as? PelsFragmentTaskStrategy)?.onAppExitConfirmed()
        }
    }

    /** 캐시된 Fragment 중 [PelsFragmentTaskStrategy] 구현체에 앱 내 종료/초기화 알림 */
    fun notifyInAppExitOrReset() {
        stackManager.getCachedFragments().values.forEach {
            (it as? PelsFragmentTaskStrategy)?.onInAppExitOrReset()
        }
    }
}
