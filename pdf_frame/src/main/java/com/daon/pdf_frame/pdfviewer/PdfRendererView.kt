package com.daon.pdf_frame.pdfviewer

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.content.res.TypedArray
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.Parcelable
import android.util.AttributeSet
import android.util.Log
import android.util.Size
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleCoroutineScope
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.NO_POSITION
import com.daon.pdf_frame.R
import com.daon.pdf_frame.common.DO_EditableCameraBox
import com.daon.pdf_frame.common.RadioGroup
import com.daon.pdf_frame.common.RadioGroupInfo
import com.daon.pdf_frame.data.ATTACHMENT_EVENT_TYPE
import com.daon.pdf_frame.data.Attachment
import com.daon.pdf_frame.data.AttachmentPPCEventInfo
import com.daon.pdf_frame.data.Component
import com.daon.pdf_frame.data.ConstraintsInPage
import com.daon.pdf_frame.data.ConstraintsManager
import com.daon.pdf_frame.data.ControllInfo
import com.daon.pdf_frame.data.CtrlInfo
import com.daon.pdf_frame.data.CtrlLog
import com.daon.pdf_frame.data.DOAttachmentType
import com.daon.pdf_frame.data.DOCUMENT_MODE
import com.daon.pdf_frame.data.DOControlType
import com.daon.pdf_frame.data.DialogInComponent
import com.daon.pdf_frame.data.DocInfo
import com.daon.pdf_frame.data.DrawingSettings
import com.daon.pdf_frame.data.GroupDialogProvider
import com.daon.pdf_frame.data.OverlayManager
import com.daon.pdf_frame.data.PagePPCEventInfo
import com.daon.pdf_frame.data.PageTpl
import com.daon.pdf_frame.data.QRDialogInComponent
import com.daon.pdf_frame.data.QRDialogProvider
import com.daon.pdf_frame.data.SearchLineInfo
import com.daon.pdf_frame.data.TreeItem
import com.daon.pdf_frame.data.USER_PERMISSION
import com.daon.pdf_frame.dialog.DialogComponentPopup
import com.daon.pdf_frame.dialog.DialogInPdfPage
import com.daon.pdf_frame.pdfviewer.PdfViewAdapter.PdfPageViewHolder
import com.daon.pdf_frame.pdfviewer.util.CacheManager
import com.daon.pdf_frame.pdfviewer.util.CacheStrategy
import com.daon.pdf_frame.pdfviewer.util.PdfPageRotationLoader
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.annotations.TestOnly
import java.io.File

/**
 * Created by Rajat on 11,July 2020
 */

class PdfRendererView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), LifecycleObserver {

    private lateinit var viewModelStoreOwner: ViewModelStoreOwner
    private lateinit var lifecycleOwner: LifecycleOwner

    private val QR_DIALOG_TAG = "QRDialogGroupInPdfPage"


    private lateinit var userPermission: USER_PERMISSION

    var editMode: Boolean = false
        private set

    companion object {
        private const val LOG_TAG = "PdfRendererCore"

        fun getFileDescriptor(file: File): ParcelFileDescriptor {
            val safeFile = File(sanitizeFilePath(file.path))
            return ParcelFileDescriptor.open(safeFile, ParcelFileDescriptor.MODE_READ_ONLY)
        }

        private fun sanitizeFilePath(filePath: String): String {
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val path = java.nio.file.Paths.get(filePath)
                    if (java.nio.file.Files.exists(path)) filePath else ""
                } else filePath
            } catch (e: Exception) {
                ""
            }
        }
    }

    // region Core rendering
    private lateinit var pdfRendererCore: PdfRendererCore
    private lateinit var pdfViewAdapter: PdfViewAdapter
    var pdfRendererCoreInitialised = false
        private set
    private var cacheStrategy: CacheStrategy = CacheStrategy.MAXIMIZE_PERFORMANCE
    // endregion

    // region UI
    lateinit var recyclerView: PinchZoomRecyclerView2
    private lateinit var tvPageNo: TextView
    private var divider: Drawable? = null
    private var pageMargin: Rect = Rect(0, 0, 0, 0)
    // endregion

    private var userId: String = "userId"

    val overlayManager = OverlayManager()
    val constraintsManager = ConstraintsManager()

    // region State
    private var positionToUseForState: Int = NO_POSITION
    private var restoredScrollPosition: Int = NO_POSITION
    private var lastDy: Int = 0
    private var pendingJumpPage: Int? = null
    // endregion

    // region Flags
    private var showDivider = true
    private var isZoomEnabled = true
    private var enableLoadingForPages = false
    private var disableScreenshots = false
    // endregion

    // region Lifecycle + Async
    private var postInitializationAction: (() -> Unit)? = null
    private var viewJob = SupervisorJob()
    private val viewScope = CoroutineScope(viewJob + Dispatchers.IO)
    // endregion

    val drawingSettings = DrawingSettings()

    var zoomListener: ZoomListener? = null
    var statusListener: StatusCallBack? = null

    private var sizeView = Size(0, 0)

    val ppcEvent = MutableSharedFlow<CtrlLog>(
        extraBufferCapacity = 64
    )

    //region Public APIs
    fun isZoomedIn(): Boolean = this::recyclerView.isInitialized && recyclerView.isZoomedIn()
    fun getZoomScale(): Float =
        if (this::recyclerView.isInitialized) recyclerView.getZoomScale() else 1f

    var listenerRequestCameraOpen: ((DO_EditableCameraBox) -> Unit)? = null
    var listenerRequestGalleryOpen: ((DO_EditableCameraBox) -> Unit)? = null
    var listenerSetNACircleSlash: ((List<TreeItem>) -> Unit)? = null
    var listenerMovetoPage: ((Int) -> Unit)? = null

    // 🔹 뷰 레벨에서도 기억해 둔다(어댑터 생성 전/후 모두 커버)
//    private var overlayProvider: ((Int) -> OverlayPageData<Any?>?)? = null
//    private var overlayRenderer: OverlayRenderer<Any?>? = null

    val totalPageCount: Int
        get() {
            if (overlayManager.isInitialized) {
                return overlayManager.getPageCount()
            }
            return pdfRendererCore.pageCount() //기존 pdf 페이지 수
        }

    val eventInitedRenderCore = MutableLiveData<Unit>()
    val eventGotoSearchResultIndex = MutableLiveData<Int>()

    /**
     * Clears the cache directory of the application.
     * @param context The application context.
     */
    suspend fun PdfRendererView.clearCache(context: Context) {
        CacheManager.clearCacheDir(context)
    }
    //endregion

    init {
        getAttrs(attrs, defStyleAttr)
    }

    fun bindViewModel(owner: ViewModelStoreOwner, lifecycleOwner: LifecycleOwner) {
        viewModelStoreOwner = owner
        this.lifecycleOwner = lifecycleOwner

        // Inflate layout first — ensures RecyclerView references are valid
        val v = LayoutInflater.from(context).inflate(R.layout.pdf_rendererview, this, false)
        addView(v)

        // Now that layout is added, find RecyclerView and other views
        recyclerView = findViewById(R.id.recyclerView)
        tvPageNo = findViewById(R.id.pageNumber)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (sizeView.width != w) {
            sizeView = Size(w, h)
            Log.d("WORD", "onSizeChanged() w=$w, h=$h")
        }
    }

    /**
     * Initializes the PDF view with a remote URL. Downloads and renders the PDF.
     *
     * @param url The URL of the PDF file.
     * @param headers Optional HTTP headers.
     * @param lifecycleCoroutineScope Scope for managing coroutines.
     * @param lifecycle Lifecycle to observe for cleanup.
     * @param cacheStrategy Cache strategy to apply.
     */
    fun initWithUrl(
        url: String,
        headers: HeaderData = HeaderData(),
        lifecycleCoroutineScope: LifecycleCoroutineScope,
        lifecycle: Lifecycle,
        userPermission: USER_PERMISSION = USER_PERMISSION.viewer,
        cacheStrategy: CacheStrategy = CacheStrategy.MAXIMIZE_PERFORMANCE,
        isReadOnly: Boolean = false
    ) {
        lifecycle.addObserver(this) // Register as LifecycleObserver
        this.cacheStrategy = cacheStrategy
        PdfDownloader(
            lifecycleCoroutineScope,
            headers,
            url,
            cacheStrategy,
            PdfDownloadCallback(
                context,
                onStart = { statusListener?.onPdfLoadStart() },
                onProgress = { progress, current, total ->
                    statusListener?.onPdfLoadProgress(progress, current, total)
                },
                onSuccess = {
                    try {
                        initWithFile(it, userPermission, isReadOnly, cacheStrategy)
                        statusListener?.onPdfLoadSuccess(it.absolutePath)
                    } catch (e: Exception) {
                        statusListener?.onError(e)
                    }
                },
                onError = { statusListener?.onError(it) }
            )).start()
    }

    /**
     * Initializes the PDF view with a local [File].
     *
     * @param file The PDF file to render.
     * @param cacheStrategy Cache strategy to apply.
     */
    fun initWithFile(
        file: File,
        userPermission: USER_PERMISSION = USER_PERMISSION.viewer,
        isReadOnly: Boolean = false,
        cacheStrategy: CacheStrategy = CacheStrategy.MAXIMIZE_PERFORMANCE
    ) {
        this.cacheStrategy = cacheStrategy
        val cacheIdentifier = file.name
        this.userPermission = userPermission

        // Notify loading started
        statusListener?.onPdfRenderStart()
        viewScope.launch {
            try {
                val pageRotations = PdfPageRotationLoader.loadFromFile(context, file)
                val fileDescriptor =
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer =
                    PdfRendererCore.create(fileDescriptor, pageRotations)
                withContext(Dispatchers.Main) {
                    initializeRenderer(renderer)
                    statusListener?.onPdfLoadSuccess(file.absolutePath)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    statusListener?.onError(e)
                }
            }
        }
    }

    /**
     * Initializes the PDF view with a content [Uri]. Useful for opening from storage provider.
     * 저장소에 저장된 File 을 열때 PDFBox 를 통해 각 PDF 장 180 도 로 뒤집혔는지 확인후 인지된 사항을 가지고
     * PdfRenderCore 에서 보정 처리한다.applyPageOrientationFix
     *
     * @param uri The Uri to the PDF file.
     */
    fun initWithUri(
        uri: Uri,
        userPermission: USER_PERMISSION = USER_PERMISSION.viewer,
        isReadOnly: Boolean = false
    ) {
        val cacheIdentifier = uri.toString().hashCode().toString()
        this.userPermission = userPermission

        statusListener?.onPdfRenderStart()

        viewScope.launch {
            try {
                val pageRotations = PdfPageRotationLoader.loadFromUri(context, uri)
                val fileDescriptor =
                    context.contentResolver.openFileDescriptor(uri, "r") ?: return@launch
                val renderer =
                    PdfRendererCore.create(fileDescriptor, pageRotations)
                withContext(Dispatchers.Main) {
                    initializeRenderer(renderer)
                    statusListener?.onPdfLoadSuccess("uri:$uri")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    statusListener?.onError(e)
                }
            }
        }
    }

    private suspend fun initializeRenderer(renderer: PdfRendererCore) {
        clearCache(context)
        // If re-initializing, clear old views & adapter
        if (pdfRendererCoreInitialised) {
            viewJob.cancel()
            removeAllViews()
            if (this::recyclerView.isInitialized) {
                recyclerView.adapter = null
            }
        }

        //PdfRendererCore.enableDebugMetrics = true
        pdfRendererCore = renderer
        pdfRendererCoreInitialised = true

        tvPageNo.visibility = View.GONE

        // Now it's safe to create the adapter and assign it
        pdfViewAdapter = PdfViewAdapter(
            context,
            viewModelStoreOwner,
            lifecycleOwner,
            pdfRendererCore,
            pageMargin,
            enableLoadingForPages,
            userId,
            userPermission,
            overlayManager,
            constraintsManager,
            drawingSettings,
            listenerRequestCameraOpen,
            listenerRequestGalleryOpen,
            listenerSetNACircleSlash,
            listenerMovetoPage,
            renderWidthProvider = { recyclerView.width }
        )

        recyclerView.apply {
            adapter = pdfViewAdapter
            itemAnimator = DefaultItemAnimator()
            if (showDivider) {
                DividerItemDecoration(context, DividerItemDecoration.VERTICAL).apply {
                    divider?.let { setDrawable(it) }
                }.let { addItemDecoration(it) }
            }
            setZoomEnabled(isZoomEnabled)
        }

        recyclerView.addOnScrollListener(
            PdfPageScrollListener(
                pageNoTextView = tvPageNo,
                totalPageCount = { totalPageCount },
                updatePage = { updatePageNumberDisplay(it) },
                schedulePrefetch = { page ->
                    pdfRendererCore.schedulePrefetch(
                        page,
                        recyclerView.width,
                        recyclerView.height,
                        0
                    )
                }
            )
        )

        recyclerView.postDelayed({
            if (restoredScrollPosition != NO_POSITION) {
                recyclerView.scrollToPosition(restoredScrollPosition)
                restoredScrollPosition = NO_POSITION  // Reset after applying
            }
        }, 500) // Adjust delay as needed

        recyclerView.setOnZoomChangeListener { isZoomedIn, scale ->
            zoomListener?.onZoomChanged(isZoomedIn, scale)
        }

        recyclerView.post {
            postInitializationAction?.invoke()
            statusListener?.onPdfRenderSuccess()
            postInitializationAction = null
        }

        pendingJumpPage?.let { page ->
            jumpToPage(page)
            pendingJumpPage = null
        }

        // Start preloading cache into memory immediately after setting up adapter and RecyclerView
        //preloadCacheIntoMemory()
        eventInitedRenderCore.postValue(Unit)

        pdfViewAdapter.ppcEvent = ppcEvent

        listenerSetNACircleSlash = { list ->
            setNACircleSlashInOverlayManager(list)
        }
    }

    private fun setNACircleSlashInOverlayManager(list: List<TreeItem>?) {
        list?.let { treeItems ->
            treeItems.forEach { treeItem ->
                val (resultPageNo, resultItem) = overlayManager.findCtrl(treeItem.id)
                resultItem?.let { item ->
                    if (item.type == "circleslash") {
                        item.value = "na"
                        val pageTpl = overlayManager.getPageTpl(resultPageNo)
                        ppcEvent.tryEmit(
                            CtrlLog(
                                DocInfo(
                                    overlayManager.getOrNull()?.doc?.id ?: "",
                                    overlayManager.getOrNull()?.doc?.publishId ?: "",
                                    resultPageNo,
                                    pageTpl?.addPageSeq ?: 0,
                                    pageTpl?.pdfPageNo ?: 0,
                                    overlayManager.getOrNull()?.pwplId ?: ""
                                ),
                                CtrlInfo(
                                    item.id,
                                    item.type
                                ),
                                userId,
                                null,
                                null,
                                "na"
                            )
                        )
                    }
                }
                setNACircleSlashInOverlayManager(treeItem.children)
            }
        }
    }

    fun loadAssetTemplate(assetName: String) {
        val json = resources.getAssets().open(assetName).bufferedReader().use { it.readText() }
        overlayManager.loadFromJson(json)
    }

    fun loadAssetConstraints(assetName: String) {
        val json = resources.getAssets().open(assetName).bufferedReader().use { it.readText() }
        constraintsManager.loadFromJson(json)
    }


    /**
     * Scrolls the RecyclerView to the specified PDF page.
     *
     * @param pageNumber The page number to scroll to (0-based).
     * @param smoothScroll Whether to use smooth scrolling.
     * @param delayMillis Optional delay before scrolling (default 150ms).
     */
    fun jumpToPage(pageNumber: Int, smoothScroll: Boolean = true, delayMillis: Long = 150L) {
        if (pageNumber !in 0 until totalPageCount) return
        if (!::recyclerView.isInitialized) {
            pendingJumpPage = pageNumber
            return
        }

        recyclerView.postDelayed({
            val layoutManager =
                recyclerView.layoutManager as? LinearLayoutManager ?: return@postDelayed
            val adapter = recyclerView.adapter ?: return@postDelayed
            if (adapter.itemCount == 0) return@postDelayed

            if (smoothScroll) {
                layoutManager.smoothScrollToPosition(recyclerView, RecyclerView.State(), pageNumber)
            } else {
                layoutManager.scrollToPositionWithOffset(pageNumber, 0)
            }

            recyclerView.post {
                forceUpdatePageNumber()
            }
        }, delayMillis)
    }

    private fun forceUpdatePageNumber() {
        val layoutManager = recyclerView.layoutManager as LinearLayoutManager
        val firstVisiblePosition = layoutManager.findFirstVisibleItemPosition()
        val firstCompletelyVisiblePosition = layoutManager.findFirstCompletelyVisibleItemPosition()
        val lastVisiblePosition = layoutManager.findLastVisibleItemPosition()
        val lastCompletelyVisiblePosition = layoutManager.findLastCompletelyVisibleItemPosition()
        val positionToUse = lastCompletelyVisiblePosition.takeIf { it != NO_POSITION }
            ?: lastVisiblePosition.takeIf { it != NO_POSITION }
            ?: firstCompletelyVisiblePosition.takeIf { it != NO_POSITION }
            ?: firstVisiblePosition
        positionToUseForState = positionToUse
        updatePageNumberDisplay(positionToUse)
    }

    private fun updatePageNumberDisplay(position: Int) {
        if (position != NO_POSITION) {
            tvPageNo.text =
                context.getString(R.string.pdfView_page_no, position + 1, totalPageCount)
            //pageNo.visibility = VISIBLE
            if (position == 0) {
                tvPageNo.postDelayed({ tvPageNo.visibility = GONE }, 3000)
            }
            statusListener?.onPageChanged(position + 1, totalPageCount)
        }
    }

    private fun getAttrs(attrs: AttributeSet?, defStyle: Int) {
        val typedArray =
            context.obtainStyledAttributes(attrs, R.styleable.PdfRendererView, defStyle, 0)
        setTypeArray(typedArray)
    }

    private fun setTypeArray(typedArray: TypedArray) {
        showDivider = typedArray.getBoolean(R.styleable.PdfRendererView_pdfView_showDivider, true)
        divider = typedArray.getDrawable(R.styleable.PdfRendererView_pdfView_divider)
        enableLoadingForPages =
            typedArray.getBoolean(R.styleable.PdfRendererView_pdfView_enableLoadingForPages, false)
        disableScreenshots =
            typedArray.getBoolean(R.styleable.PdfRendererView_pdfView_disableScreenshots, false)
        isZoomEnabled = typedArray.getBoolean(R.styleable.PdfRendererView_pdfView_enableZoom, true)

        // Fetch all margin values efficiently
        val marginDim =
            typedArray.getDimensionPixelSize(R.styleable.PdfRendererView_pdfView_page_margin, 0)
        pageMargin.set(
            typedArray.getDimensionPixelSize(
                R.styleable.PdfRendererView_pdfView_page_marginLeft,
                marginDim
            ),
            typedArray.getDimensionPixelSize(
                R.styleable.PdfRendererView_pdfView_page_marginTop,
                marginDim
            ),
            typedArray.getDimensionPixelSize(
                R.styleable.PdfRendererView_pdfView_page_marginRight,
                marginDim
            ),
            typedArray.getDimensionPixelSize(
                R.styleable.PdfRendererView_pdfView_page_marginBottom,
                marginDim
            )
        )

        applyScreenshotSecurity()
        typedArray.recycle()
    }

    private fun applyScreenshotSecurity() {
        if (disableScreenshots) {
            // Disables taking screenshots and screen recording
            (context as? Activity)?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    /**
     * Closes the current PDF rendering session and frees associated resources.
     */
//    fun closePdfRender() {
//        if (pdfRendererCoreInitialised) {
//            pdfRendererCore.clear()
//            pdfRendererCoreInitialised = false
//        }
//    }

    fun release() {
        if (::recyclerView.isInitialized) {
            recyclerView.adapter = null
        }

        if (::pdfViewAdapter.isInitialized) {
            pdfViewAdapter.release()
        }

        if (pdfRendererCoreInitialised) {
            pdfRendererCore.destroy()
            pdfRendererCoreInitialised = false
        }

        viewScope.cancel()
    }

//    private suspend fun getBitmapByPage(page: Int): Bitmap? {
//        return pdfRendererCore.
//    }

    private fun getBitmapByPage(page: Int, callback: (Bitmap?) -> Unit) {
        val reqWidth = recyclerView.width
        pdfRendererCore.requestBitmap(page, reqWidth, callback)
    }

    /**
     * Returns all the pages that have been rendered and are cached.
     *
     * @return List of Bitmap pages.
     */
//    suspend fun getLoadedBitmaps(): List<Bitmap> {
//        return (0 until totalPageCount).mapNotNull { page ->
//            getBitmapByPage(page)
//        }
//    }

    /**
     * Enables or disables zoom functionality on the PDF pages.
     *
     * @param zoomEnabled true to enable zoom, false to disable.
     */
    fun setZoomEnabled(zoomEnabled: Boolean) {
        isZoomEnabled = zoomEnabled
    }

    @TestOnly
    fun getZoomEnabled(): Boolean {
        return isZoomEnabled
    }

//    private fun preloadCacheIntoMemory() {
//        viewScope.launch {
//            pdfRendererCore.let { renderer ->
//                (0 until renderer.pageCount()).forEach { pageNo ->
//                    renderer.getBitmapFromCache(pageNo)
//                }
//            }
//        }
//    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        // Clear adapter to release ViewHolders
        if (this::recyclerView.isInitialized) {
            recyclerView.adapter = null
        }
        //closePdfRender()
    }

    override fun onSaveInstanceState(): Parcelable {
        val superState = super.onSaveInstanceState()
        val savedState = Bundle()
        savedState.putParcelable("superState", superState)
        if (this::recyclerView.isInitialized) {
            savedState.putInt("scrollPosition", positionToUseForState)
        }
        return savedState
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        var savedState = state
        if (savedState is Bundle) {
            val superState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                savedState.getParcelable("superState", Parcelable::class.java)
            } else {
                savedState.getParcelable("superState")
            }
            super.onRestoreInstanceState(superState)
            restoredScrollPosition = savedState.getInt("scrollPosition", positionToUseForState)
        } else {
            super.onRestoreInstanceState(savedState)
        }
    }

    /**
     * Returns the current scroll direction of the view.
     *
     * @return 1 = scrolling down, -1 = up, 0 = idle.
     */
    fun getScrollDirection(): Int = when {
        lastDy > 0 -> 1   // down/forward
        lastDy < 0 -> -1  // up/backward
        else -> 0         // idle
    }

    // region Interfaces
    interface StatusCallBack {
        fun onPdfLoadStart() {}
        fun onPdfLoadProgress(progress: Int, downloadedBytes: Long, totalBytes: Long?) {}
        fun onPdfLoadSuccess(absolutePath: String) {}
        fun onError(error: Throwable) {}
        fun onPageChanged(currentPage: Int, totalPage: Int) {}
        fun onPdfRenderStart() {}
        fun onPdfRenderSuccess() {}
    }

    interface ZoomListener {
        fun onZoomChanged(isZoomedIn: Boolean, scale: Float)
    }

    fun setEnableDrawing(isEnabled: Boolean) {
        //recyclerView.snapToNearestPage()
        recyclerView.drawingMode = isEnabled
        recyclerView.setScrollEnabled(!isEnabled)
        drawingSettings.enableDrawing.postValue(isEnabled)
    }

    fun clearDrawing() {
        pdfViewAdapter.clearDrawing()
    }

    fun reDrawing() {
        lifecycleOwner.lifecycleScope.launch {
            while (true) {
                if (!::pdfViewAdapter.isInitialized) {
                    delay(500)
                } else {
                    pdfViewAdapter.reDrawing()
                    break
                }
            }
        }
    }


//    suspend fun getBitmapFromPdfPage(pageNo:Int):Bitmap? {
//        if(!pdfRendererCore.getIsRenderOpen()) return null
//        Log.d("test","getBitmapFromPdfPage()")
//        return pdfRendererCore.getBitmapFromCache(pageNo)
//    }

    override fun onConfigurationChanged(newConfig: Configuration?) {
        super.onConfigurationChanged(newConfig)
        if (!::pdfViewAdapter.isInitialized) return
        pdfViewAdapter.notifyDataSetChanged()
    }

    fun setListSearchResult(listSearchResult: List<SearchLineInfo>): Int {
        if (!::pdfViewAdapter.isInitialized) return 0
        pdfViewAdapter.setSearchResult(listSearchResult)
        return gotoNearstSearchResult(listSearchResult)
    }

    fun gotoNearstSearchResult(listSearchResult: List<SearchLineInfo>): Int {
        if (listSearchResult.isNotEmpty()) {
            val curpageIndex = recyclerView.getCurrentPageIndex()
            var nearestIndex = -1
            var minDistance = Int.MAX_VALUE

            for ((index, result) in listSearchResult.withIndex()) {
                val distance = kotlin.math.abs(result.page - index)
                if (distance < minDistance) {
                    minDistance = distance
                    nearestIndex = index
                }
            }

            gotoSearchResult(nearestIndex)
            return nearestIndex
        }

        return 0
    }

    fun gotoSearchResult(index: Int) {
        if (!::pdfViewAdapter.isInitialized) return
        if (index < 0 || index >= pdfViewAdapter.listSearchResult.size) return

        eventGotoSearchResultIndex.postValue(index)
        val info = pdfViewAdapter.listSearchResult[index]

        val lm = recyclerView.layoutManager as LinearLayoutManager
        val screenCenterY = sizeView.height / 2

        // 페이지가 recyclerView.width 기준으로 렌더되는 경우
        val itemHeight =
            sizeView.width.toFloat() * (info.pageHeight.toFloat() / info.pageWidth.toFloat())

        // 검색 좌표를 픽셀로 변환
        val offsetInItem =
            (info.y.toFloat() / info.pageHeight.toFloat()) * itemHeight

        // 화면 중앙 기준 desired offset
        val desiredOffset = screenCenterY - offsetInItem

        // ====== 페이지 넘김 방지 범위 ======
        val minOffset = sizeView.height - itemHeight   // 너무 위로 못 올리게
        val maxOffset = 0f                                 // 너무 아래로 못 내리게

        Log.d(
            "WORD",
            "sizeView.height=${sizeView.height}, itemHeight=$itemHeight, minOffset=$minOffset, maxOffset=$maxOffset, desiredOffset=$desiredOffset"
        )
        // 제한 적용
        var finalOffset = 0

        if (minOffset < maxOffset) {
            finalOffset = desiredOffset.coerceIn(minOffset, maxOffset).toInt()
        }

        // 페이지 인덱스
        var targetPage = info.page - 1
        if (overlayManager.isInitialized) {
            targetPage = overlayManager.findPageNumber(info.page)
        }

        Log.d(
            "WORD",
            "go targetPage = ${targetPage + 1}, finalOffset=$finalOffset, sizeView.height=${sizeView.height}"
        )

        lm.scrollToPositionWithOffset(targetPage, finalOffset)
    }

    fun addPdfPage(pageNum: Int): PageTpl? {
        if (!overlayManager.isInitialized) return null

        val pagePtl = overlayManager.insertPage(pageNum + 1)
        if (pagePtl != null) {
            pdfViewAdapter.notifyDataSetChanged()
            return pagePtl
        }

        return null
    }

    fun sendPPCEventAddPdfPage(pageNum: Int, pageAddSeq: Int, pdfPageNo: Int) {
        val pageInfo = PagePPCEventInfo(
            PAGE_NO = pageNum,
            PAGE_ADD_SEQ = pageAddSeq,
            PDF_PAGE_NO = pdfPageNo
        )

        val value = Gson().toJson(pageInfo)
        val pageTpl = overlayManager.getPageTpl(pageNum)
        val ctrlLog = CtrlLog(
            DocInfo(
                overlayManager.getOrNull()?.doc?.id ?: "",
                overlayManager.getOrNull()?.doc?.publishId ?: "",
                pageNum,
                pageAddSeq,
                pageTpl?.pdfPageNo ?: 0,
                overlayManager.getOrNull()?.pwplId ?: ""
            ),
            CtrlInfo(
                DOControlType.ADD_PAGE.value,
                DOControlType.ADD_PAGE.value
            ),
            userId,
            null,
            null,
            value
        )
        ppcEvent.tryEmit(ctrlLog)
    }

    fun removePdfPage(pageNum: Int): PageTpl? {
        if (!overlayManager.isInitialized) return null

        val pageTpl = overlayManager.removePage(pageNum)
        if (pageTpl != null) {
            pdfViewAdapter.notifyDataSetChanged()
            return pageTpl
        }

        return null
    }

    fun sendPPCEventRemovePdfPage(pageNum: Int, pageAddSeq: Int, pdfPageNo: Int) {

        val pageInfo = PagePPCEventInfo(
            PAGE_NO = pageNum,
            PAGE_ADD_SEQ = pageAddSeq,
            PDF_PAGE_NO = pdfPageNo
        )

        val value = Gson().toJson(pageInfo)
        val pageTpl = overlayManager.getPageTpl(pageNum)
        val ctrlLog = CtrlLog(
            DocInfo(
                overlayManager.getOrNull()?.doc?.id ?: "",
                overlayManager.getOrNull()?.doc?.publishId ?: "",
                pageNum,
                pageAddSeq,
                pageTpl?.pdfPageNo ?: 0,
                overlayManager.getOrNull()?.pwplId ?: ""
            ),
            CtrlInfo(
                DOControlType.REMOVE_PAGE.value,
                DOControlType.REMOVE_PAGE.value
            ),
            userId,
            null,
            null,
            value
        )
        ppcEvent.tryEmit(ctrlLog)
    }

    fun reloadPdfPage(pageIndex: Int): Boolean {
        if (!overlayManager.isInitialized) return false
        return false
    }

    fun sendEventAddAttachment(attachment: Attachment, pageNo: Int) {
        val valueJson = AttachmentPPCEventInfo(
            ATTACHMENT_EVENT_TYPE.ADD.value,
            attachment
        )
        val pageTpl = overlayManager?.getPageTpl(pageNo)
        val value = Gson().toJson(valueJson)
        val ctrlLog = CtrlLog(
            DocInfo(
                overlayManager?.getOrNull()?.doc?.id ?: "",
                overlayManager?.getOrNull()?.doc?.publishId ?: "",
                pageNo,
                pageTpl?.addPageSeq ?: 0,
                pageTpl?.pdfPageNo ?: 0,
                overlayManager?.getOrNull()?.pwplId ?: ""
            ),
            CtrlInfo(
                attachment.id,
                attachment.type
            ),
            userId,
            null,
            null,
            value
        )
        ppcEvent?.tryEmit(ctrlLog)
    }

    fun addTextBoxInPage(pageIndex: Int): Boolean {
        if (!overlayManager.isInitialized) return false

        val attachment = overlayManager.addAttachmentCtrlInPage(pageIndex, DOAttachmentType.TEXT)

        if (attachment != null) {
            sendEventAddAttachment(attachment, pageIndex)
            reDrawPage(pageIndex, true)
            return true
        }

        return false
    }

    fun addCameraBoxInPage(pageIndex: Int): Boolean {
        if (!overlayManager.isInitialized) return false

        val attachment = overlayManager.addAttachmentCtrlInPage(pageIndex, DOAttachmentType.CAMERA)

        if (attachment != null) {
            sendEventAddAttachment(attachment, pageIndex)
            reDrawPage(pageIndex, true)
            return true
        }

        return false
    }

    fun addAuditorBoxInPage(pageIndex: Int): Boolean {
        if (!overlayManager.isInitialized) return false

        val attachment =
            overlayManager.addAttachmentCtrlInPage(pageIndex, DOAttachmentType.AUDITORBOX)

        if (attachment != null) {
            sendEventAddAttachment(attachment, pageIndex)
            reDrawPage(pageIndex, true)
            return true
        }

        return false
    }

    fun showDialogGroupInCurrentPage() {
        val pageTemplate =
            overlayManager.getPageTpl(recyclerView.getCurrentPageIndex() + 1) ?: return
        val pageConstraints =
            constraintsManager.getPageInfo(pageTemplate.constraintPageNo) ?: return

        if (pageConstraints.dialoges.isNullOrEmpty()) return

        val listRadioGroup = findListRadioGroup(pageTemplate, pageConstraints)

        if (pageConstraints.dialoges.size > 1) {
            //다이얼로그 선택하기...
            val popup = DialogComponentPopup(pageConstraints.dialoges) { component ->
                showDialogInPdfPage(pageTemplate, listRadioGroup, component)
            }
            popup.show(
                (context as AppCompatActivity).supportFragmentManager,
                "DialogComponentPopup"
            )
        } else {
            showDialogInPdfPage(pageTemplate, listRadioGroup, pageConstraints.dialoges[0])
        }
    }

    private fun showDialogInPdfPage(
        pageTemplate: PageTpl,
        listRadioGroup: List<RadioGroupInfo>,
        dialogInfo: DialogInComponent
    ) {
        val dialog = DialogInPdfPage(
            (context as AppCompatActivity),
            pageTemplate,
            listRadioGroup,
            dialogInfo
        ) {
            //다이얼로그 종료 입력값 넣기...
            reDrawPage(pageTemplate.page, false)
        }
        dialog.show(
            (context as AppCompatActivity).supportFragmentManager,
            "DialogGroupInPdfPage"
        )
    }

    fun showQrCodeInCurrentPage(barcode: String?) {
        if (barcode.isNullOrEmpty()) return

        val activity = context as? AppCompatActivity ?: return

        // 🔒 이미 다이얼로그가 떠 있으면 return
        if (activity.supportFragmentManager.findFragmentByTag(QR_DIALOG_TAG) != null) {
            return
        }

        val pair = findPageWithQRCode(barcode)
        val targetPdfPage = pair.first
        val qrDialogInfo = pair.second
        if (targetPdfPage <= 0 || qrDialogInfo == null) return

        val pageTemplate =
            overlayManager.getPageTplWithPdfPageNo(targetPdfPage) ?: return
        val pageConstraints =
            constraintsManager.getPageInfo(targetPdfPage) ?: return

        val listRadioGroup = findListRadioGroup(pageTemplate, pageConstraints)

        val dialog = DialogInPdfPage(
            activity,
            pageTemplate,
            listRadioGroup,
            qrDialogInfo.toDialogInComponent()
        ) {
            //다이얼로그 종료 입력값 넣기...
            reDrawPage(pageTemplate.page, false)
        }

        lifecycleOwner.lifecycleScope.launchWhenResumed {
            dialog.show(activity.supportFragmentManager, QR_DIALOG_TAG)
        }

    }

    private fun findPageWithQRCode(barcode: String): Pair<Int, QRDialogInComponent?> {
        constraintsManager.getOrNull()?.let { constraints ->
            constraints.pages.forEach { page ->
                page.qr_dialoges?.forEach { qrDialog ->
                    if (qrDialog.qr == barcode) {
                        return Pair(page.constraintPageNo, qrDialog)
                    }
                }
            }
        }
        return Pair(-1, null)
    }

    fun updateDrawingView(pageNum: Int) {
        val holder = findHolder(pageNum)
        holder?.setDrawingControllerWithPageNo(pageNum)
        Log.d("DO_WS", "updateDrawingView pageNum=${pageNum}")
    }

    fun updateOverlayView(pageNum: Int) {
        val holder = findHolder(pageNum)
        holder?.updateOverlayView()
    }

    fun findHolder(pageNum: Int): PdfViewAdapter.PdfPageViewHolder? {
        val position = pageNum - 1

        return recyclerView
            .findViewHolderForAdapterPosition(position)
                as? PdfViewAdapter.PdfPageViewHolder
    }

    fun setCtrlValue(ctrlId: String, pageNum: Int, value: String): Boolean {
        overlayManager.findCtrl(ctrlId, pageNum) ?: return false

        if (overlayManager.setValue(ctrlId, pageNum, value)) {
            updateOverlayView(pageNum)
            return true
        }
        return false
    }

    fun changeEditPageMode(editMode: Boolean) {
        if (this.editMode == editMode) return
        this.editMode = editMode
        val rv = recyclerView ?: return

        for (i in 0 until rv.childCount) {
            val child = rv.getChildAt(i)
            val holder = rv.getChildViewHolder(child) as? PdfPageViewHolder
            holder?.changeEditMode(editMode)
        }
    }

    fun reDrawPage(pageNum: Int, editMode: Boolean) {
        val holder = findHolder(pageNum)
        holder?.resetOverlayContainer()
        holder?.changeEditMode(true)
    }

    fun setUserId(id: String) {
        userId = id
    }

    fun isLastToFingerScroll(): Boolean {
        return recyclerView.isLastToFingerScroll()
    }

    private fun findListRadioGroup(
        pageTemplate: PageTpl,
        pageConstraints: ConstraintsInPage
    ): List<RadioGroupInfo> {
        val list: MutableList<RadioGroupInfo> = mutableListOf()
        val components = pageConstraints.components

        for (component in components) {
            val groupby = component.groupby ?: continue
            if (groupby.isEmpty()) continue

            val listCheckboxes: MutableList<String> = mutableListOf()
            var radioValue = -1

            for ((index, ctrlInfo) in groupby.withIndex()) {
                listCheckboxes.add(ctrlInfo.id)
                if (ctrlInfo.value == "y") {
                    radioValue = index
                }
            }

            val radioGroup = RadioGroupInfo(
                component.id ?: "",
                radioValue,
                listCheckboxes
            )
            list.add(radioGroup)
        }

        return list
    }
}
