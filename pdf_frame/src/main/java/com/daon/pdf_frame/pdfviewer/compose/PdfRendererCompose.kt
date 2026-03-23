package com.daon.pdf_frame.pdfviewer.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.LifecycleOwner
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.daon.pdf_frame.data.USER_PERMISSION
import com.daon.pdf_frame.pdfviewer.HeaderData
import com.daon.pdf_frame.pdfviewer.PdfRendererView
import com.daon.pdf_frame.pdfviewer.util.CacheStrategy
import com.daon.pdf_frame.pdfviewer.util.FileUtils.fileFromAsset
import com.daon.pdf_frame.pdfviewer.util.PdfSource
import java.io.File

@Composable
fun PdfRendererViewCompose(
    source: PdfSource,
    modifier: Modifier = Modifier,
    headers: HeaderData = HeaderData(),
    cacheStrategy: CacheStrategy = CacheStrategy.MAXIMIZE_PERFORMANCE,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    jumpToPage: Int? = null,
    statusCallBack: PdfRendererView.StatusCallBack? = null,
    zoomListener: PdfRendererView.ZoomListener? = null,
    onReady: ((PdfRendererView) -> Unit)? = null,
) {
    val context = LocalContext.current
    val pdfViewRef = remember { mutableStateOf<PdfRendererView?>(null) }

    // Async resolve asset file
    var resolvedFile by remember(source) { mutableStateOf<File?>(null) }
    LaunchedEffect(source) {
        if (source is PdfSource.PdfSourceFromAsset) {
            resolvedFile = fileFromAsset(context, source.assetFileName)
        }
    }

    // Ensure initialization only once
    var hasInit by remember(source) { mutableStateOf(false) }

    // Combine user callback with internal jump logic
    val combinedCallback = remember(statusCallBack, jumpToPage, onReady) {
        object : PdfRendererView.StatusCallBack {
            override fun onPdfLoadStart() {
                statusCallBack?.onPdfLoadStart()
            }

            override fun onPdfLoadProgress(progress: Int, downloadedBytes: Long, totalBytes: Long?) {
                statusCallBack?.onPdfLoadProgress(progress, downloadedBytes, totalBytes)
            }

            override fun onPdfLoadSuccess(absolutePath: String) {
                statusCallBack?.onPdfLoadSuccess(absolutePath)
                pdfViewRef.value?.let { view ->
                    jumpToPage?.let { view.jumpToPage(it) }
                    onReady?.invoke(view)
                }
            }

            override fun onError(error: Throwable) {
                statusCallBack?.onError(error)
            }

            override fun onPageChanged(currentPage: Int, totalPage: Int) {
                statusCallBack?.onPageChanged(currentPage, totalPage)
            }

            override fun onPdfRenderSuccess() {
                statusCallBack?.onPdfRenderSuccess()
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            PdfRendererView(ctx).also { view ->
                view.statusListener = combinedCallback
                view.zoomListener = zoomListener
                pdfViewRef.value = view
            }
        },
        update = { view ->
            view.statusListener = combinedCallback
            view.zoomListener = zoomListener

            if (!hasInit) {
                when {
                    source is PdfSource.Remote -> {
                        view.initWithUrl(
                            url = source.url,
                            headers = headers,
                            lifecycleCoroutineScope = lifecycleOwner.lifecycleScope,
                            lifecycle = lifecycleOwner.lifecycle,
                            cacheStrategy = cacheStrategy
                        )
                        hasInit = true
                    }
                    source is PdfSource.LocalFile -> {
                        view.initWithFile(source.file, USER_PERMISSION.inspector, false,cacheStrategy)
                        hasInit = true
                    }
                    source is PdfSource.LocalUri -> {
                        view.initWithUri(source.uri)
                        hasInit = true
                    }
                    source is PdfSource.PdfSourceFromAsset && resolvedFile != null -> {
                        view.initWithFile(resolvedFile!!, USER_PERMISSION.inspector, false,cacheStrategy)
                        hasInit = true
                    }
                }
            }
        },
        modifier = modifier
    )
}
