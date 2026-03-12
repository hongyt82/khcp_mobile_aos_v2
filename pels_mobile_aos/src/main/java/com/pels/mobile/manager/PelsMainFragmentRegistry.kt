package com.pels.mobile.manager

import androidx.fragment.app.Fragment
import com.pels.mobile.fragments.detail.PelsOperatingDocDetailFragment
import com.pels.mobile.fragments.menu.PelsDocumentFragment
import com.pels.mobile.fragments.menu.PelsDrawingFragment
import com.pels.mobile.fragments.menu.PelsGuideFragment
import com.pels.mobile.fragments.menu.PelsOperatingFragment
import com.pels.mobile.fragments.menu.PelsPartnerFragment
import com.pels.mobile.fragments.menu.PelsPdfListFragment
import com.pels.mobile.fragments.menu.PelsWorkInfoFragment
import com.pels.mobile.model.PelsMenuType
import com.pels.mobile.views.webview.CommonFragmentWebViewContainer
import com.pels.mobile.views.webview.PelsWebViewConfig

/**
 * MainActivity 및 하위 Fragment 에서 사용하는 모든 태그·인자 키·BackStack 이름을
 * 한 곳에서 관리하는 전용 클래스.
 *
 * 새 Fragment/메뉴/다이얼로그를 추가할 때 이 클래스에만 태그·인자·매핑을 추가하면 된다.
 */
object PelsMainFragmentRegistry {

    /** Fragment·Dialog 캐시·표시·findFragmentByTag 식별용 태그 (유형별 관리) */
    object Tags {
        /** 메뉴 유형: 사이드바·메인 영역 메뉴 Fragment 태그 */
        object Menu {
            /** 현재 작업 정보 (WorkInfoFragment) */
            const val WORK_INFO = "WORK_INFO"

            /**
             * 사이드바 메뉴별 단일 인스턴스 Fragment 태그.
             * [MenuType.name] 과 동일 (예: DOC_OPERATING, MY_PENDING).
             */
            fun forMenu(menuType: PelsMenuType): String = menuType.name
        }

        /** 상세메뉴 유형: 리스트 → 상세 화면 Fragment 태그 */
        object Detail {
            /** 운영절차서 상세·첨부 PDF 목록 (OperatingDocDetailFragment) */
            const val OPERATING_DOC_DETAIL = "OPERATING_DOC_DETAIL"
        }

        /** 다이얼로그 유형: DialogFragment 태그 */
        object Dialog {
            /** 운영절차서 검색 다이얼로그 (OperatingSearchDialogFragment) */
            const val OPERATING_SEARCH = "OperatingSearchDialog"
        }
    }

    /** Fragment arguments Bundle 키 */
    object Args {
        /** 운영절차서 상세: [OperatingDocItem] (OperatingDocDetailFragment) */
        const val ARG_DOC = "doc"

        /** 메뉴 타입 (DocumentFragment) */
        const val ARG_TYPE = "type"

        /** 내 문서 목록 모드 (PdfListFragment: PENDING / PROGRESS / COMPLETE) */
        const val ARG_LIST_MODE = "tag"
    }

    /** PdfListFragment 목록 모드 값 (내 문서: 대기/진행/완료) */
    object PdfListMode {
        const val PENDING = "PENDING"
        const val PROGRESS = "PROGRESS"
        const val COMPLETE = "COMPLETE"
    }

    /** addToBackStack(name) 에 넣는 BackStack 이름 */
    object BackStack {
        /** 운영절차서 리스트 → 상세 화면 진입 시 */
        const val OPERATING_DETAIL = "operating_detail"
    }

    /**
     * 메뉴 타입에 해당하는 전용 Fragment 인스턴스를 생성한다.
     * 새 메뉴/Fragment 추가 시 여기 when 분기만 추가하면 된다.
     */
    @JvmStatic
    fun createFragmentForMenu(menuType: PelsMenuType): Fragment = when (menuType) {
        // 운영절차서 / 지침서 / 협력사 메뉴는 모두 CommonFragmentWebViewContainer 기반 WebView 화면 사용
        PelsMenuType.DOC_OPERATING ->
            CommonFragmentWebViewContainer().apply {
                baseUrlProvider = { PelsWebViewConfig.BASE_URL }
                loadSubPath("Exam_Input.do")
            }

        PelsMenuType.DOC_GUIDE ->
            CommonFragmentWebViewContainer().apply {
                baseUrlProvider = { PelsWebViewConfig.BASE_URL }
                loadSubPath("Exam_Input.do")
            }

        PelsMenuType.DOC_PARTNER ->
            CommonFragmentWebViewContainer().apply {
                baseUrlProvider = { PelsWebViewConfig.BASE_URL }
                loadSubPath("Exam_Input.do")
            }

        PelsMenuType.DOC_DRAWING -> PelsDrawingFragment.getInstance()


        PelsMenuType.MY_PENDING -> PelsPdfListFragment.getInstance(PdfListMode.PENDING)
        PelsMenuType.MY_IN_PROGRESS -> PelsPdfListFragment.getInstance(PdfListMode.PROGRESS)
        PelsMenuType.MY_COMPLETED -> PelsPdfListFragment.getInstance(PdfListMode.COMPLETE)
        else -> PelsDocumentFragment.getInstance(menuType)
    }

    /** WorkInfoFragment 단일 인스턴스 생성 (캐시용 팩토리) */
    @JvmStatic
    fun createWorkInfoFragment(): Fragment = PelsWorkInfoFragment.getInstance()

    /** OperatingDocDetailFragment 단일 인스턴스 생성 (상세 진입 시 사용) */
    @JvmStatic
    fun createOperatingDocDetailFragment(): Fragment = PelsOperatingDocDetailFragment.getInstance()

}
