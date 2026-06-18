package com.daon.pdf_frame.pdfviewer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AlphaAnimation
import android.view.animation.LinearInterpolator
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.recyclerview.widget.RecyclerView
import com.daon.pdf_frame.common.DO_EditableCameraBox
import com.daon.pdf_frame.data.ConstraintsManager
import com.daon.pdf_frame.data.CtrlInfo
import com.daon.pdf_frame.data.CtrlLog
import com.daon.pdf_frame.data.DOCUMENT_MODE
import com.daon.pdf_frame.data.DOControlType
import com.daon.pdf_frame.data.DocInfo
import com.daon.pdf_frame.data.DrawingSettings
import com.daon.pdf_frame.data.OverlayManager
import com.daon.pdf_frame.data.PageTpl
import com.daon.pdf_frame.data.SearchLineInfo
import com.daon.pdf_frame.data.TreeItem
import com.daon.pdf_frame.data.USER_PERMISSION
import com.daon.pdf_frame.data.toPathDelta
import com.daon.pdf_frame.data.toString0
import com.daon.pdf_frame.databinding.ListItemPdfPageBinding
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.coroutines.resume
import kotlin.math.max

class PdfViewAdapter(
    private val context: Context,
    private val owner: ViewModelStoreOwner,
    private val lifecycleOwner: LifecycleOwner,
    private val renderer: PdfRendererCore,
    private val pageSpacing: Rect,
    private val enableLoadingForPages: Boolean,
    private val userId: String,
    private val userPermission: USER_PERMISSION,
    private val overlayManager: OverlayManager,
    private val constraintsManager: ConstraintsManager,
    private val drawingInfo: DrawingSettings,
    private val listenerRequestCameraOpen: ((DO_EditableCameraBox) -> Unit)? = null,
    private val listenerRequestGalleryOpen: ((DO_EditableCameraBox) -> Unit)? = null,
    private var listenerSetNACircleSlash: ((List<TreeItem>) -> Unit)? = null,
    private var listenerMovetoPage: ((Int) -> Unit)? = null,
    /** RecyclerView 실제 가로 폭 (레이아웃 전 widthPixels 대신 사용) */
    private val renderWidthProvider: () -> Int = { 0 }
) : RecyclerView.Adapter<PdfViewAdapter.PdfPageViewHolder>() {

    val listSearchResult: MutableList<SearchLineInfo> = mutableListOf()
    var ppcEvent: MutableSharedFlow<CtrlLog>? = null
    private var doClearDraw = false

    // 🟩 Adapter-level scope. All holder jobs are launched from here so we can cancel all when adapter cleared.
//    private val adapterJob = SupervisorJob()
    private val adapterScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // 🟩 Single-thread dispatcher for PDF rendering to avoid concurrent renderer races
//    private val pdfDispatcher = Executors.newSingleThreadExecutor { r ->
//        Thread(r, "pdf-render-thread").apply { isDaemon = true }
//    }.asCoroutineDispatcher()

    fun clearDrawing() {
        doClearDraw = true; notifyDataSetChanged()
    }

    fun reDrawing() {
        notifyDataSetChanged()
    }

    //override fun getItemCount(): Int = renderer.getPageCount() //기존 pdf페이지로 페이지 설정
    override fun getItemCount(): Int =
        if (overlayManager.isInitialized) overlayManager.getPageCount() else renderer.pageCount()//템플릿 json 페이지로 페이지 설정

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PdfPageViewHolder {
        val inflater = LayoutInflater.from(context)
        return PdfPageViewHolder(
            ListItemPdfPageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
//            DataBindingUtil.inflate(
//                inflater,
//                R.layout.list_item_pdf_page,
//                parent,
//                true
//            )
        )
    }

    override fun onBindViewHolder(holder: PdfPageViewHolder, position: Int) {
        holder.bind(position)
        holder.recalculateSize() // 스크롤 시 새로 로드될 때 높이 재계산
    }

    override fun onViewRecycled(holder: PdfPageViewHolder) {
        super.onViewRecycled(holder)
        holder.recycle()
    }

    fun setSearchResult(searchResults: List<SearchLineInfo>) {
        listSearchResult.clear()
        listSearchResult.addAll(searchResults)
        notifyDataSetChanged()
    }

    fun release() {
        adapterScope.cancel()   // 🔥 매우 중요
        notifyDataSetChanged()
    }

    inner class PdfPageViewHolder(private val itemBinding: ListItemPdfPageBinding) :
        RecyclerView.ViewHolder(itemBinding.root) {

        private var currentBoundPage = -1
        private var hasRealBitmap = false
        private val fallbackHandler = Handler(Looper.getMainLooper())
        private var fallbackRunnable: Runnable? = null
        var loadJob: Job? = null

        fun bind(position: Int) {
            Log.d("PDF_BIND", "bind position=$position")
            cancelJobs()
            hasRealBitmap = false

            itemBinding.pageView.setImageDrawable(null)

            itemBinding.pageLoadingLayout.pdfViewPageLoadingProgress.visibility =
                if (enableLoadingForPages) View.VISIBLE else View.GONE
            itemBinding.overlayContainer.bindViewModel(owner, lifecycleOwner, userId)
            itemBinding.overlayContainer.overlayManager = overlayManager
            itemBinding.overlayContainer.constraintsManager = constraintsManager
            itemBinding.overlayContainer.listenerRequestCameraOpen = listenerRequestCameraOpen
            itemBinding.overlayContainer.listenerRequestGalleryOpen = listenerRequestGalleryOpen
            itemBinding.overlayContainer.listenerSetNACircleSlash = listenerSetNACircleSlash
            itemBinding.overlayContainer.listenerMovetoPage = listenerMovetoPage

            if (overlayManager.isInitialized) {
                itemBinding.overlayContainer.curPdfPageNum = 0
                overlayManager.getPageTpl(position + 1)?.let { pageTpl ->
                    currentBoundPage = pageTpl.pdfPageNo - 1
                    itemBinding.overlayContainer.curPdfPageNum = pageTpl.pdfPageNo
                    if (pageTpl.pdfPageNo > 0) {
                        loadPage(pageTpl.pdfPageNo - 1)
                    } else {
                        itemBinding.pageView.post {
                            val actualWidth = resolveRenderWidth().takeIf { it > 0 }
                                ?: renderWidthProvider().takeIf { it > 0 }
                                ?: context.resources.displayMetrics.widthPixels
                            val aspectRatio = pageTpl.width.toFloat() / pageTpl.height.toFloat()
                            val height = (actualWidth / aspectRatio).toInt()

                            itemBinding.updateLayoutParams(height)
                        }
                    }
                    itemBinding.drawControllerView.bindViewModel(
                        owner,
                        lifecycleOwner,
                        drawingInfo,
                        position + 1,
                        pageTpl.pageDataSeq
                    )
                }
            } else {
                currentBoundPage = position
                itemBinding.overlayContainer.curPdfPageNum = position + 1
                loadPage(position)
            }

            initOverlayController(position)
            initDrawingController(position)
        }

        private fun loadPage(position: Int) {
            currentBoundPage = position

            loadJob = adapterScope.launch {
                val boundPage = currentBoundPage
                waitForLayout(itemBinding.pageView)
                if (currentBoundPage != boundPage) return@launch
                ensureItemHeightForPage(boundPage)
                if (currentBoundPage != boundPage) return@launch
                requestBitmapForPage(boundPage, attempt = 0)
            }
        }

        private suspend fun ensureItemHeightForPage(page: Int) {
            if (page != currentBoundPage) return
            var width = resolveRenderWidth()
            var layoutAttempt = 0
            while (width <= 0 && layoutAttempt < 8 && page == currentBoundPage) {
                delay(50)
                width = resolveRenderWidth()
                layoutAttempt++
            }
            if (page != currentBoundPage || width <= 0) return

            suspendCancellableCoroutine { cont ->
                renderer.getPageDimensionsAsync(page) { size ->
                    if (page != currentBoundPage) {
                        cont.resume(Unit)
                        return@getPageDimensionsAsync
                    }
                    val pdfW = size.width.toFloat().coerceAtLeast(1f)
                    val height = max(1, (width / pdfW * size.height).toInt())
                    if (height != itemBinding.root.height) {
                        itemBinding.updateLayoutParams(height)
                    }
                    itemBinding.root.post { cont.resume(Unit) }
                }
            }
            waitForLayout(itemBinding.pageView, maxAttempts = 3)
        }

        private suspend fun requestBitmapForPage(page: Int, attempt: Int) {
            if (page != currentBoundPage) return

            var width = resolveRenderWidth()
            var layoutAttempt = 0
            while (width <= 0 && layoutAttempt < 8 && page == currentBoundPage) {
                delay(50)
                width = resolveRenderWidth()
                layoutAttempt++
            }
            if (page != currentBoundPage || width <= 0) return

            suspendCancellableCoroutine { cont ->
                renderer.requestBitmap(page, width) { bitmap ->
                    if (page != currentBoundPage) {
                        cont.resume(Unit)
                        return@requestBitmap
                    }
                    when {
                        bitmap != null -> {
                            applyBitmap(page, bitmap)
                            cont.resume(Unit)
                        }

                        attempt < 2 -> {
                            adapterScope.launch {
                                delay(80)
                                requestBitmapForPage(page, attempt + 1)
                                cont.resume(Unit)
                            }
                        }

                        else -> {
                            itemBinding.pageLoadingLayout.pdfViewPageLoadingProgress.visibility =
                                View.GONE
                            cont.resume(Unit)
                        }
                    }
                }
            }
        }

        private fun resolveRenderWidth(): Int {
            itemBinding.pageView.width.takeIf { it > 0 }?.let { return it }
            itemBinding.root.width.takeIf { it > 0 }?.let { return it }
            renderWidthProvider().takeIf { it > 0 }?.let { return it }
            return 0
        }

        private fun applyBitmap(page: Int, bmp: Bitmap) {
            if (page != currentBoundPage) return   // ⭐ 핵심 방어

            val displayWidth = resolveRenderWidth().takeIf { it > 0 } ?: bmp.width
            val displayHeight = max(
                1,
                displayWidth * bmp.height / bmp.width.coerceAtLeast(1)
            )
            if (itemBinding.root.height != displayHeight) {
                itemBinding.updateLayoutParams(displayHeight)
            }

            itemBinding.pageView.setImageBitmap(bmp)
            hasRealBitmap = true
            applyFadeInAnimation(itemBinding.pageView)
            itemBinding.pageLoadingLayout.pdfViewPageLoadingProgress.visibility = View.GONE
        }

        /**
         * RecyclerView 아이템 width 가 잡힐 때까지 대기 (최대 10 프레임)
         */
        private suspend fun waitForLayout(view: View, maxAttempts: Int = 10) {
            repeat(maxAttempts) {
                if (view.width > 0) return
                suspendCancellableCoroutine<Unit> { cont ->
                    view.post { cont.resume(Unit) }
                }
            }
        }

        // recalc when bind called during scrolling
        fun recalculateSize() {
            val page = currentBoundPage
            if (page < 0) return
            renderer.getPageDimensionsAsync(page) { size ->
                itemBinding.pageView.post {
                    val actualWidth = resolveRenderWidth().takeIf { it > 0 } ?: return@post
                    val pdfW = size.width.toFloat().coerceAtLeast(1f)
                    val h = max(1, (actualWidth / pdfW * size.height).toInt())
                    if (h != itemBinding.root.height) itemBinding.updateLayoutParams(h)
                }
            }
        }

        private fun initDrawingController(position: Int) {
            itemBinding.drawControllerView.matrix = itemBinding.pageView.matrix
            if (doClearDraw) {
                doClearDraw = false
                itemBinding.drawControllerView.clearCanvas()
            }
            setDrawingControllerWithPageNo(position + 1)
            //list<strokeData> 를 전송
            itemBinding.drawControllerView.listenerChangePaths = { drawingInfos ->
                //Log.d("test", "DrawingControllerView onTouchEvent ACTION_UP pageNo:${pair.first},paths:${pair.second.toPathDeltaList()}")
                if (drawingInfo.enableDrawing.value == true) {
                    val listPathData = overlayManager.setPagePath(
                        drawingInfos.pageNo,
                        drawingInfos.paths,
                        drawingInfos.pageDataSeq
                    )
                    val pageTpl = overlayManager.getPageTpl(drawingInfos.pageNo)
                    val ctrlLog = CtrlLog(
                        DocInfo(
                            overlayManager.getOrNull()?.doc?.id ?: "",
                            overlayManager.getOrNull()?.doc?.publishId ?: "",
                            drawingInfos.pageNo,
                            pageTpl?.addPageSeq ?: 0,
                            pageTpl?.pdfPageNo ?: 0,
                            overlayManager?.getOrNull()?.pwplId ?: ""
                        ),
                        CtrlInfo(DOControlType.DRAWING.value, DOControlType.DRAWING.value),
                        userId,
                        null,
                        null,
                        "{\"paths\"=${listPathData}}"
                    )

                    //Log.d("test", "sendlog pageNo=${pageNo}, getPaths=${listPathData}")

                    //ppcEvent?.tryEmit(ctrlLog)
                    overlayManager.setValue(ctrlLog.ctrl.id, ctrlLog.doc.pageNo, ctrlLog.value)
                }
            }
            //개별 strokeData를 전송
            itemBinding.drawControllerView.listenerChangePath = { pair ->
                Log.d(
                    "test",
                    "send Log onTouchEvent pageNo:${pair.first},path:${pair.second.toPathDelta()}"
                )
                if (drawingInfo.enableDrawing.value == true) {
                    val pageNo = pair.first
                    val path = pair.second

                    val pathDelta = path.toPathDelta()
                    val pageTpl = overlayManager.getPageTpl(pageNo)
                    val ctrlLog = CtrlLog(
                        DocInfo(
                            overlayManager.getOrNull()?.doc?.id ?: "",
                            overlayManager.getOrNull()?.doc?.publishId ?: "",
                            pageNo,
                            pageTpl?.addPageSeq ?: 0,
                            pageTpl?.pdfPageNo ?: 0,
                            overlayManager?.getOrNull()?.pwplId ?: ""
                        ),
                        CtrlInfo(DOControlType.DRAWING.value, DOControlType.DRAWING.value),
                        userId,
                        null,
                        null,
                        pathDelta.toString0()
                    )

                    Log.d("test", "sendlog pageNo=${pageNo}, path=${pathDelta.toString0()}")

                    ppcEvent?.tryEmit(ctrlLog)
                    //overlayManager.setValue(ctrlLog.ctrl.id, ctrlLog.doc.pageNo, ctrlLog.value)
                }
            }
        }

        private fun initOverlayController(position: Int) {
            itemBinding.overlayContainer.loadControlleresOnPage(position, listSearchResult)
            itemBinding.overlayContainer.ppcEvent = ppcEvent
        }

        fun setDrawingControllerWithPageNo(pageNo: Int) {
            val paths = overlayManager.getPaths(pageNo)
            itemBinding.drawControllerView.setPaths(paths)
            val pageTpl: PageTpl? = overlayManager.getPageTpl(pageNo)
            pageTpl?.let {
                itemBinding.drawControllerView.setBasePageSize(
                    it.width.toFloat(),
                    it.height.toFloat()
                )
            }
        }

        fun cancelJobs() {
            try {
                if (currentBoundPage >= 0) renderer.cancel(currentBoundPage)
            } catch (_: Exception) {
            }

            loadJob?.cancel()
            loadJob = null

            fallbackRunnable?.let {
                fallbackHandler.removeCallbacks(it)
                fallbackRunnable = null
            }

            hasRealBitmap = false
        }

        private fun ListItemPdfPageBinding.updateLayoutParams(height: Int) {
            root.layoutParams = root.layoutParams.apply {
                this.height = height
                (this as? ViewGroup.MarginLayoutParams)?.setMargins(
                    pageSpacing.left, pageSpacing.top, pageSpacing.right, pageSpacing.bottom
                )
            }
            root.requestLayout()
        }

        private fun applyFadeInAnimation(view: View) {
            view.startAnimation(AlphaAnimation(0F, 1F).apply {
                interpolator = LinearInterpolator()
                duration = 300
            })
        }

        fun updateOverlayView() {
            itemBinding.overlayContainer.updateComponentsValue()
        }

        fun recycle() {
            cancelJobs()
            currentBoundPage = -1
        }

        fun changeEditMode(editMode: Boolean) {
            itemBinding.overlayContainer.changeEditPageMode(editMode)
        }

        fun resetOverlayContainer() {
            itemBinding.overlayContainer.reloadControlers()
        }
    }


}
