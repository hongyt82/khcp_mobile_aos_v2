package com.pels.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.pels.mobile.R
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.OpenDocumentInfo
import com.pels.mobile.datas.PelsHeaderState
import com.pels.mobile.model.PelsMenuType
import com.pels.mobile.network.PelsNetworkMonitor
import com.pels.mobile.network.PelsNetworkState
import com.pels.mobile.session.PelsLoginSessionStore
import com.pels.mobile.utils.MaskingUtils
import com.pels.mobile.utils.TimeUtils

class PelsMainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application.applicationContext

    val eventOpenDocument = MutableLiveData<DownloadedDocumentInfo>()

    // 1. 메뉴별 라벨 텍스트 관리 맵
    val menuLabels: MutableMap<PelsMenuType, String> = mutableMapOf(
        PelsMenuType.DOC_OPERATING to app.getString(R.string.menu_operating),
        PelsMenuType.DOC_GUIDE to app.getString(R.string.menu_guide),
        PelsMenuType.DOC_PARTNER to app.getString(R.string.menu_partner),
        PelsMenuType.DOC_DRAWING to app.getString(R.string.menu_drawing),
        PelsMenuType.DOC_MYDOCS to app.getString(R.string.menu_sample),
        PelsMenuType.MY_PENDING to app.getString(R.string.menu_pending)+" (0)",
        PelsMenuType.MY_IN_PROGRESS to app.getString(R.string.menu_in_progress)+" (0)",
        PelsMenuType.MY_COMPLETED to app.getString(R.string.menu_completed)+" (0)",
        PelsMenuType.ORDER_INPUT to app.getString(R.string.menu_order_input),
        PelsMenuType.MY_ORDER to app.getString(R.string.menu_my_order),
        PelsMenuType.CUSTOM1 to app.getString(R.string.menu_custom1),
        PelsMenuType.CUSTOM2 to app.getString(R.string.menu_custom2),
        PelsMenuType.CUSTOM3 to app.getString(R.string.menu_custom3)
    )

    // 2. 대분류 타이틀 관리
    val categoryTitles = mutableMapOf(
        "SEARCH" to app.getString(R.string.category_search),
        "MY_DOCS" to app.getString(R.string.category_my_docs),
        "MY_DOCS_BOX" to app.getString(R.string.category_my_docs_box)+" (0)",
        "ORDER" to app.getString(R.string.category_order),
        "OTHER" to app.getString(R.string.category_other)
    )

    // 3. 메뉴별 Header 상태 정의 (변칙 적용 데이터)
    //    요구사항: 모든 화면에서 헤더 텍스트는 "작업 정보" 형식(시간 + 사용자)으로 통일하고,
    //    색상만 메뉴별로 다르게 유지한다.
    private val headerStateMap = mapOf(
        PelsMenuType.DOC_OPERATING to PelsHeaderState(
            app.getString(R.string.header_work_time),
            app.getString(R.string.header_work_user),
            0xFF42A5F5.toInt()
        ),
        PelsMenuType.MY_PENDING to PelsHeaderState(
            app.getString(R.string.header_work_time),
            app.getString(R.string.header_work_user),
            0xFF66BB6A.toInt()
        ),
        PelsMenuType.ORDER_INPUT to PelsHeaderState(
            app.getString(R.string.header_work_time),
            app.getString(R.string.header_work_user),
            0xFFFFA726.toInt()
        ),
        PelsMenuType.CUSTOM1 to PelsHeaderState(
            app.getString(R.string.header_work_time),
            app.getString(R.string.header_work_user),
            0xFFAB47BC.toInt()
        ),
        PelsMenuType.DOC_MYDOCS to PelsHeaderState(
            app.getString(R.string.header_work_time),
            app.getString(R.string.header_work_user),
            0xFFAB47BC.toInt()
        )
    )

    val eventDownloadComplatedDoc = MutableLiveData<DownloadedDocumentInfo>()

    private val _currentMenu = MutableLiveData<PelsMenuType?>(null)
    val currentMenu: LiveData<PelsMenuType?> = _currentMenu

    private val _navigateToMenu = MutableLiveData<PelsMenuType>()
    val navigateToMenu: LiveData<PelsMenuType> = _navigateToMenu

    private val _isSidebarVisible = MutableLiveData(true)
    val isSidebarVisible: LiveData<Boolean> = _isSidebarVisible

    val eventOpenMyDocs = MutableLiveData(false)


    // 초기 상태: 모두 접힘
    val isSearchExpanded = MutableLiveData(false)
    //val isMyDocsExpanded = MutableLiveData(false)
    val isMyDocsBoxExpanded = MutableLiveData(false)
    val isOrderSearchExpanded = MutableLiveData(false)
    val isOtherFormsExpanded = MutableLiveData(false)

    private val _showWorkInfoDialog = MutableLiveData<Boolean>()
    val showWorkInfoDialog: LiveData<Boolean> = _showWorkInfoDialog

    private val _headerState = MutableLiveData<PelsHeaderState>()
    val headerState: LiveData<PelsHeaderState> = _headerState

    /** 헤더 우측 네트워크 상태 표기 색상 (실시간 감지, Observing) */
    private val _networkStatusColor =
        MutableLiveData<Int>(PelsNetworkMonitor.stateToColor(PelsNetworkState.UNKNOWN))
    val networkStatusColor: LiveData<Int> = _networkStatusColor

    private val networkStateObserver = Observer<PelsNetworkState> { state ->
        _networkStatusColor.postValue(PelsNetworkMonitor.stateToColor(state))
    }

    init {
        // 초기 헤더는 "현재 시각 + 로그인 사용자"를 기본으로 표시
        _headerState.value = PelsHeaderState(
            title = TimeUtils.nowFormatted(),
            subInfo = buildHeaderUserText(),
            statusColor = 0xFF66BB6A.toInt()
        )
        PelsNetworkMonitor.state.observeForever(networkStateObserver)
        _networkStatusColor.value = PelsNetworkMonitor.stateToColor(
            PelsNetworkMonitor.state.value ?: PelsNetworkState.UNKNOWN
        )
    }

    override fun onCleared() {
        super.onCleared()
        PelsNetworkMonitor.state.removeObserver(networkStateObserver)
    }

    fun onMenuSelected(menuType: PelsMenuType) {
        _currentMenu.value = menuType
        _navigateToMenu.value = menuType
        updateHeaderState(menuType)
    }

    fun onShowWorkInfoClicked() {
        _currentMenu.value = null // 메뉴 선택 해제
        _showWorkInfoDialog.value = true
        // 헤더를 작업 정보 상태로 복구
        _headerState.value = PelsHeaderState(
            title = TimeUtils.nowFormatted(),
            subInfo = buildHeaderUserText(),
            statusColor = 0xFF66BB6A.toInt()
        )
    }

    fun onWorkInfoDialogDismissed() {
        _showWorkInfoDialog.value = false
    }

    private fun updateHeaderState(menuType: PelsMenuType) {
        // 모든 화면에서 헤더 텍스트는 "현재 시각 + 로그인 사용자"로 통일하고,
        // 색상만 메뉴별로 다르게 유지한다.
        val color = headerStateMap[menuType]?.statusColor ?: (_headerState.value?.statusColor
            ?: 0xFF66BB6A.toInt())
        _headerState.value = PelsHeaderState(
            title = TimeUtils.nowFormatted(),
            subInfo = buildHeaderUserText(),
            statusColor = color
        )
    }

    /**
     * Activity resume 등에서 호출: 헤더의 시각/사용자 표기만 최신으로 갱신한다.
     * (색상은 현재 값을 유지)
     */
    fun refreshHeaderWorkInfo() {
        val current = _headerState.value ?: PelsHeaderState(statusColor = 0xFF66BB6A.toInt())
        _headerState.value = current.copy(
            title = TimeUtils.nowFormatted(),
            subInfo = buildHeaderUserText()
        )
    }

    private fun buildHeaderUserText(): String {
        val resp = PelsLoginSessionStore.getLoginResponse()
        val userName = resp?.userName?.trim().orEmpty()
        val jjtxt5 = resp?.jikje5?.trim().orEmpty()

        return when {
            userName.isNotEmpty() && jjtxt5.isNotEmpty() -> "$userName(${
                MaskingUtils.maskTail(
                    jjtxt5,
                    4
                )
            }"

            userName.isNotEmpty() -> userName
            else -> app.getString(R.string.header_work_user)
        }
    }

    fun onClickedMyDocs(){
        eventOpenMyDocs.postValue(true)
    }

    fun toggleSidebar() = _isSidebarVisible.postValue(!(_isSidebarVisible.value ?: true))
    fun toggleSearch() = isSearchExpanded.postValue(!(isSearchExpanded.value ?: false))
    //fun toggleMyDocs() = isMyDocsExpanded.postValue(!(isMyDocsExpanded.value ?: false))

    fun toggleMyDocsBox() = isMyDocsBoxExpanded.postValue(!(isMyDocsBoxExpanded.value ?: false))
    fun toggleOrderSearch() = isOrderSearchExpanded.postValue(!(isOrderSearchExpanded.value ?: false))


    fun toggleOtherForms() = isOtherFormsExpanded.postValue(!(isOtherFormsExpanded.value ?: false))
}
