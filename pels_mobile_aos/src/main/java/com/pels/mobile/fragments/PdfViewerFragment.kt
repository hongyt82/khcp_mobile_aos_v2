package com.pels.mobile.fragments

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.pels.mobile.frame.config.PelsAppLog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.databinding.DataBindingUtil
import androidx.exifinterface.media.ExifInterface
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.RecyclerView
import com.daon.pdf_frame.data.ATTACHMENT_EVENT_TYPE
import com.daon.pdf_frame.data.Attachment
import com.daon.pdf_frame.data.AttachmentPPCEventInfo
import com.daon.pdf_frame.data.Component
import com.daon.pdf_frame.data.ConstraintsForTemplate
import com.daon.pdf_frame.data.ControlInfo
import com.daon.pdf_frame.data.CtrlLog
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.daon.pdf_frame.data.ImageUploadInfo
import com.daon.pdf_frame.data.LOG_NETWORK_STATUS
import com.daon.pdf_frame.data.NETWORK_STATUS
import com.daon.pdf_frame.data.OverlayInfo
import com.daon.pdf_frame.data.OverlayManager
import com.daon.pdf_frame.data.PdfTextLineManager
import com.daon.pdf_frame.data.ReqDownloadImageInfo
import com.daon.pdf_frame.data.SUBBAR_TYPE
import com.daon.pdf_frame.data.USER_PERMISSION
import com.daon.pdf_frame.data.nowKorea
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.io.File
import java.io.FileOutputStream
import com.pels.mobile.frame.camera.image.PelsImageResizeOptions
import com.pels.mobile.frame.camera.image.PelsImageResizeUtils
import com.daon.pdf_frame.pdfviewer.PdfRendererView
import com.google.android.material.badge.ExperimentalBadgeUtils
import com.google.gson.Gson
import com.pels.mobile.R
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.databinding.FragmentPdfViewerBinding
import com.pels.mobile.datas.ChatItem
import com.pels.mobile.datas.ChatUser
import com.pels.mobile.datas.EXECUTOR
import com.pels.mobile.dialogs.ExecutorManagerDialog
import com.pels.mobile.dialogs.PelsAlertDialog
import com.pels.mobile.dialogs.PelsConfirmDialog
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.viewmodel.ChattingViewModel
import com.pels.mobile.viewmodel.PdfViewerViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

class
PdfViewerFragment : Fragment() {
    private lateinit var binding: FragmentPdfViewerBinding

    private val viewModel: PdfViewerViewModel by viewModels()
    val chatViewModel: ChattingViewModel by viewModels()

    private val TAG: String = "PdfViewerFragment"
    private var oldJumpToPageNumber = 0
    private var curPageNumber = 0

    private val pdfTextLineManager = PdfTextLineManager()
    private val searchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var imageUri: Uri? = null

    private var oldSubbarType: SUBBAR_TYPE = SUBBAR_TYPE.none

    var listenerChangePageNum: ((Int)->Unit)? = null
    var listenerClickSyncIndicator: (()->Unit)? = null
    var listenerBtnSyncMember: (()->Unit)? = null
    var listenerCloseDocument: (()->Unit)? = null

    var listenerSaveDocument: (()->Unit)? = null

    var listenerCompleteDocument: (()->Unit)? = null


    var listenerPdfRenderEnd: ((Boolean)->Unit)? = null
    var listenerPdfRenderStart: (()->Unit)? = null

    var listenerNewImageFileSaved: ((ImageUploadInfo)->Unit)? = null

    var listenerNeedDownloadImage: ((ReqDownloadImageInfo)->Unit)? = null


    private val hideDelay = 3000L
    private val handler = Handler(Looper.getMainLooper())

    private val hideRunnable = Runnable {
        binding.pageNaigate.visibility = View.GONE
    }

    private var canShowPageNavigateView = false

    private var needShowNetworkMode = false
    private var needEnableMenuToolTop: ENABLE_MENU_TOOL_TOP? = null

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->

            if (uri == null) return@registerForActivityResult

            // Uri → Bitmap (+ 방향 보정)
            val bitmap = loadBitmapWithExif(requireContext(), uri)

            // 내부 저장소에 저장
            val savedPath = saveBitmapToInternalStorage(requireContext(), bitmap)

            // 결과 사용
            viewModel.tempCameraBox?.let { cameraBox ->
                cameraBox.setFilePath(savedPath)

                val info = cameraBox.tag as ControlInfo
                viewModel.overlayManager?.changeImagePathCameraAttachmentCtrlInPage(
                    info.pageNo,
                    info.id,
                    savedPath
                )
            }
        }

    @OptIn(ExperimentalBadgeUtils::class)
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_pdf_viewer, container, false)
        binding.viewModel = viewModel
        binding.lifecycleOwner = viewLifecycleOwner

        viewModel.overlayManager = binding.pdfRenderView.overlayManager

        initCtrl()
        initMenuBarView()
        initSearchBarView()
        initPdfRenderView()
        initEditPageBarView()
        initObserver()


        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (viewModel.pdfFile!=null && viewModel.userPermission!=null){

            binding.pdfRenderView.initWithFile(viewModel.pdfFile!!, viewModel.userPermission!!, viewModel.isReadOnly)

            needEnableMenuToolTop?.let {
                viewModel.enableMenuToolTop = it
            }
            setEnableMenuToolTop()
            settingUserPermission()
            showNetworkSyncMode(needShowNetworkMode)

            if(viewModel.overlayJsonPath!=null){
                val fileOverlay = File(viewModel.overlayJsonPath!!)
                if (fileOverlay.exists()) {
                    val strOverlay = fileOverlay.readText(Charsets.UTF_8)
                    val overlayJson = Gson().fromJson(strOverlay, OverlayInfo::class.java)
                    overlayJson?.let { binding.pdfRenderView.overlayManager.set(it) }
                }
            }

            if(viewModel.constraintsJsonPath!=null) {
                val fileConstraints = File(viewModel.constraintsJsonPath!!)
                if (fileConstraints.exists()) {
                    val strConstraints = fileConstraints.readText(Charsets.UTF_8)
                    val constraintsJson =
                        Gson().fromJson(strConstraints, ConstraintsForTemplate::class.java)
                    constraintsJson?.let { binding.pdfRenderView.constraintsManager.set(it) }
                }
            }
        }

        setExecuorTextView()
    }

    private fun initCtrl(){
        binding.menuBarView.bindViewModel(this, viewLifecycleOwner)
        binding.searchBarView.bindViewModel(this, viewLifecycleOwner)
        binding.editPageBarView.bindViewModel(this, viewLifecycleOwner)
        binding.floatingDrawingToolbox.bindViewModel(this, viewLifecycleOwner)
        binding.pdfRenderView.bindViewModel(this, viewLifecycleOwner)
        binding.chattingView.bind(chatViewModel, viewLifecycleOwner)

        val orientation = resources.configuration.orientation
        setMenuConfigurationChanged(orientation)

        binding.pdfRenderView.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                showPageNavigate()
//                if (!binding.pdfRenderView.editMode && oldSubbarType!= SUBBAR_TYPE.serach_view && !binding.pdfRenderView.isLastToFingerScroll()) {
//                    if (orientation == Configuration.ORIENTATION_PORTRAIT){
//                        showSubBarView(SUBBAR_TYPE.page_navigate)
//                    }else {
//                        showSubBarView(SUBBAR_TYPE.none)
//                    }
//                }
            }

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    handler.removeCallbacks(hideRunnable)
                    handler.postDelayed(hideRunnable, hideDelay)
                }
            }
        })

        binding.pageNaigate.listenerGotoPage = { pageNumber ->
            gotoPage(pageNumber)
        }

        binding.pageNaigate.listenerFocusChange = { hasFocus ->
            if (hasFocus) {
                // 입력 시작 → hide 중지
                handler.removeCallbacks(hideRunnable)
            } else {
                // 입력 종료 → 다시 3초 카운트
                handler.postDelayed(hideRunnable, hideDelay)
            }
        }

        binding.layoutExecutor.setOnClickListener {
            showManageExecutorDialog()
            binding.pageNaigate.hideKeyboard()
        }
    }

    @OptIn(ExperimentalBadgeUtils::class)
    private fun initObserver(){
//        model.overlayManager?.let { overlayManager ->
//            overlayManager.initializedOverlayEvent.observe(viewLifecycleOwner) { initialized ->
//                binding.menuBarView.showPageNaigateButton(initialized)
//            }
//            binding.menuBarView.showPageNaigateButton(overlayManager.isInitialized)
//        }

        binding.pdfRenderView.listenerRequestCameraOpen = { cameraBox ->
            binding.pageNaigate.hideKeyboard()
            viewModel.tempCameraBox = cameraBox
            checkCameraPermissionAndOpen()
        }

        binding.pdfRenderView.listenerRequestGalleryOpen = { cameraBox ->
            binding.pageNaigate.hideKeyboard()
            viewModel.tempCameraBox = cameraBox
            openGallery()
        }

        binding.pdfRenderView.listenerMovetoPage = { pageNum ->
            gotoPage(pageNum)
        }

        viewModel.isLoadingListPdfLineInfo.observe(viewLifecycleOwner) { isLoading ->
            binding.searchBarView.setLoadingViewVisibility(isLoading)
        }

        pdfTextLineManager.eventExtractorComplated.observe(viewLifecycleOwner) {
            viewModel.isLoadingListPdfLineInfo.postValue(false)
            Log.w("WORD", "isLoadingListPdfLineInfo(false)")
        }

        pdfTextLineManager.eventSearched.observe(viewLifecycleOwner) {
            binding.searchBarView.setSearchCount(pdfTextLineManager.listSearchResult.size)
            pdfTextLineManager.curSearchResultNum =
                binding.pdfRenderView.setListSearchResult(pdfTextLineManager.listSearchResult)
            viewModel.isLoadingListPdfLineInfo.postValue(false)
        }

        viewModel.eventChangeChattingView.observe(viewLifecycleOwner) { isShowing ->
            if(viewModel.enableMenuToolTop?.NETWORK_SYNC_MODE == false) return@observe
            if(viewModel.enableMenuToolTop?.NETWORK_SYNC_SUB_CHAT == false) return@observe
            if (binding.menuBarView.getNetworkSyncMode()==false) return@observe

            binding.chattingView.visibility = if (isShowing) View.VISIBLE else View.GONE
            binding.layoutShowChat.visibility = if (isShowing) View.GONE else View.VISIBLE
            if(isShowing) viewModel.notReadChatCount.postValue(0)

        }

        viewModel.notReadChatCount.observe(viewLifecycleOwner) { count ->
            binding.tvChatBadge.visibility = if (count > 0) View.VISIBLE else View.GONE
            binding.tvChatBadge.text = "${count}"
        }

        chatViewModel.closeEvent.observe(viewLifecycleOwner) {
            binding.pageNaigate.hideKeyboard()
            viewModel.eventChangeChattingView.postValue(false)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                chatViewModel.chatItems.collect { chatItems ->
                    var newCount = 0
                    chatItems.forEach { item ->
                        if (item is ChatItem.Message) newCount++
                    }

                    val showChatView =  viewModel.eventChangeChattingView.value as Boolean
                    if (showChatView) {
                        viewModel.notReadChatCount.postValue(0)
                        viewModel.readChatCount = newCount
                    } else {
                        viewModel.notReadChatCount.postValue(newCount-viewModel.readChatCount)
                    }
                }
            }
        }
    }

    private fun initMenuBarView() {
        binding.menuBarView.listenerGotoPage = { pageNumber ->
            if (binding.pdfRenderView.pdfRendererCoreInitialised) {
                var smoothScroll = true
                if (abs(curPageNumber - pageNumber) > 3) smoothScroll = false

                oldJumpToPageNumber = pageNumber - 1
                binding.pdfRenderView.jumpToPage(oldJumpToPageNumber, smoothScroll)
            }
            showPageNavigate()
        }

        binding.menuBarView.viewModel.eventClickSyncIndicator.observe(viewLifecycleOwner) {
            binding.pageNaigate.hideKeyboard()
            listenerClickSyncIndicator?.invoke()
        }

        binding.menuBarView.viewModel.eventBtnSyncMember.observe(viewLifecycleOwner){
            binding.pageNaigate.hideKeyboard()
            val listChatUser = viewModel.userList
            if (listChatUser.isEmpty()) {
                listenerBtnSyncMember?.invoke()
                return@observe
            }
            val listUserName:MutableList<String> = mutableListOf()

            listChatUser.forEach { item ->
                listUserName.add(item.USER_NAME)
            }


            binding.menuBarView.showMemberPopup(listUserName)
        }

        binding.menuBarView.viewModel.eventBtnLeftMenu.observe(viewLifecycleOwner) {
            binding.pageNaigate.hideKeyboard()
            showSubBarView(SUBBAR_TYPE.left_menu)
        }

        binding.menuBarView.viewModel.eventBtnRightMenu.observe(viewLifecycleOwner) {
            binding.pageNaigate.hideKeyboard()
            showSubBarView(SUBBAR_TYPE.right_menu)
        }

        binding.menuBarView.viewModel.eventDrawingMode.observe(viewLifecycleOwner) { drawingMode ->
            binding.pageNaigate.hideKeyboard()
            if (binding.pdfRenderView.pdfRendererCoreInitialised) {
                binding.pdfRenderView.setEnableDrawing(drawingMode)
                if (drawingMode)  showSubBarView(SUBBAR_TYPE.drawing_toolbox)
                else showSubBarView(SUBBAR_TYPE.none)
            }
        }
        binding.rightMenuBarView.listenerDrawingMode = { drawingMode ->
            binding.pageNaigate.hideKeyboard()
            if (binding.pdfRenderView.pdfRendererCoreInitialised) {
                binding.pdfRenderView.setEnableDrawing(drawingMode)
                showSubBarView(SUBBAR_TYPE.drawing_toolbox)
            }
        }

        binding.menuBarView.viewModel.eventBtnSearch.observe(viewLifecycleOwner) {
            binding.pageNaigate.hideKeyboard()
            showSubBarView(SUBBAR_TYPE.serach_view)
        }

        binding.rightMenuBarView.listenerSearch =  {
            binding.pageNaigate.hideKeyboard()
            showSubBarView(SUBBAR_TYPE.serach_view)
        }

        binding.menuBarView.viewModel.eventEditingMode.observe(viewLifecycleOwner) { editingMode ->
            binding.pageNaigate.hideKeyboard()
            binding.pdfRenderView.changeEditPageMode(editingMode)
            if (editingMode) {
                showSubBarView(SUBBAR_TYPE.edit_page_bar_view)
            }else{
                showSubBarView(SUBBAR_TYPE.none)
            }
        }


        binding.rightMenuBarView.listenerEditPage = {
            binding.pageNaigate.hideKeyboard()
            binding.pdfRenderView.changeEditPageMode(true)
            showSubBarView(SUBBAR_TYPE.edit_page_bar_view)
        }

        binding.rightMenuBarView.listenerShowGroupBox =  {
            binding.pageNaigate.hideKeyboard()
            binding.pdfRenderView.showDialogGroupInCurrentPage()
            showSubBarView(SUBBAR_TYPE.none)
        }

        binding.rightMenuBarView.listenerQRCode = { barcode ->
            binding.pageNaigate.hideKeyboard()
            binding.pdfRenderView.showQrCodeInCurrentPage(barcode)
            showSubBarView(SUBBAR_TYPE.none)
        }

        binding.leftMenubarView.listenerCloseDocument = {
            listenerCloseDocument?.invoke()
        }

        binding.leftMenubarView.listenerSave = {
            listenerSaveDocument?.invoke()
        }

        binding.leftMenubarView.listenerComplete = {
            listenerCompleteDocument?.invoke()
        }

        binding.leftMenubarView.listenerMangExecutor = {
            showManageExecutorDialog()
        }

        binding.leftMenubarView.listenerCloseMenu = {
            showSubBarView(SUBBAR_TYPE.none)
        }
    }

    private fun initSearchBarView() {
        binding.searchBarView.viewModel.eventSearch.observe(viewLifecycleOwner) { searchText ->
            viewModel.isLoadingListPdfLineInfo.postValue(true)
            pdfTextLineManager.doSearchLineBinaryAsync(searchText, searchScope)
        }

        binding.searchBarView.viewModel.eventBtnClickedClose.observe(viewLifecycleOwner) {
            binding.searchBarView.visibility = View.GONE
            binding.searchBarView.initSearching()
            pdfTextLineManager.clearSearchResult()
            binding.pdfRenderView.setListSearchResult(pdfTextLineManager.listSearchResult)
        }

        binding.searchBarView.viewModel.eventBtnClickedPrevious.observe(viewLifecycleOwner) {
            if (curSearchResultInCurPage()) {
                val index = pdfTextLineManager.previousSearchResult()
                binding.pdfRenderView.gotoSearchResult(index)
                binding.searchBarView.setSearchIndex(index)
            } else {
                val index = binding.pdfRenderView.gotoNearstSearchResult(pdfTextLineManager.listSearchResult)
                binding.searchBarView.setSearchIndex(index)
            }
        }

        binding.searchBarView.viewModel.eventBtnClickedNext.observe(viewLifecycleOwner) {
            if (curSearchResultInCurPage()) {
                val index = pdfTextLineManager.nextSearchResult()
                binding.pdfRenderView.gotoSearchResult(index)
                binding.searchBarView.setSearchIndex(index)
            } else {
                val index = binding.pdfRenderView.gotoNearstSearchResult(pdfTextLineManager.listSearchResult)
                binding.searchBarView.setSearchIndex(index)
            }
        }
    }

    private fun initEditPageBarView() {
        binding.editPageBarView.viewModel.eventBtnClickedClose.observe(viewLifecycleOwner) {
            binding.menuBarView.viewModel.eventEditingMode.postValue(false)
        }

        binding.editPageBarView.viewModel.eventBtnClickedAddPage.observe(viewLifecycleOwner) {
            val curPageNumber = binding.editPageBarView.viewModel.curPageNumber
            val message = "${curPageNumber + 1}페이지가 추가됩니다."
            PelsConfirmDialog(this.requireContext(),
                "새로운 페이지를 추가하시겠습니까?",
                message) {
                val pagPtl = binding.pdfRenderView.addPdfPage(curPageNumber)
                if (pagPtl != null) {
                    binding.menuBarView.setPageTotalCount(binding.pdfRenderView.totalPageCount)
                    binding.pageNaigate.setPageTotalCount(binding.pdfRenderView.totalPageCount)
                    binding.pdfRenderView.sendPPCEventAddPdfPage(
                        pagPtl.page,
                        pagPtl.addPageSeq,
                        pagPtl.pdfPageNo)
                }
            }.show()
        }

        binding.editPageBarView.viewModel.eventBtnClickedSubPage.observe(viewLifecycleOwner) {
            val curPageNumber = binding.editPageBarView.viewModel.curPageNumber
            val message = "${curPageNumber}페이지가 삭제됩니다."
            PelsConfirmDialog(this.requireContext(),
                "새로운 페이지를 삭제하시겠습니까?",
                message) {
                val pagPtl = binding.pdfRenderView.removePdfPage(curPageNumber)
                if (pagPtl != null) {
                    binding.menuBarView.setPageTotalCount(binding.pdfRenderView.totalPageCount)
                    binding.pageNaigate.setPageTotalCount(binding.pdfRenderView.totalPageCount)
                    binding.pdfRenderView.sendPPCEventRemovePdfPage(
                        pagPtl.page,
                        pagPtl.addPageSeq,
                        pagPtl.pdfPageNo)
                    checkEnableBtnPageDel()
                }
            }.show()
        }

        binding.editPageBarView.viewModel.eventBtnClickedReloadPage.observe(viewLifecycleOwner) {

        }

        binding.editPageBarView.viewModel.eventBtnClickedAddTextbox.observe(viewLifecycleOwner) {
            binding.pdfRenderView.addTextBoxInPage(curPageNumber)
        }

        binding.editPageBarView.viewModel.eventBtnClickedAddCamerabox.observe(viewLifecycleOwner) {
            PelsConfirmDialog(requireContext(),
                "${curPageNumber}페이지에 카메라 컨트롤을 추가하시겠습니까?",
                "페이지 중앙에 카메라 컨트롤이 추가됩니다.") {
                binding.pdfRenderView.addCameraBoxInPage(curPageNumber)
            }.show()
        }

        binding.editPageBarView.viewModel.eventBtnClickedAddAuditorBox.observe(viewLifecycleOwner) {
            PelsConfirmDialog(requireContext(),
                "${curPageNumber}페이지에 입회점 컨트롤을 추가하시겠습니까?",
                "페이지 중앙에 입회점 컨트롤이 추가됩니다.") {
                binding.pdfRenderView.addAuditorBoxInPage(curPageNumber)
            }.show()
        }
    }

    @OptIn(ExperimentalBadgeUtils::class)
    private fun initPdfRenderView() {
        binding.pdfRenderView.eventInitedRenderCore.observe(viewLifecycleOwner) {
            binding.menuBarView.setPageTotalCount(binding.pdfRenderView.totalPageCount)
            binding.pageNaigate.setPageTotalCount(binding.pdfRenderView.totalPageCount)
            initFloatingDrawingToolbox()
        }

        binding.pdfRenderView.eventGotoSearchResultIndex.observe(viewLifecycleOwner) { curSearchResultNum ->
            pdfTextLineManager.curSearchResultNum = curSearchResultNum
        }


        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.pdfRenderView.ppcEvent.collect { ctrlLog ->
                    val pagePtl = viewModel.overlayManager?.getPageTpl(ctrlLog.doc.pageNo)
                    var ctrl: Component? = null
                    for (c in pagePtl?.components ?: listOf()) {
                        if (c.id == ctrlLog.ctrl.id) {
                            ctrl = c
                            break
                        }
                    }
                    if (ctrl == null) return@collect
                    ctrl.input_time = nowKorea()
                }
            }
        }

        binding.pdfRenderView.statusListener = object : PdfRendererView.StatusCallBack {
            override fun onPdfRenderSuccess() {
                viewModel.pdfFile?.let {
                    viewModel.isLoadingListPdfLineInfo.postValue(true)
                    val chckSno = viewModel.overlayManager?.getPublishId()?.toLong()
                    val pwplId = viewModel.overlayManager?.getPWPL_ID()
                    val documentDir = if(chckSno==null || pwplId==null) null else DOFileManager.getInstance().getDocDir(pwplId, chckSno)
                    pdfTextLineManager.extractTextPdfFile(requireContext(), it, documentDir)
                    listenerPdfRenderEnd?.invoke(true)
                }

                val savedPageNum = viewModel.savedPageNum
                Log.d("savepage", "savedPageNum=$savedPageNum")
                if (savedPageNum>1){
                    if (binding.pdfRenderView.pdfRendererCoreInitialised) {
                        binding.pdfRenderView.jumpToPage(savedPageNum-1, false)
                    }
                }
            }

            override fun onError(error: Throwable) {
                // PDF 렌더 에러
                Log.e(TAG, "======= ${error.message}")
                PelsAppLog.captureError(TAG, "======= ${error.message}", error)
            }

            override fun onPdfLoadStart() {
                // PDF 렌더 스타트
                viewModel.isLoadingListPdfLineInfo.postValue(true)
                Log.w("WORD", "isLoadingListPdfLineInfo(true)")
                listenerPdfRenderStart?.invoke()
            }

            override fun onPdfLoadProgress(
                progress: Int,
                downloadedBytes: Long,
                totalBytes: Long?
            ) {
                // PDF 로드 진행 상황 관련
                //
            }

            override fun onPdfLoadSuccess(absolutePath: String) {
            }

            override fun onPdfRenderStart() {}
            override fun onPageChanged(currentPage: Int, totalPage: Int) {
                curPageNumber = currentPage
                listenerChangePageNum?.invoke(curPageNumber)

                val showBtnShowGroupBox = haveDialogGrupInPage(currentPage)
                val showBtnQrCode = haveQRDialogGrupInPage(currentPage)

                binding.rightMenuBarView.showBtnQRCode(showBtnQrCode)
                binding.rightMenuBarView.showBtnGroupBox(showBtnShowGroupBox)
                binding.pageNaigate.setCurrentPageNumber(currentPage)
                binding.menuBarView.setCurrentPageNumber(currentPage)
                binding.editPageBarView.viewModel.curPageNumber = currentPage
                checkEnableBtnPageDel()
                showPageNavigate()
            }
        }
    }

    private fun checkEnableBtnPageDel(){
        var enableBtnPageDel = false
        val pageTpl = viewModel.overlayManager?.getPageTpl(curPageNumber)
        pageTpl?.let{
            if(it.pdfPageNo <= 0 && it.addPageSeq > 0) enableBtnPageDel = true
        }
        binding.editPageBarView.enableBtnDeletePage(enableBtnPageDel)
    }

    private fun initFloatingDrawingToolbox() {
        binding.floatingDrawingToolbox.viewModel.drawMode.observe(viewLifecycleOwner) { mode ->
            binding.pdfRenderView.drawingSettings.drawingMode.postValue(mode)
        }

        binding.floatingDrawingToolbox.viewModel.penColor.observe(viewLifecycleOwner) { color ->
            binding.pdfRenderView.drawingSettings.color.postValue(color)
        }

        binding.floatingDrawingToolbox.viewModel.penThickness.observe(viewLifecycleOwner) { thickness ->
            binding.pdfRenderView.drawingSettings.thickness.postValue(thickness.toFloat()+1)

        }

        binding.floatingDrawingToolbox.listenerDismiss = {
            if (binding.pdfRenderView.pdfRendererCoreInitialised) {
                binding.menuBarView.viewModel.eventDrawingMode.postValue(false)
            }
        }
    }

    fun loadPdfFileFromAssets(
        pdfFilePath: String,
        pdfPassword: String? = null,
        overlayJsonPath: String? = null,
        constraintsJsonPath: String? = null,
        isReadOnly: Boolean = false
    ) {
        copyPdfFromAssetsToCache(pdfFilePath)?.let { pdfFile ->
            viewModel.loadPdfFileFromAssets(pdfFile, pdfPassword, overlayJsonPath, constraintsJsonPath, isReadOnly)
            viewModel.pdfFile?.let {
                binding.pdfRenderView.initWithFile(it)
            }
        }

        viewModel.overlayJsonPath?.let { assetName ->
            binding.pdfRenderView.loadAssetTemplate(assetName)
        }

        viewModel.constraintsJsonPath?.let { assetName ->
            binding.pdfRenderView.loadAssetConstraints(assetName)
        }
    }
    fun copyPdfFromAssetsToCache(assetFileName: String): File? {
        return try {
            val inputStream = this.requireContext().assets.open(assetFileName)
            val outFile = File(this.requireContext().cacheDir, assetFileName)

            inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }

            outFile  // 성공 시 File 반환
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    //현재 페이지에 현재 마킹된 검색결과가 있는 확인
    private fun curSearchResultInCurPage(): Boolean {
        val curSearchResult = pdfTextLineManager.listSearchResult.getOrNull(pdfTextLineManager.curSearchResultNum)
        viewModel.overlayManager?.let { overlayManager ->
            if (overlayManager.isInitialized) {
                val pagPtl = overlayManager.getPageTpl(curPageNumber)
                if (curSearchResult != null && pagPtl != null) {
                    //Log.d("WORD", " curSearchResult.page = ${curSearchResult.page}, pagPtl.pdfPageNo = ${pagPtl.pdfPageNo}")
                    if (abs(curSearchResult.page - pagPtl.pdfPageNo) > 1) return false
                }
            } else {
                if (curSearchResult != null) {
                    //Log.d("WORD", " curSearchResult.page = ${curSearchResult.page}, curPageNumber = ${curPageNumber}")
                    if (abs(curSearchResult.page - curPageNumber) > 1) return false
                }
            }
        }

        return true
    }

    private fun showAlertDialog(title: String, message: String, positiveLisener: () -> Unit) {
        PelsConfirmDialog(this.requireContext(),
            title,
            message) {
            positiveLisener()
        }.show()
    }

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                openCamera()
            } else {
                Toast.makeText(requireContext(), "카메라 권한이 필요합니다.", Toast.LENGTH_SHORT).show()
            }
        }

    private fun checkCameraPermissionAndOpen() {
        when {
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED -> {
                openCamera()
            }

            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                Toast.makeText(requireContext(), "카메라 사용 권한이 필요합니다.", Toast.LENGTH_SHORT).show()
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }

            else -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    /** 카메라 실행 후 결과 처리 */
    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->

            if (!success || imageUri == null) return@registerForActivityResult

            // ⭐ URI 기반 보정 (path 사용 ❌)
            val fixedBitmap = fixCameraImage(requireContext(), imageUri!!)

            val savedPath = saveBitmapToInternalStorage(
                requireContext(),
                fixedBitmap
            )

            viewModel.tempCameraBox?.let { cameraBox ->
                cameraBox.setFilePath(savedPath)

                val info = cameraBox.tag as ControlInfo
                viewModel.overlayManager?.changeImagePathCameraAttachmentCtrlInPage(
                    info.pageNo,
                    info.id,
                    savedPath
                )

                val imgInfo = ImageUploadInfo(
                    viewModel.overlayManager?.getPublishId()?.toLong() ?: 0,
                    viewModel.overlayManager?.getPWPL_ID() ?: "",
                    info.pageNo,
                    info.id,
                    savedPath,
                    null,
                    nowKorea()
                )

                listenerNewImageFileSaved?.invoke(imgInfo)
            }
        }

    fun fixCameraImage(context: Context, uri: Uri): Bitmap {

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot open input stream")

        val bitmap = BitmapFactory.decodeStream(inputStream)

        val exif = context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it)
        } ?: return bitmap

        val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )

        val matrix = Matrix()

        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }

        val bitmap01 = Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true
        )

        return resizeIfNeeded(bitmap01)
    }

    private fun resizeIfNeeded(bitmap: Bitmap, maxWidth: Int = 2560): Bitmap {
        if (bitmap.width <= maxWidth) return bitmap

        val ratio = maxWidth.toFloat() / bitmap.width
        val height = (bitmap.height * ratio).toInt()

        return Bitmap.createScaledBitmap(bitmap, maxWidth, height, true)
    }


    private fun openCamera() {
        imageUri = createTempImageUri()
        takePictureLauncher.launch(imageUri)
    }

    private fun createTempImageUri(): Uri {
        val file = if (viewModel.imagesDir.isNullOrEmpty()) File(requireContext().filesDir, "temp_capture.jpg")
                   else File(viewModel.imagesDir, "temp_capture.jpg")


        return FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            file
        )
    }

    private fun haveDialogGrupInPage(currentPage: Int): Boolean {
        binding.pdfRenderView.overlayManager.getPageTpl(currentPage)?.constraintPageNo?.let { constraintPageNo ->
            binding.pdfRenderView.constraintsManager.getPageInfo(constraintPageNo)
                ?.let { constraintsInPage ->
                    return !constraintsInPage.dialoges.isNullOrEmpty()
                }
        }
        return false
    }

    private fun haveQRDialogGrupInPage(currentPage: Int): Boolean {
        binding.pdfRenderView.overlayManager.getPageTpl(currentPage)?.constraintPageNo?.let { constraintPageNo ->
            binding.pdfRenderView.constraintsManager.getPageInfo(constraintPageNo)
                ?.let { constraintsInPage ->
                    return !constraintsInPage.qr_dialoges.isNullOrEmpty()
                }
        }
        return false
    }

    fun saveBitmapToInternalStorage(context: Context, bitmap: Bitmap): String {
        val attachmentId = viewModel.tempCameraBox?.controlId ?: ""

        val file = if (viewModel.imagesDir.isNullOrEmpty()) File(context.filesDir, "${attachmentId}_${System.currentTimeMillis()}.jpg")
                   else File(viewModel.imagesDir, "${attachmentId}_${System.currentTimeMillis()}.jpg")

        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.flush()
        }

        // 기존 동작(rotate/resize → JPEG(85) 저장)은 유지하고,
        // 저장 결과가 큰 경우에만 업로드 정책(기본 4MB 이하)으로 한 번 더 보정한다.
        runCatching {
            if (file.length() > PelsImageResizeOptions.DEFAULT_UPLOAD_MAX_BYTES) {
                val tmp = File(file.parentFile ?: context.filesDir, "UP_${file.name}")

                PelsImageResizeUtils.resizeJpegForServerUpload(
                    inputFile = file,
                    outputFile = tmp,
                    options = PelsImageResizeOptions.forServerUpload(
                        maxWidth = 2560,
                        maxHeight = 2560,
                        jpegQuality = 85,
                        maxOutputBytes = PelsImageResizeOptions.DEFAULT_UPLOAD_MAX_BYTES
                    )
                )

                // 경로는 그대로 유지(기존 file에 overwrite)
                if (tmp.exists()) {
                    tmp.copyTo(file, overwrite = true)
                    tmp.delete()
                }
            }
        }
        return file.absolutePath
    }

    fun loadPdfFile(
        pdfFilePath: String,
        pdfPassword: String? = null,
        overlayJsonPath: String? = null,
        constraintsJsonPath: String? = null,
        userPermission: USER_PERMISSION,
        isReadOnly: Boolean,
        imagesDir: String? = null
    ) {
        val pdfFile = File(pdfFilePath)

        loadPdfFile(pdfFile, pdfPassword, overlayJsonPath, constraintsJsonPath, userPermission, isReadOnly, imagesDir)
    }

    fun setPdfFileInfo(
        pdfFile: File,
        pdfPassword: String? = null,
        overlayJsonPath: String? = null,
        constraintsJsonPath: String? = null,
        userPermission: USER_PERMISSION,
        isReadOnly: Boolean,
        imagesDir: String? = null
    ){
        if (!pdfFile.exists()) {
            Log.e("PDF", "PDF 파일이 존재하지 않음: ${pdfFile.absolutePath}")
            PelsAppLog.captureError("PDF", "PDF 파일이 존재하지 않음: ${pdfFile.absolutePath}", null)
            return
        }
        viewModel.loadPdfFile(pdfFile, pdfPassword, overlayJsonPath, constraintsJsonPath, isReadOnly, imagesDir)
        viewModel.userPermission = userPermission
    }

    fun loadPdfFile(
        pdfFile: File,
        pdfPassword: String? = null,
        overlayJsonPath: String? = null,
        constraintsJsonPath: String? = null,
        userPermission: USER_PERMISSION,
        isReadOnly: Boolean,
        imagesDir: String? = null
    ) {
        if (!pdfFile.exists()) {
            Log.e("PDF", "PDF 파일이 존재하지 않음: ${pdfFile.absolutePath}")
            PelsAppLog.captureError("PDF", "PDF 파일이 존재하지 않음: ${pdfFile.absolutePath}", null)
            return
        }

        viewModel.loadPdfFile(pdfFile, pdfPassword, overlayJsonPath, constraintsJsonPath, isReadOnly, imagesDir)

        viewModel.pdfFile?.let {
            binding.pdfRenderView.initWithFile(
                file=it,
                userPermission=userPermission,
                isReadOnly=isReadOnly)
        }

        if (!overlayJsonPath.isNullOrEmpty()) {
            val fileOverlay = File(overlayJsonPath)
            if (fileOverlay.exists()) {
                val strOverlay = fileOverlay.readText(Charsets.UTF_8)
                val overlayJson = Gson().fromJson(strOverlay, OverlayInfo::class.java)
                overlayJson?.let { binding.pdfRenderView.overlayManager.set(it) }
            }
        }

        if (!constraintsJsonPath.isNullOrEmpty()) {
            val fileConstraints = File(constraintsJsonPath)
            if (fileConstraints.exists()) {
                val strConstraints = fileConstraints.readText(Charsets.UTF_8)
                val constraintsJson =
                    Gson().fromJson(strConstraints, ConstraintsForTemplate::class.java)
                constraintsJson?.let { binding.pdfRenderView.constraintsManager.set(it) }
            }
        }
    }

    fun loadPdfFile(
        pdfFile: File,
        pdfPassword: String? = null,
        overlayJson: OverlayInfo? = null,
        constraintsJson: ConstraintsForTemplate? = null,
        userPermission: USER_PERMISSION,
        isReadOnly: Boolean,
        imagesDir: String? = null
    ){
        if (!pdfFile.exists()) {
            Log.e("PDF", "PDF 파일이 존재하지 않음: ${pdfFile.absolutePath}")
            PelsAppLog.captureError("PDF", "PDF 파일이 존재하지 않음: ${pdfFile.absolutePath}", null)
            return
        }

        viewModel.loadPdfFile(pdfFile, pdfPassword, null, null, isReadOnly, imagesDir)

        binding.pdfRenderView.initWithFile(
            file = pdfFile,
            userPermission = userPermission,
            isReadOnly = isReadOnly)
        overlayJson?.let{binding.pdfRenderView.overlayManager.set(it)}
        constraintsJson?.let{binding.pdfRenderView.constraintsManager.set(it)}
    }

    override fun onDestroyView() {
        super.onDestroyView()
        viewModel.savedPageNum = binding.pageNaigate.lastCurPageNumber
        Log.d("savepage", "set -> savedPageNum=$viewModel.savedPageNum")
        listenerSaveDocument?.invoke()
        binding.pdfRenderView.release()
    }

    override fun onDestroy() {
        super.onDestroy()
        searchScope.cancel()
    }

    private fun openGallery() {
        pickImageLauncher.launch("image/*")
    }

    private fun loadBitmapWithExif(context: Context, uri: Uri): Bitmap {

        val resolver = context.contentResolver

        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it)
        } ?: throw IllegalStateException("Bitmap decode failed")

        val exif = resolver.openInputStream(uri)?.use {
            ExifInterface(it)
        }

        val orientation = exif?.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        ) ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()

        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        }

        return Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true
        )
    }

    @OptIn(ExperimentalBadgeUtils::class)
    fun setLogSendStatus(status: LOG_NETWORK_STATUS){
        binding.menuBarView.setLogNetWorkStatus(status)
    }

    @OptIn(ExperimentalBadgeUtils::class)
    fun setNetworkStatus(status: NETWORK_STATUS) {
        binding.menuBarView.setNetworkStatus(status)
    }

    fun requestShowNetworkSyncMode(show: Boolean) {
        needShowNetworkMode = show
    }

    @OptIn(ExperimentalBadgeUtils::class)
    fun showNetworkSyncMode(show: Boolean){
        val nwsMode = viewModel.enableMenuToolTop?.NETWORK_SYNC_MODE ?: false
        val nwsChat = viewModel.enableMenuToolTop?.NETWORK_SYNC_SUB_CHAT ?: false
        binding.menuBarView.showNetworkSyncMode(nwsMode&&show)

        if(nwsMode&&show&&nwsChat) {
            viewModel.eventChangeChattingView.postValue(false)
        }else {
            binding.layoutShowChat.visibility = View.GONE
            binding.chattingView.visibility = View.GONE
        }
    }

    /**
     * Room 동기화용: 1-based 페이지 번호로 이동.
     */
    fun syncJumpToPage(pageNum1Based: Int) {
        if (!::binding.isInitialized) return
        // 긴 거리 이동 시 즉시 이동 (순차 스크롤 방지)
        val targetPage0Based = (pageNum1Based - 1).coerceAtLeast(0)
        val distance = abs(curPageNumber - pageNum1Based)
        val smoothScroll = distance <= 3  // 거리 3 이하일 때만 smoothScroll 사용
        binding.pdfRenderView.jumpToPage(targetPage0Based, smoothScroll, 150L)
    }

    /**
     * Room 동기화용: 컨트롤 값 설정 (setForm 수신 시 호출).
     */
    fun syncSetControlValue(ctrlId: String, pageNum: Int, value: String, type: String?) {
        if (ctrlId == "drawing") {
            viewModel.overlayManager?.setStrokeValue(pageNum, value)
            binding.pdfRenderView.updateDrawingView(pageNum)
        }else if(ctrlId == "addPage") {
            binding.pdfRenderView.addPdfPage(value.toInt())
        }else if(ctrlId == "removePage") {
            binding.pdfRenderView.removePdfPage(value.toInt())
        }else if(type == "camera"){
            syncSetCameraValue(ctrlId, pageNum, value)
        }else {
            binding.pdfRenderView.setCtrlValue(ctrlId, pageNum, value)
        }
    }

    fun setChatUserList(chatUserlist:List<ChatUser>){
        viewModel.userList.clear()
        viewModel.userList.addAll(chatUserlist)
        setBadgeSyncMamber(chatUserlist.size)
    }

    fun setBadgeSyncMamber(count:Int) {
        binding.menuBarView.setBadgeSyncMamber(count)
    }

    fun isSyncScroll(): Boolean{
        return binding.menuBarView.isSyncScroll()
    }

    fun getPPCEvent():MutableSharedFlow<CtrlLog>{
        return binding.pdfRenderView.ppcEvent
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
    }

    private fun setMenuConfigurationChanged(orientation: Int) {
//        if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
//            canShowPageNavigateView = false
//            binding.menuBarView.showPageNaigateButton(true)
//            binding.pageNaigate.visibility = View.GONE
//        } else if (orientation == Configuration.ORIENTATION_PORTRAIT) {
//            canShowPageNavigateView = true
//            binding.menuBarView.showPageNaigateButton(false)
//            showPageNavigate()
//        }
        binding.menuBarView.viewModel.eventDrawingMode.value = false
        binding.menuBarView.viewModel.eventEditingMode.value = false
        showSubBarView(SUBBAR_TYPE.none)
    }
    fun showPageNavigate(){
        if (canShowPageNavigateView) {
            binding.pageNaigate.visibility = View.VISIBLE
            handler.removeCallbacks(hideRunnable)
            handler.postDelayed(hideRunnable, hideDelay)
        }
    }

    fun gotoPage(pageNum: Int){
        if (binding.pdfRenderView.pdfRendererCoreInitialised) {
            var smoothScroll = true
            if (abs(curPageNumber - pageNum) > 3) smoothScroll = false

            oldJumpToPageNumber = pageNum - 1
            binding.pdfRenderView.jumpToPage(oldJumpToPageNumber, smoothScroll)
        }
        showPageNavigate()
    }

    private fun showManageExecutorDialog(){
        val chckSno = viewModel.overlayManager?.getPublishId() ?: return
        val pwplId = viewModel.overlayManager?.getPWPL_ID() ?: return
        val name = PelsLoginSessionStore.getLoginResponse()?.userName ?: return

        if (oldSubbarType == SUBBAR_TYPE.left_menu) {
            showSubBarView(SUBBAR_TYPE.none)
        }

        val userInfo = EXECUTOR(CHCK_SNO = chckSno.toLong(), PWPL_ID = pwplId, executor_id = 0L, name = name)
        ExecutorManagerDialog(requireContext(), userInfo) { selected ->
            // 선택된 EXECUTOR 여기서 받음
            Log.d("RESULT", "선택: ${selected.name}")
            setExecuorTextView()
        }.show()
    }

    private fun setExecuorTextView(){
        val CHCKSNO = viewModel.overlayManager?.getPublishId() ?: return
        val PWPL_ID = viewModel.overlayManager?.getPWPL_ID() ?: return

        val executorList = DOFileManager.getInstance().getExecutorList(CHCKSNO.toLong(), PWPL_ID)
        val selExecutorMain = DOFileManager.getInstance().getExecutorMain(CHCKSNO.toLong(), PWPL_ID) ?: null

        if (executorList.isEmpty() || selExecutorMain == null || selExecutorMain.executor_id == 0L){
            binding.tvExecutor.text = PelsLoginSessionStore.getLoginResponse()?.userName?:" "
        }else{
            for (executor in executorList){
                if (executor.executor_id == selExecutorMain.executor_id) {
                    binding.tvExecutor.text = executor.name
                    break
                }
            }
        }
    }

    fun showSubBarView(intype:SUBBAR_TYPE) {
        var type = intype
        if (type == SUBBAR_TYPE.page_navigate) {
            val orientation = resources.configuration.orientation
            setMenuConfigurationChanged(orientation)
        }else if(type != SUBBAR_TYPE.none && type != SUBBAR_TYPE.serach_view){
            binding.pageNaigate.visibility = View.GONE
        }

        if (oldSubbarType == SUBBAR_TYPE.right_menu && type == SUBBAR_TYPE.right_menu) {
            type = SUBBAR_TYPE.none
        }

        if (oldSubbarType == SUBBAR_TYPE.left_menu && type == SUBBAR_TYPE.left_menu) {
            type = SUBBAR_TYPE.none
        }

        if (oldSubbarType == SUBBAR_TYPE.serach_view && type != SUBBAR_TYPE.serach_view) {
            binding.searchBarView.viewModel.eventBtnClickedClose.postValue(Unit)
        }
        if (oldSubbarType == SUBBAR_TYPE.edit_page_bar_view && type != SUBBAR_TYPE.edit_page_bar_view) {
            binding.editPageBarView.viewModel.eventBtnClickedClose.postValue(Unit)
        }
        if (oldSubbarType == SUBBAR_TYPE.drawing_toolbox && type != SUBBAR_TYPE.drawing_toolbox) {
            binding.pdfRenderView.setEnableDrawing(false)
            binding.rightMenuBarView.drawingMode = false
        }

        binding.rightMenuBarView.visibility = if(type==SUBBAR_TYPE.right_menu) View.VISIBLE else View.GONE
        binding.leftMenubarView.visibility = if(type==SUBBAR_TYPE.left_menu) View.VISIBLE else View.GONE
        binding.searchBarView.visibility = if(type==SUBBAR_TYPE.serach_view) View.VISIBLE else View.GONE
        binding.editPageBarView.visibility = if(type==SUBBAR_TYPE.edit_page_bar_view) View.VISIBLE else View.GONE
        binding.floatingDrawingToolbox.visibility = if(type==SUBBAR_TYPE.drawing_toolbox) View.VISIBLE else View.GONE
        if (type== SUBBAR_TYPE.drawing_toolbox){
            binding.pdfRenderView.setEnableDrawing(true)
            binding.rightMenuBarView.drawingMode = true
            binding.menuBarView.setDrawingModeBtn(true)
        }else{
            binding.pdfRenderView.setEnableDrawing(false)
            binding.rightMenuBarView.drawingMode = false
            binding.menuBarView.setDrawingModeBtn(false)
        }

        oldSubbarType = type
    }

    fun requestEnableMenuToolTop(emtt: ENABLE_MENU_TOOL_TOP){
        needEnableMenuToolTop = emtt
        if (this.view != null){
            viewModel.enableMenuToolTop = emtt
            setEnableMenuToolTop()
            settingUserPermission()
        }
    }

    private fun setEnableMenuToolTop(){
        viewModel.enableMenuToolTop?.let { emtt->
            binding.leftMenubarView.setEnableMenuToolTop(emtt)
            binding.rightMenuBarView.setEnableMenuToolTop(emtt)
            binding.menuBarView.setEnableMenuToolTop(emtt)
            binding.editPageBarView.setEnableMenuToolTop(emtt)

            if(!emtt.NETWORK_SYNC_MODE || !emtt.NETWORK_SYNC_SUB_CHAT){
                binding.layoutShowChat.visibility = View.GONE
                binding.chattingView.visibility = View.GONE
            }
        }
    }

    private fun settingUserPermission(){
        viewModel.userPermission?.let { userPermission ->
            binding.leftMenubarView.settingUserPermission(userPermission, viewModel.isReadOnly)
            binding.rightMenuBarView.settingUserPermission(userPermission, viewModel.isReadOnly)
            binding.menuBarView.settingUserPermission(userPermission, viewModel.isReadOnly)

            binding.layoutExecutor.visibility = if(!viewModel.isReadOnly && userPermission == USER_PERMISSION.inspector) View.VISIBLE else View.GONE
        }
    }

    fun addChatMessage(item: ChatItem.Message) {
        chatViewModel.addChatMessage(item)
    }

    fun setUserId(userNumber:String){
        binding.leftMenubarView.setUserId(userNumber)
        binding.pdfRenderView.setUserId(userNumber)
    }

    fun setUserName(userName:String){
        binding.leftMenubarView.setUserName(userName)
    }

    fun getOverlayManager(): OverlayManager? {
        return viewModel.overlayManager
    }

    fun updateAattachmentCamera(imgInfo: ImageUploadInfo){
        val pageTpl = viewModel.overlayManager?.getPageTpl(imgInfo.pageNo) ?: return
        val attachments = pageTpl.attachments ?: return
        for(ctrl in attachments) {
            if (ctrl.id == imgInfo.attachmentId) {
                ctrl.url = imgInfo.url
                listenerSaveDocument?.invoke()
                break
            }
        }
    }

    fun reloadOverlayFile(){
        if (viewModel.overlayJsonPath.isNullOrEmpty()) return
        val fileOverlay = File(viewModel.overlayJsonPath!!)
        if (fileOverlay.exists()) {
            val strOverlay = fileOverlay.readText(Charsets.UTF_8)
            val overlayJson = Gson().fromJson(strOverlay, OverlayInfo::class.java)
            overlayJson?.let {
                binding.pdfRenderView.overlayManager.set(it)
                viewModel.overlayManager = binding.pdfRenderView.overlayManager
                binding.pdfRenderView.reDrawing()
            }
        }
    }

    fun syncSetCameraValue(ctrlId:String, pageNum:Int, value:String){
        val pageTpl = viewModel.overlayManager?.getPageTpl(pageNum) ?: return
        val appceInfo = Gson().fromJson(value, AttachmentPPCEventInfo::class.java)
        val attachment = appceInfo.attachment

        when(appceInfo.eventType){
            ATTACHMENT_EVENT_TYPE.ADD.value -> {
                if (pageTpl.attachments==null) pageTpl.attachments = mutableListOf<Attachment>()
                var existAttachment = false
                for (am in pageTpl.attachments!!) {
                    if (am.id == attachment.id) {
                        existAttachment = true
                        listenerSaveDocument?.invoke()
                        binding.pdfRenderView.reDrawing()
                        break
                    }
                }
                if (!existAttachment) pageTpl.attachments?.add(attachment)
            }
            ATTACHMENT_EVENT_TYPE.CHANGE_LAYOUT.value -> {
                if (pageTpl.attachments==null) pageTpl.attachments = mutableListOf<Attachment>()
                for (am in pageTpl.attachments!!) {
                    if (am.id == attachment.id) {
                        am.x = attachment.x
                        am.y = attachment.y
                        am.width = attachment.width
                        am.height = attachment.height
                        listenerSaveDocument?.invoke()
                        binding.pdfRenderView.reDrawing()
                        break
                    }
                }
            }
            ATTACHMENT_EVENT_TYPE.REMOVE.value -> {
                if (pageTpl.attachments==null) pageTpl.attachments = mutableListOf<Attachment>()
                for (am in pageTpl.attachments!!) {
                    if (am.id == attachment.id) {
                        pageTpl.attachments!!.remove(am)
                        listenerSaveDocument?.invoke()
                        binding.pdfRenderView.reDrawing()
                        break
                    }
                }
            }
            ATTACHMENT_EVENT_TYPE.CHANGE_URL.value -> {
                if (pageTpl.attachments==null) pageTpl.attachments = mutableListOf<Attachment>()
                for (am in pageTpl.attachments!!) {
                    if (am.id == attachment.id) {
                        am.url = attachment.url
                        listenerSaveDocument?.invoke()
                        binding.pdfRenderView.reDrawing()

                        val publishId = viewModel.overlayManager?.getPublishId() ?: break
                        val pwplId = viewModel.overlayManager?.getPWPL_ID() ?: break
                        val imgurl = am.url ?: break
                        val overlayFilePath = viewModel.overlayJsonPath ?: break
                        //다운로드 이미지
                        val imgInfo = ReqDownloadImageInfo(
                            CHCK_SNO = publishId.toLong(),
                            PWPL_ID = pwplId,
                            ovelayFilePath = overlayFilePath,
                            pageNo = pageNum,
                            attachmentId = am.id,
                            url = imgurl
                        )
                        listenerNeedDownloadImage?.invoke(imgInfo)
                        break
                    }
                }
            }
        }
    }
}