package com.pels.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.viewModelScope
import com.daon.pdf_frame.data.DOControlType
import com.daon.pdf_frame.data.OverlayInfo
import com.daon.pdf_frame.data.ReqDownloadImageInfo
import com.google.gson.Gson
import com.pels.mobile.R
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsExamDetailMRequest
import com.pels.mobile.api.data.dto.response.PelsExamDetailMResponse
import com.pels.mobile.api.retrofit.config.PelsApiConfig
import com.pels.mobile.datas.DocInfoForImageDown
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.ImageDownloadInfo
import com.pels.mobile.datas.PelsHeaderState
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.frame.model.PelsMenuType
import com.pels.mobile.frame.network.PelsNetworkMonitor
import com.pels.mobile.frame.network.PelsNetworkState
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.datas.PDF_INFO
import com.pels.mobile.frame.utils.MaskingUtils
import com.pels.mobile.frame.utils.TimeUtils
import com.pels.mobile.views.ViewCheckWifi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PelsMainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application.applicationContext

    var isDocViewerOpened = false

    // 1. 메뉴별 라벨 텍스트 관리 맵
    val menuLabels: MutableMap<PelsMenuType, String> = mutableMapOf(
        PelsMenuType.SAP_SEARCH to app.getString(R.string.menu_sap),
        PelsMenuType.DOC_OPERATING to app.getString(R.string.menu_operating),
        PelsMenuType.DOC_GUIDE to app.getString(R.string.menu_guide),
        PelsMenuType.DOC_PARTNER to app.getString(R.string.menu_partner),
        PelsMenuType.DOC_ETC_FILE_LIST to app.getString(R.string.menu_etc_file_list),
        PelsMenuType.DOC_DRAWING to app.getString(R.string.menu_drawing),
        PelsMenuType.DOC_MYDOCS to app.getString(R.string.menu_my_doc),
        PelsMenuType.MY_PENDING to app.getString(R.string.menu_pending) + " (0)",
        PelsMenuType.MY_IN_PROGRESS to app.getString(R.string.menu_in_progress) + " (0)",
        PelsMenuType.MY_COMPLETED to app.getString(R.string.menu_completed) + " (0)",
        PelsMenuType.ORDER_INPUT to app.getString(R.string.menu_order_input),
        PelsMenuType.MY_ORDER to app.getString(R.string.menu_my_order),
        PelsMenuType.CUSTOM1 to app.getString(R.string.menu_custom1),
        PelsMenuType.CUSTOM2 to app.getString(R.string.menu_custom2),
        PelsMenuType.CUSTOM3 to app.getString(R.string.menu_custom3)
    )

    val menuTitleLabels: MutableMap<PelsMenuType, String> = mutableMapOf(
        PelsMenuType.SAP_SEARCH to app.getString(R.string.menu_sap),
        PelsMenuType.DOC_OPERATING to app.getString(R.string.menu_operating),
        PelsMenuType.DOC_GUIDE to app.getString(R.string.menu_guide),
        PelsMenuType.DOC_PARTNER to app.getString(R.string.menu_partner),
        PelsMenuType.DOC_ETC_FILE_LIST to app.getString(R.string.menu_etc_file_list),
        PelsMenuType.DOC_DRAWING to app.getString(R.string.menu_drawing),
        PelsMenuType.DOC_MYDOCS to app.getString(R.string.menu_my_doc),
        PelsMenuType.MY_PENDING to app.getString(R.string.menu_pending),
        PelsMenuType.MY_IN_PROGRESS to app.getString(R.string.menu_in_progress),
        PelsMenuType.MY_COMPLETED to app.getString(R.string.menu_completed),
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
        "MY_DOCS_BOX" to app.getString(R.string.category_my_docs_box) + " (0)",
        "ORDER" to app.getString(R.string.category_order),
        "OTHER" to app.getString(R.string.category_other)
    )

    val categoryTitleLabels = mutableMapOf(
        "SEARCH" to app.getString(R.string.category_search),
        "MY_DOCS" to app.getString(R.string.category_my_docs),
        "MY_DOCS_BOX" to app.getString(R.string.category_my_docs_box),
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

    private val _headerTitle = MutableLiveData<String>()
    val headerTile = _headerTitle

    private val _headerSubTitle = MutableLiveData<String>()
    val headerSubTile = _headerSubTitle

    private val _currentMenu = MutableLiveData<PelsMenuType?>(null)
    val currentMenu: LiveData<PelsMenuType?> = _currentMenu

    private val _navigateToMenu = MutableLiveData<PelsMenuType>()
    val navigateToMenu: LiveData<PelsMenuType> = _navigateToMenu

    private val _isSidebarVisible = MutableLiveData(true)
    val isSidebarVisible: LiveData<Boolean> = _isSidebarVisible

    val eventOpenMyDocs = MutableLiveData(false)

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    val downloadProgress = MutableLiveData<Int>()   // 0 ~ 100
    val isDownloading = MutableLiveData(false)

    private val _changeOverlayFile = MutableLiveData<PDF_INFO>()
    val changeOverlayFile: LiveData<PDF_INFO> = _changeOverlayFile

    private val _eventLogout = MutableLiveData<Unit>()
    val eventLogout: LiveData<Unit> = _eventLogout


    // 초기 상태: 모두 접힘
    val isSearchExpanded = MutableLiveData(true)
    val isSearchSAPExpanded = MutableLiveData(true)

    //val isMyDocsExpanded = MutableLiveData(true)
    val isMyDocsBoxExpanded = MutableLiveData(true)
    val isOrderSearchExpanded = MutableLiveData(true)
    val isOtherFormsExpanded = MutableLiveData(true)

    private val _showWorkInfoDialog = MutableLiveData<Boolean>()
    val showWorkInfoDialog: LiveData<Boolean> = _showWorkInfoDialog

    private val _headerState = MutableLiveData<PelsHeaderState>()
    val headerState: LiveData<PelsHeaderState> = _headerState

    /** 헤더 우측 네트워크 상태 표기 색상 (실시간 감지, Observing) */
    private val _networkStatus =
        MutableLiveData<ViewCheckWifi.STATUS_WIFI>(ViewCheckWifi.STATUS_WIFI.disconnected)
    val networkStatus: LiveData<ViewCheckWifi.STATUS_WIFI> = _networkStatus

    val listDocDownImages = mutableMapOf<Long, DocInfoForImageDown>()

    private val networkStateObserver = Observer<PelsNetworkState> { state ->
        _networkStatus.postValue(when(state){
            PelsNetworkState.GOOD -> ViewCheckWifi.STATUS_WIFI.connected
            PelsNetworkState.WEAK -> ViewCheckWifi.STATUS_WIFI.warning
            else -> ViewCheckWifi.STATUS_WIFI.disconnected
    }    )

    }

    init {
        // 초기 헤더는 "현재 시각 + 로그인 사용자"를 기본으로 표시
        _headerState.value = PelsHeaderState(
            title = TimeUtils.nowFormatted(),
            subInfo = buildHeaderUserText(),
            statusColor = 0xFF66BB6A.toInt()
        )
        PelsNetworkMonitor.state.observeForever(networkStateObserver)
        networkStateObserver.onChanged(PelsNetworkMonitor.state.value ?: PelsNetworkState.UNKNOWN)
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

        _headerTitle.value = menuLabels[menuType]

        val category =  when(menuType) {
            PelsMenuType.SAP_SEARCH,
            PelsMenuType.DOC_OPERATING,
            PelsMenuType.DOC_GUIDE,
            PelsMenuType.DOC_PARTNER,
            PelsMenuType.DOC_ETC_FILE_LIST, //수행자가 직접올린 pdf리스트
            PelsMenuType.DOC_MYDOCS,
            PelsMenuType.DOC_DRAWING -> "SEARCH"

                // 내 문서 소분류
            PelsMenuType.MY_PENDING,
            PelsMenuType.MY_IN_PROGRESS,
            PelsMenuType.MY_COMPLETED -> "MY_DOCS_BOX"

                // 오더검색 소분류
            PelsMenuType.ORDER_INPUT,
            PelsMenuType.MY_ORDER -> "ORDER"

                // 기타양식 소분류
            PelsMenuType.CUSTOM1,
            PelsMenuType.CUSTOM2,
            PelsMenuType.CUSTOM3 -> "OTHER"
        }

        _headerSubTitle.value = categoryTitleLabels[category]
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

        return "[ " + menuTitleLabels[currentMenu.value] + " ]      " + when {
            userName.isNotEmpty() && jjtxt5.isNotEmpty() -> "$userName(${
                MaskingUtils.maskTail(
                    jjtxt5,
                    4
                )
            })"

            userName.isNotEmpty() -> userName
            else -> app.getString(R.string.header_work_user)
        }
    }

    fun onClickedMyDocs() {
        eventOpenMyDocs.postValue(true)
    }

    fun toggleSidebar() = _isSidebarVisible.postValue(!(_isSidebarVisible.value ?: true))
    fun toggleSearch() = isSearchExpanded.postValue(!(isSearchExpanded.value ?: false))
    //fun toggleMyDocs() = isMyDocsExpanded.postValue(!(isMyDocsExpanded.value ?: false))
    fun toggleSearchSAP() = isSearchSAPExpanded.postValue(!(isSearchSAPExpanded.value ?: false))

    fun toggleMyDocsBox() = isMyDocsBoxExpanded.postValue(!(isMyDocsBoxExpanded.value ?: false))
    fun toggleOrderSearch() =
        isOrderSearchExpanded.postValue(!(isOrderSearchExpanded.value ?: false))


    fun toggleOtherForms() = isOtherFormsExpanded.postValue(!(isOtherFormsExpanded.value ?: false))

    fun updateDocument(dd: DownloadedDocumentInfo) {
        viewModelScope.launch {
            try {
                val CHCK_SNO = dd.docInfo.CHCK_SNO
                val PWPL_ID = dd.docInfo.PWPL_ID ?: ""
                val response =
                    PelsApiClient.pelsApi().examDetailM(PelsExamDetailMRequest(CHCK_SNO ?: 0, PWPL_ID))
                if (!response.isSuccess) {
                    _errorMessage.value = "데이터를 업데이트하는데 실패했습니다."
                    return@launch
                }



                val examDetail: PelsExamDetailMResponse? = response.getOrNull()

                val overlayInfo = Gson().fromJson(examDetail?.frmOverJson, OverlayInfo::class.java)
                val constraintsInfo =
                    null//Gson().fromJson(examDetail?.FRM_CONS_JSON, ConstraintsForTemplate::class.java)
                val pdfPath = examDetail?.pdfPath

                if (CHCK_SNO == null) {
                    throw IllegalStateException("CHCK_SNO is null")
                } else {
                    val docSession =
                        DOFileManager.getInstance().getDocument(CHCK_SNO, PWPL_ID)?.docSession
                            ?: return@launch
                    docSession.overlayFile.delete()
                    if (overlayInfo != null) saveFileOverly(
                        docSession.overlayFile,
                        examDetail?.frmOverJson!!
                    )

                    //docSession.constraintsFile.delete()
                    //if (constraintsInfo!=null) saveFileConstraints(docSession.constraintsFile, jsonResponse.FRM_CONS_JSON)

                    listDocDownImages[CHCK_SNO] = DocInfoForImageDown(docSession.overlayFile, mutableListOf())
                    listDocDownImages[CHCK_SNO]?.listDownList?.addAll(findDownloadImage(overlayInfo))
                }
            } catch (e: Exception) {
                _errorMessage.value = "데이터를 업데이트하는데 실패했습니다.\n${e.message}"
            }
        }
    }

    fun addDownloadImage(imgInfo: ReqDownloadImageInfo){
        val overlayFile = File(imgInfo.ovelayFilePath)
        val imageDownloadInfo = ImageDownloadInfo(
            imgInfo.CHCK_SNO,
            imgInfo.PWPL_ID,
            imgInfo.pageNo,
            imgInfo.attachmentId,
            "",
            imgInfo.url
        )
        listDocDownImages[imgInfo.CHCK_SNO] = DocInfoForImageDown(overlayFile, mutableListOf())
        listDocDownImages[imgInfo.CHCK_SNO]?.listDownList?.add(imageDownloadInfo)
        downloadImages()
    }

    // ======================
    // Overly.xml, Constraints.xml 저장하기
    // ======================
    fun saveFileOverly(overlayfile: File, overlayStr: String) {
        viewModelScope.launch {
            overlayfile.writeText(overlayStr)
        }
    }

    fun saveFileConstraints(constraintsfile: File, constraintsStr: String) {
        viewModelScope.launch {
            constraintsfile.writeText(constraintsStr)
        }
    }

    fun findDownloadImage(overlayInfo: OverlayInfo?):List<ImageDownloadInfo>{
        val listDownImage = mutableListOf<ImageDownloadInfo>()
        if (overlayInfo == null) return listDownImage

        for (pageTpl in overlayInfo.pages){
            val attachments = pageTpl.attachments ?: continue
            for (ctrl in attachments){
                if ((ctrl.type == DOControlType.ATTACHMENT_CAMERA.value || ctrl.type == "camera") && ctrl.url != null){
                    val CHCK_SNO = overlayInfo.doc?.publishId?.toLong() ?: continue
                    val PWPL_ID = overlayInfo.pwplId ?: continue
                    val fileName = ctrl.url?.substringAfterLast("/")?.substringBefore("?") ?: continue
                    val filePath = DOFileManager.getInstance().getImageDir(PWPL_ID,CHCK_SNO).absolutePath + "/$fileName"
                    if (File(filePath).exists()) continue
                    val imgInfo = ImageDownloadInfo(
                        CHCK_SNO,
                        PWPL_ID,
                        pageTpl.pdfPageNo,
                        ctrl.id,
                        filePath,
                        ctrl.url!!
                    )
                    listDownImage.add(imgInfo)
                }
            }
        }

        return listDownImage
    }

    fun downloadImages(){
        viewModelScope.launch {
            for (downDocInfo in listDocDownImages.values) {
                for (imageInfo in downDocInfo.listDownList) {
                    isDownloading.value = true
                    downloadProgress.value = 0

                    try {
                        val file = File(imageInfo.filePath)
                        withContext(Dispatchers.IO) {
                            var fileurl = ensureHttp(imageInfo.url)

                            val response = PelsApiClient.pelsApi().downloadFile(fileUrl = fileurl)
                            if (!response.isSuccess) {
                                throw IllegalStateException("서버 오류 ${response.getOrNull()}")
                            }

                            val body =
                                response.getOrNull() ?: throw IllegalStateException("PDF body null")
                            val totalSize = body.contentLength()

                            body.byteStream().use { input ->
                                file.outputStream().use { output ->
                                    val buffer = ByteArray(8 * 1024)
                                    var bytesRead: Int
                                    var downloaded = 0L

                                    while (input.read(buffer).also { bytesRead = it } != -1) {
                                        output.write(buffer, 0, bytesRead)
                                        downloaded += bytesRead

                                        if (totalSize > 0) {
                                            val progress =
                                                ((downloaded * 100) / totalSize).toInt()
                                            downloadProgress.postValue(progress)
                                        }
                                    }
                                }
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        _errorMessage.value = e.message ?: "이미지 다운로드 실패"
                    } finally {
                        isDownloading.value = false
                    }
                }
                changeInfoDownloadImageOnOverlay(downDocInfo)
            }
            listDocDownImages.clear()
        }
    }

    private fun changeInfoDownloadImageOnOverlay(downDocInfo: DocInfoForImageDown){
        viewModelScope.launch {
            var overlayStr = downDocInfo.overlayFile.readText()
            val overlayInfo = Gson().fromJson(overlayStr, OverlayInfo::class.java)
            for (imageInfo in downDocInfo.listDownList){
                for(pageTpl in overlayInfo?.pages?: emptyList()){
                    if (pageTpl.pdfPageNo == imageInfo.pageNo) {
                        val attachment = pageTpl.attachments?.find { it.id == imageInfo.attachmentId }
                        attachment?.imagePath = imageInfo.filePath
                        break
                    }
                }
            }
            overlayStr = Gson().toJson(overlayInfo)
            downDocInfo.overlayFile.writeText(overlayStr)
            val pdfInfo = PDF_INFO(overlayInfo.doc?.publishId?.toLong()?:0, overlayInfo.pwplId?:"")
            _changeOverlayFile.postValue(pdfInfo)
        }
    }

    private fun ensureHttp(url: String): String {
        return if (url.startsWith("http://") || url.startsWith("https://")) {
            url
        } else {
            PelsApiConfig.baseUrl + "/" + url
        }
    }

    fun findFileName(inputString: String?): String {
        return inputString
            ?.substringAfterLast('/')
            ?: ""
    }

    fun onClickedLogout(){
        _eventLogout.postValue(Unit)
    }
}
