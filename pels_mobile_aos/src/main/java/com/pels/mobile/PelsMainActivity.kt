package com.pels.mobile

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.core.view.GravityCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.drawerlayout.widget.DrawerLayout
import com.pels.mobile.frame.base.PelsBaseActivity
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.databinding.ActivityMainBinding
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.OperatingDocItem
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog
import com.pels.mobile.fragments.PelsDocTabFragment
import com.pels.mobile.fragments.menu.PelsMyDocListFragment
import com.pels.mobile.fragments.menu.PelsPdfListFragment
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.manager.DocUploadQueueManager
import com.pels.mobile.manager.PelsMainFragmentNavigator
import com.pels.mobile.manager.PelsMainFragmentRegistry.PdfListMode
import com.pels.mobile.manager.StrokeSendQueueManager
import com.pels.mobile.manager.task.PelsTaskNavigator
import com.pels.mobile.frame.model.PelsMenuType
import com.pels.mobile.frame.network.NetworkMonitor
import com.pels.mobile.frame.screen.PelsScreenOrientation
import com.pels.mobile.frame.screen.PelsScreenOrientationController
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.api.session.PelsSessionTimeoutHandler
import com.pels.mobile.databinding.ActivitySplashBinding
import com.pels.mobile.dialogs.PelsAlertDialog
import com.pels.mobile.frame.utils.ActivityState
import com.pels.mobile.frame.utils.ImeUtils
import com.pels.mobile.manager.PelsMainFragmentRegistry
import com.pels.mobile.viewmodel.PelsMainViewModel
import com.pels.mobile.viewmodel.PelsSharedViewModel
import com.pels.mobile.views.webview.CommonFragmentWebViewContainer

class PelsMainActivity : PelsBaseActivity(), PelsScreenOrientationController {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: PelsMainViewModel by viewModels()
    private val sharedViewModel: PelsSharedViewModel by viewModels()

    private var downloadDialog: androidx.appcompat.app.AlertDialog? = null

    private val TAG_DOC_VIEWER = "DOC_VIEWER_TAB"

    private lateinit var networkMonitor: NetworkMonitor

    // Activity 최초 생성 시점의 기본 방향 (ScreenOrientationController 복원용)
    private var defaultOrientation: Int = PelsScreenOrientation.PORTRAIT

    /** Fragment 전환 전담 (캐시·표시·BackStack). 용도별로 navigator 메서드만 호출 */
    private lateinit var fragmentNavigator: PelsMainFragmentNavigator

    private var isFirstResume = true

    /**
     * MainActivity는 DrawerLayout 루트에서 `fitsSystemWindows`로 시스템 바 영역을 처리한다.
     * 베이스의 systemBars 패딩 적용은 비활성화하여 기존 레이아웃 배치를 유지한다.
     */
    override fun applySystemWindowInsetsToRoot() = Unit

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel
        binding.includeHeader.lifecycleOwner = this
        binding.includeHeader.viewModel = viewModel

        ActivityState.isMainRunning = true

        networkMonitor = NetworkMonitor(this)
        networkMonitor.register()

        defaultOrientation = requestedOrientation


        DOFileManager.getInstance().init(this)
        DOFileManager.getInstance().setUserId(PelsLoginSessionStore.getLoginResponse()?.userId ?: "")
        StrokeSendQueueManager.newInstance(this)
        DocUploadQueueManager.getInstance(this)

        fragmentNavigator = PelsMainFragmentNavigator(supportFragmentManager, R.id.contentContainer)

        setupBackPressed()
        observeViewModel()
        setupDrawer()
        observeOthers()

        if (savedInstanceState == null) {
            //fragmentNavigator.showWorkInfo()
            viewModel.onMenuSelected(PelsMenuType.DOC_MYDOCS)
        }

        reloadLocalLists()

        StrokeSendQueueManager.retryAll()
        DocUploadQueueManager.retryAll()

        val fragment = supportFragmentManager.findFragmentByTag(TAG_DOC_VIEWER)
        if (fragment != null && fragment.isVisible) {
            binding.docTabContentContainer.visibility = View.VISIBLE
            viewModel.isDocViewerOpened = true
        } else {
            binding.docTabContentContainer.visibility = View.GONE
            viewModel.isDocViewerOpened = false
        }
        sharedViewModel.checkDeleteCompletedFiles()
    }

    override fun onDestroy() {
        super.onDestroy()
        networkMonitor.unregister()
        ActivityState.isMainRunning = false
    }

    override fun onActivityStart() {
        // 세션 자동 로그아웃: 옵션 켜면 포그라운드 진입 시 만료 여부 확인 후 Login으로
        val sessionHandler = PelsSessionTimeoutHandler.getInstance(this)
        if (sessionHandler.isAutoLogoutEnabled() && sessionHandler.isSessionExpired()) {
            fragmentNavigator.notifyInAppExitOrReset()
            PelsTaskNavigator.startLoginAndClearTask(this)
        }
    }

    override fun onActivityResume() {
        // 세션 자동 로그아웃: 옵션 켜면 활동 시각 갱신
        val sessionHandler = PelsSessionTimeoutHandler.getInstance(this)
        if (sessionHandler.isAutoLogoutEnabled()) {
            sessionHandler.updateLastActive()
        }
        // 헤더: 현재 시각/사용자 표기 갱신
        viewModel.refreshHeaderWorkInfo()
    }

    private fun setupDrawer() {
        binding.includeHeader.btnToggleSidebar.setOnClickListener {
            if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                ImeUtils.hideKeyboard(this)
                binding.drawerLayout.openDrawer(GravityCompat.START)
            }
        }
        binding.drawerLayout.addDrawerListener(object : DrawerLayout.DrawerListener {
            override fun onDrawerOpened(drawerView: View) {
                ImeUtils.hideKeyboard(this@PelsMainActivity)
            }

            override fun onDrawerClosed(drawerView: View) {}
            override fun onDrawerSlide(drawerView: View, slideOffset: Float) {}
            override fun onDrawerStateChanged(newState: Int) {}
        })
    }

    override fun onResume() {
        super.onResume()
        if(isFirstResume) {
            isFirstResume = false
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }
    }

    // ScreenOrientationController 구현부
    override fun lockOrientation(orientation: Int) {
        requestedOrientation = orientation
    }

    override fun restoreDefaultOrientation() {
        requestedOrientation = defaultOrientation
    }

    private fun observeViewModel() {
        viewModel.errorMessage.observe( this) { errorMessage ->
            errorMessage?.let {
                //Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
//                android.app.AlertDialog.Builder(this)
//                    .setTitle("에러")
//                    .setMessage(it)
//                    .setPositiveButton("확인", null)
//                    .show()

                PelsAlertDialog(this,
                    "에러가 발생했습니다.",
                    it){

                }.show()
            }
        }
        viewModel.navigateToMenu.observe(this) { menuType ->
            ImeUtils.hideKeyboard(this)
            when (menuType) {
                // 모든 메뉴는 메뉴 타입별 Fragment (예>> CommonFragmentWebViewContainer 인스턴스)를 통해 표시
                else -> fragmentNavigator.showMenu(menuType)
            }
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            if(sharedViewModel.checkDeleteCompletedFiles()) {
                reloadLocalLists()
            }
        }
        viewModel.showWorkInfoDialog.observe(this) { show ->
            if (show) {
                ImeUtils.hideKeyboard(this)
                fragmentNavigator.showWorkInfo()
                viewModel.onWorkInfoDialogDismissed()
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            }
        }
        viewModel.eventOpenMyDocs.observe(this) { show ->
            if (show) {
                fragmentNavigator.showMenu(menuType = PelsMenuType.DOC_MYDOCS)
                viewModel.onMenuSelected(PelsMenuType.DOC_MYDOCS)
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            }
        }

        viewModel.isDownloading.observe(this) { downloading ->
            if (downloading) showDownloadDialog()
            else hideDownloadDialog()
        }

        viewModel.changeOverlayFile.observe(this) { pdfInfo ->
            val fragment = supportFragmentManager.findFragmentByTag(TAG_DOC_VIEWER) ?: return@observe
            if (fragment is PelsDocTabFragment) {
                if (pdfInfo.CHCK_SNO != null && !pdfInfo.PWPL_ID.isNullOrEmpty())
                    fragment.reloadOverlayFile(pdfInfo.CHCK_SNO, pdfInfo.PWPL_ID)
            }
        }

        viewModel.eventLogout.observe(this) {
            val intent = Intent(this, PelsLoginActivity::class.java)
            startActivity(intent)
            finish()
        }

        sharedViewModel.eventDeleteDocument.observe(this){ listDocInfo->
            if (listDocInfo.isNullOrEmpty()){
                reloadLocalLists()
                return@observe
            }
            val fragment = supportFragmentManager.findFragmentByTag(TAG_DOC_VIEWER) ?: return@observe
            if (fragment is PelsDocTabFragment) {
                //열린 문서 닫기
                fragment.removeTabByListDoumentInfo(listDocInfo)
            }
            reloadLocalLists()
        }

        sharedViewModel.eventOpenDocument.observe(this){ docInfo ->
            if (docInfo == null) return@observe
            sharedViewModel.eventOpenDocument.value = null
            onOpenDocument(docInfo)
        }

        sharedViewModel.eventOpenDocumentes.observe(this) { listDoc ->
            if (listDoc == null) return@observe
            sharedViewModel.eventOpenDocumentes.value = null
            listDoc.forEach { doc ->
                onOpenDocument(doc)
            }
        }

        sharedViewModel.eventRequestUpdatedDocument.observe(this){ listDocInfo->
            if (listDocInfo.isNullOrEmpty()) return@observe
            sharedViewModel.eventRequestUpdatedDocument.value = null
            val fragment = supportFragmentManager.findFragmentByTag(TAG_DOC_VIEWER)

            if (fragment!=null && fragment is PelsDocTabFragment) {
                //열린 문서 닫기
                fragment.removeTabByListDoumentInfo(listDocInfo)
            }

            binding.layoutLoading.visibility = View.VISIBLE


            //열린문서 리스트 업데이트
            listDocInfo.forEach { upDoc ->
                viewModel.listDocDownImages.clear()
                viewModel.updateDocument(upDoc)
                viewModel.downloadImages()
            }


            reloadLocalLists()

            PelsPdfListFragment.getInstance(PdfListMode.PENDING).reloadList()
            PelsPdfListFragment.getInstance(PdfListMode.PROGRESS).reloadList()
            PelsPdfListFragment.getInstance(PdfListMode.COMPLETE).reloadList()

            binding.layoutLoading.visibility = View.GONE

//            AlertDialog.Builder(this)
//                .setTitle("알림")
//                .setMessage("업데이트 완료")
//                .setPositiveButton("확인", null)
//                .show()

            PelsAlertDialog(this,
                "업데이트가 완료됬습니다.",
                ""){

            }.show()


        }

        sharedViewModel.eventChangeLists.observe(this){
            val totalCount = sharedViewModel.downloadList.size
            val pendingCount = sharedViewModel.pendingList.size
            val progressCount = sharedViewModel.progressList.size
            val completedCount = sharedViewModel.completeList.size
            setCountMenuMyDocs(totalCount, pendingCount, progressCount, completedCount)
        }
    }

    private fun observeOthers(){
        DocUploadQueueManager.chageUpdateQueueStatus.observe(this) { udqs ->
            sharedViewModel.updateQueueStatusEvent.value = udqs
        }

        DocUploadQueueManager.getInstance(this).eventSuccessDocStatusCompleted.observe(this){ pdfInfo->
///***        기존완료 상태 변경되면 바로 지우는 것   ***//
//            val dd = sharedViewModel.findDocument(pdfInfo.CHCK_SNO, pdfInfo.PWPL_ID) ?: return@observe
//            val listDocInfo = listOf(dd)
//            if (listDocInfo.isEmpty()) return@observe
//            listDocInfo.forEach { (docInfo, docSession) ->
//                docInfo.CHCK_SNO.let { chckSno ->
//                    DOFileManager.getInstance().deleteDocument(chckSno, docInfo.PWPL_ID?:"")
//                }
//            }
//            sharedViewModel.eventDeleteDocument.value = listDocInfo
            /** 새로 추가 완료 일시 기입 후 3일이 지나면 파일 삭제 **/
            if(!sharedViewModel.checkDeleteCompletedFiles()) {
                reloadLocalLists()
            }
        }

        PelsMyDocListFragment.listenerDownloadedDocument = {
            reloadLocalLists()
        }

        CommonFragmentWebViewContainer.listenerDownloadedDocument = {
            reloadLocalLists()
        }
    }

    private fun onOpenDocument(dd: DownloadedDocumentInfo?) {
        if (dd == null) return
        binding.layoutLoading.visibility = View.VISIBLE
        binding.root.post {
            showDocTabFragment(dd)
        }
    }

    private fun showDocTabFragment(dd: DownloadedDocumentInfo) {
        //drawerLayout 잠금
        binding.drawerLayout.setDrawerLockMode(
            DrawerLayout.LOCK_MODE_LOCKED_CLOSED
        )

        val fm = supportFragmentManager
        var fragment = fm.findFragmentByTag(TAG_DOC_VIEWER)
        if (fragment == null) {
            fragment = PelsDocTabFragment()
            fm.beginTransaction()
                .add(R.id.docTabContentContainer, fragment, TAG_DOC_VIEWER)
                .commit()
        } else {
            fm.beginTransaction()
                .show(fragment)
                .commit()
        }

        fm.executePendingTransactions()

        if (fragment is PelsDocTabFragment){
            try {
                viewModel.isDocViewerOpened = true
                binding.docTabContentContainer.visibility = View.VISIBLE
                fragment.apply {
                    openDocument(dd)
                    listenerClose = {
                        hideDocTabFragment()
                    }

                    listenerOpenedDocument = {
                        binding.layoutLoading.visibility = View.GONE
                    }

                    listenerChangeDocumentStatus = {
                        reloadLocalLists()
                    }

                    listenerNeedDownloadImage = { imgInfo->
                        viewModel.addDownloadImage(imgInfo)
                    }
                }

            }catch (e: Exception){
//                AlertDialog.Builder(this)
//                    .setTitle("알림")
//                    .setMessage("${e.message}")
//                    .setPositiveButton("확인", null)
//                    .show()

                PelsAlertDialog(this,
                    "알림",
                    "${e.message}"){

                }.show()
            }
        }
    }

    fun hideDocTabFragment() {
        val fragment = supportFragmentManager.findFragmentByTag(TAG_DOC_VIEWER)

        fragment?.let {
            supportFragmentManager.beginTransaction()
                .hide(it)
                .commit()
        }

        binding.docTabContentContainer.visibility = View.GONE
        binding.layoutLoading.visibility = View.GONE
        viewModel.isDocViewerOpened = false

        //drawerLayout 잠금
        binding.drawerLayout.setDrawerLockMode(
            DrawerLayout.LOCK_MODE_UNLOCKED
        )
    }

    private fun reloadLocalLists(){
        sharedViewModel.loadDownloadList()

        val totalCount = sharedViewModel.downloadList.size
        val pendingCount = sharedViewModel.pendingList.size
        val progressCount = sharedViewModel.progressList.size
        val completedCount = sharedViewModel.completeList.size
        setCountMenuMyDocs(totalCount, pendingCount, progressCount, completedCount)
    }

    /** 운영절차서 리스트 → 상세(첨부 PDF). Fragment 등 외부에서 호출용 */
    fun showOperatingDocDetail(docItem: OperatingDocItem) {
        ImeUtils.hideKeyboard(this)
        fragmentNavigator.showOperatingDocDetail(docItem)
    }

    private fun setupBackPressed() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "MainActivity.handleOnBackPressed: invoked")

                val curWebview = PelsMainFragmentRegistry.currentWebViewContainer
                val isDocSearchWebViewMenu =
                    viewModel.currentMenu.value == PelsMenuType.SAP_SEARCH ||
                        viewModel.currentMenu.value == PelsMenuType.DOC_ETC_FILE_LIST

                if (isDocSearchWebViewMenu && curWebview?.handlePhysicalBack() == true) {
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "MainActivity.handleOnBackPressed: consumed by WebView nav"
                    )
                    return
                } else if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "MainActivity.handleOnBackPressed: close drawer"
                    )
                    ImeUtils.hideKeyboard(this@PelsMainActivity)
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                } else if (fragmentNavigator.canPopBackStack()) {
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "MainActivity.handleOnBackPressed: popBackStack"
                    )
                    ImeUtils.hideKeyboard(this@PelsMainActivity)
                    fragmentNavigator.popBackStack()
                } else if (binding.docTabContentContainer.isVisible) {
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "MainActivity.handleOnBackPressed: DocTabFragment BackStack"
                    )
                    showDocBackDialog()
                } else {
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "MainActivity.handleOnBackPressed: showExitDialog"
                    )
                    showExitDialog()
                }
            }
        })
    }

    private fun showDocBackDialog() {
        PelsAppAlertDialog.showConfirm(
            context = this,
            titleRes = R.string.app_alert_title,
            messageRes = R.string.app_alert_message_back_doctabfragment,
            onPositive = {
                hideDocTabFragment()
            },
            onNegative = {}
        )
    }

    private fun showExitDialog() {
        PelsAppAlertDialog.showConfirm(
            context = this,
            titleRes = R.string.app_exit_title,
            messageRes = R.string.app_exit_message,
            onPositive = {
                fragmentNavigator.notifyAppExitConfirmed()
                finish()
            },
            onNegative = {}
        )
    }

    private fun setCountMenuMyDocs(totalCount: Int, pendingCount: Int, progressCount: Int, completedCount: Int){
        //binding.drawerMenu.tvMyDocsBoxMenu.text = getString(R.string.category_my_docs_box)+" (${totalCount})"
        //binding.drawerMenu.tvMyDocsMenuPending.text = "- "+getString(R.string.menu_pending)+" (${pendingCount})"
        //binding.drawerMenu.tvMyDocsMenuProgress.text = "- "+getString(R.string.menu_in_progress)+" (${progressCount})"
        //binding.drawerMenu.tvMyDocsMenuComplated.text = "- "+getString(R.string.menu_completed)+" (${completedCount})"

        viewModel.menuCount_total.value = "${totalCount}"
        viewModel.menuCount_pending.value = "${pendingCount}"
        viewModel.menuCount_in_progress.value = "${progressCount}"
        viewModel.menuCount_completed.value = "${completedCount}"
    }

    private fun showDownloadDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_download, null)
        val progressBar = view.findViewById<ProgressBar>(R.id.progressBar)
        val tvPercent = view.findViewById<TextView>(R.id.tvPercent)

        downloadDialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(view)
            .setCancelable(false) // ❗ 다운로드 중 터치 방지
            .create()

        viewModel.downloadProgress.observe(this) { progress ->
            progressBar.progress = progress
            tvPercent.text = "$progress%"
        }

        downloadDialog?.show()
    }

    private fun hideDownloadDialog() {
        downloadDialog?.dismiss()
        downloadDialog = null
    }
}
