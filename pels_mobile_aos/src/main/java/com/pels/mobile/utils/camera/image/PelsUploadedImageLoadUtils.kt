package com.pels.mobile.utils.camera.image

import android.widget.ImageView
import com.pels.mobile.utils.config.PelsAppLog
import com.pels.mobile.utils.config.PelsLogTags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

/**
 * 업로드 응답 FILE_PATH를 해석해 이미지를 로드하는 공용 유틸.
 *
 * - 특정 화면에 종속되지 않도록 [ImageView]를 파라미터로 받아 어디서든 재사용 가능하게 한다.
 * - decode/회전 보정은 [PelsImageDecodeUtils]를 사용한다.
 */
object PelsUploadedImageLoadUtils {

    /**
     * FILE_PATH(절대 URL/상대 경로/로컬 파일 경로)를 로드해서 지정한 [imageView]에 반영한다.
     */
    fun loadUploadedImageIntoView(
        scope: CoroutineScope,
        imageView: ImageView,
        filePath: String?,
        baseUrl: String,
        onLoadFailed: (() -> Unit)? = null,
    ) {
        if (filePath.isNullOrBlank()) {
            PelsAppLog.d(PelsLogTags.UPLOADED_IMAGE_LOADER, "loadUploadedImageIntoView: filePath is blank")
            imageView.setImageDrawable(null)
            return
        }

        PelsAppLog.d(
            PelsLogTags.UPLOADED_IMAGE_LOADER,
            "loadUploadedImageIntoView: start filePath=$filePath baseUrl=$baseUrl"
        )
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                decodeUploadedPath(filePath = filePath, baseUrl = baseUrl)
            }

            if (bitmap != null) {
                PelsAppLog.d(PelsLogTags.UPLOADED_IMAGE_LOADER, "loadUploadedImageIntoView: success")
                imageView.setImageBitmap(bitmap)
            } else {
                PelsAppLog.w(PelsLogTags.UPLOADED_IMAGE_LOADER, "loadUploadedImageIntoView: failed (bitmap=null)")
                imageView.setImageDrawable(null)
                onLoadFailed?.invoke()
            }
        }
    }

    /**
     * 이미지 업로드된 이후 전달받는 FilePath 에 http , https , 그냥 앞에 도메인 없이 /... 상대경로로
     * 시작하는 부분에 대한 처리가 기본적으로 들어가 있으며 만약에 현재의 사항에 조건에 해당 되어지지 않을경우 failback 으로
     * 간주하며 내부에 저장된 이미지를 각도 보정하여 반영하겠금 지원한다.
     */
    private fun decodeUploadedPath(
        filePath: String,
        baseUrl: String,
    ) = runCatching {
        PelsAppLog.d(PelsLogTags.UPLOADED_IMAGE_LOADER, "decodeUploadedPath: filePath=$filePath")
        when {
            filePath.startsWith("http://", ignoreCase = true) ||
                filePath.startsWith("https://", ignoreCase = true) -> {
                PelsAppLog.d(PelsLogTags.UPLOADED_IMAGE_LOADER, "decodeUploadedPath: case=absolute_url")
                URL(filePath).openStream().use { stream ->
                    PelsImageDecodeUtils.decodeBitmapWithExifRotation(stream.readBytes())
                }
            }

            filePath.startsWith("/") -> {
                val absoluteUrl = baseUrl.trimEnd('/') + filePath
                PelsAppLog.d(
                    PelsLogTags.UPLOADED_IMAGE_LOADER,
                    "decodeUploadedPath: case=relative_path_with_slash resolvedUrl=$absoluteUrl"
                )
                URL(absoluteUrl).openStream().use { stream ->
                    PelsImageDecodeUtils.decodeBitmapWithExifRotation(stream.readBytes())
                }
            }

            else -> {
                val localFile = File(filePath)
                // 서버가 돌려준 FILE_PATH가 잘못되거나 접근 불가할 때를 대비해,
                // 동일 문자열이 로컬 파일 경로라면 로컬 파일 이미지를 fallback으로 표시한다.
                if (localFile.exists()) {
                    PelsAppLog.d(
                        PelsLogTags.UPLOADED_IMAGE_LOADER,
                        "decodeUploadedPath: case=local_file_fallback path=${localFile.absolutePath}"
                    )
                    PelsImageDecodeUtils.decodeBitmapFileWithExifRotation(localFile)
                } else {
                    val absoluteUrl = baseUrl.trimEnd('/') + "/" + filePath.trimStart('/')
                    PelsAppLog.d(
                        PelsLogTags.UPLOADED_IMAGE_LOADER,
                        "decodeUploadedPath: case=relative_path_without_slash resolvedUrl=$absoluteUrl"
                    )
                    URL(absoluteUrl).openStream().use { stream ->
                        PelsImageDecodeUtils.decodeBitmapWithExifRotation(stream.readBytes())
                    }
                }
            }
        }
    }.onFailure { e ->
        PelsAppLog.e(
            PelsLogTags.UPLOADED_IMAGE_LOADER,
            "decodeUploadedPath: exception filePath=$filePath",
            e
        )
    }.getOrNull()
}
