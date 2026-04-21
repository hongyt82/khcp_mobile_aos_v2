package com.pels.mobile.frame.camera.upload

import android.content.Context
import androidx.activity.result.ActivityResultCaller
import com.pels.mobile.frame.camera.capture.PelsCameraCaptureUploader
import com.pels.mobile.frame.camera.file.PelsCameraFileUtils
import com.pels.mobile.frame.camera.image.PelsImageInfo
import com.pels.mobile.frame.camera.image.PelsImageResizeOptions
import com.pels.mobile.frame.camera.image.PelsImageResizeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 카메라 촬영 + 업로드를 한 번에 처리하는 상위 컨트롤러.
 *
 * - 촬영은 [PelsCameraCaptureUploader]를 사용한다.
 * - 업로드는 호출부에서 suspend 함수로 주입하여, API/응답 타입이 바뀌어도 재사용 가능하게 한다.
 * - Activity/Fragment 어디서든 [ActivityResultCaller] + [CoroutineScope]만 있으면 사용 가능.
 */
class PelsCameraCaptureAndUploadController<R>(
    appContext: Context,
    caller: ActivityResultCaller,
    private val scope: CoroutineScope,
    private val formFieldName: String = "file",
    private val contentType: String = "image/jpeg",
    private val fileFactory: (() -> File)? = null,
    /**
     * temp file prefix 규칙을 바꾸고 싶을 때 사용.
     *
     * - null 이면 [PelsCameraCaptureUploader] 기본 규칙(타임스탬프 포함)을 사용한다.
     * - 정확한 파일명을 통제해야 하면 [fileFactory]를 사용한다.
     */
    private val fileNameProvider: (() -> String)? = null,
    /** 기본: 서버 업로드 프리셋(4MB 이하·EXIF 정규화·품질 우선). 필요 시 호출부에서 다른 [PelsImageResizeOptions]를 넘긴다. */
    private val resizeOptions: PelsImageResizeOptions = PelsImageResizeOptions.Companion.forServerUpload(),
    private val upload: suspend (MultipartBody.Part) -> Result<R?>,
) {
    sealed class State<out R> {
        data object Idle : State<Nothing>()
        data class PermissionDenied(val permission: String) : State<Nothing>()
        data class CaptureFailed(val reason: String? = null) : State<Nothing>()

        data class Captured(val file: File, val imageInfo: PelsImageInfo?) : State<Nothing>()
        data class Uploading(val file: File, val uploadFile: File) : State<Nothing>()
        data class Uploaded<R>(val file: File, val uploadFile: File, val response: R?) : State<R>()
        data class UploadFailed(val file: File, val uploadFile: File, val error: Throwable) : State<Nothing>()
    }

    private val capture = PelsCameraCaptureUploader(
        appContext = appContext,
        caller = caller,
        fileFactory = fileFactory,
        fileNameProvider = fileNameProvider ?: {
            val time = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(Date())
            "PELS_${time}_"
        },
    )

    private var onState: ((State<R>) -> Unit)? = null

    init {
        capture.setStateListener { s ->
            when (s) {
                is PelsCameraCaptureUploader.CaptureState.PermissionDenied -> {
                    onState?.invoke(State.PermissionDenied(s.permission))
                }

                is PelsCameraCaptureUploader.CaptureState.CaptureFailed -> {
                    onState?.invoke(State.CaptureFailed(s.reason))
                }

                is PelsCameraCaptureUploader.CaptureState.Captured -> {
                    val file = s.result.file
                    onState?.invoke(State.Captured(file, s.result.imageInfo))
                    uploadInternal(file)
                }

                else -> Unit
            }
        }
    }

    fun setStateListener(listener: ((State<R>) -> Unit)?) {
        onState = listener
    }

    fun startCaptureAndUpload() {
        capture.startCapture()
    }

    private fun uploadInternal(file: File) {
        scope.launch(Dispatchers.IO) {
            val uploadFile = if (resizeOptions.enabled) {
                val out = PelsCameraFileUtils.prepareOutputFile(
                    File(file.parentFile ?: file.absoluteFile.parentFile, "UP_${file.nameWithoutExtension}.jpg")
                )
                PelsImageResizeUtils.resizeJpeg(
                    inputFile = file,
                    outputFile = out,
                    options = resizeOptions
                )
            } else {
                file
            }

            scope.launch(Dispatchers.Main) {
                onState?.invoke(State.Uploading(file, uploadFile))
            }

            val part = PelsMultipartUploadUtils.createImagePart(
                file = uploadFile,
                formFieldName = formFieldName,
                contentType = contentType,
            )

            val result = runCatching { upload(part) }
                .getOrElse { throwable -> Result.failure(throwable) }

            scope.launch(Dispatchers.Main) {
                result.fold(
                    onSuccess = { resp -> onState?.invoke(State.Uploaded(file, uploadFile, resp)) },
                    onFailure = { e -> onState?.invoke(State.UploadFailed(file, uploadFile, e)) }
                )
            }
        }
    }
}

