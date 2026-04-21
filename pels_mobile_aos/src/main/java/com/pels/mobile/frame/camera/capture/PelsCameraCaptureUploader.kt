package com.pels.mobile.frame.camera.capture

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.result.ActivityResultCaller
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.pels.mobile.frame.camera.file.PelsCameraFileUtils
import com.pels.mobile.frame.camera.image.PelsImageInfo
import com.pels.mobile.frame.camera.image.PelsImageInfoUtils
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 카메라 촬영 → 파일 생성/URI → 결과 콜백을 Activity/Fragment 어디서든 재사용하기 위한 공용 컨트롤러.
 *
 * - Activity/Fragment 모두 [ActivityResultCaller] 를 구현하므로 동일하게 사용 가능
 */
class PelsCameraCaptureUploader(
    private val appContext: Context,
    caller: ActivityResultCaller,
    private val fileProviderAuthority: String = "${appContext.packageName}.fileprovider",
    private val tempDirProvider: () -> File = { appContext.externalCacheDir ?: appContext.cacheDir },
    /**
     * 파일 생성 로직을 완전히 커스텀하고 싶을 때 사용.
     *
     * - 반환 File 은 반드시 존재 가능한 경로여야 하며, 부모 디렉토리는 존재해야 한다.
     * - null 이면 내부 기본 규칙([fileNameProvider] + ".jpg")로 temp file 생성.
     */
    private val fileFactory: (() -> File)? = null,
    private val fileNameProvider: () -> String = {
        val time = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        "PELS_${time}_"
    },
) {

    data class CaptureResult(
        val file: File,
        val uri: Uri,
        val imageInfo: PelsImageInfo?,
    )

    sealed class CaptureState {
        data object Idle : CaptureState()
        data class PermissionDenied(val permission: String) : CaptureState()
        data class Captured(val result: CaptureResult) : CaptureState()
        data class CaptureFailed(val reason: String? = null) : CaptureState()
    }

    private var currentFile: File? = null
    private var currentUri: Uri? = null

    private var onState: ((CaptureState) -> Unit)? = null

    private val requestCameraPermission: ActivityResultLauncher<String> =
        caller.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                launchCameraInternal()
            } else {
                onState?.invoke(CaptureState.PermissionDenied(Manifest.permission.CAMERA))
            }
        }

    private val takePicture: ActivityResultLauncher<Uri> =
        caller.registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (!success) {
                onState?.invoke(CaptureState.CaptureFailed(reason = "TakePicture returned false"))
                return@registerForActivityResult
            }
            val file = currentFile
            val uri = currentUri
            if (file == null || uri == null) {
                onState?.invoke(CaptureState.CaptureFailed(reason = "missing file/uri"))
                return@registerForActivityResult
            }
            val info = runCatching { PelsImageInfoUtils.readImageInfo(file) }.getOrNull()
            onState?.invoke(CaptureState.Captured(CaptureResult(file, uri, info)))
        }

    fun setStateListener(listener: ((CaptureState) -> Unit)?) {
        onState = listener
    }

    fun getCurrentCaptureOrNull(): CaptureResult? {
        val file = currentFile ?: return null
        val uri = currentUri ?: return null
        val info = runCatching { PelsImageInfoUtils.readImageInfo(file) }.getOrNull()
        return CaptureResult(file, uri, info)
    }

    fun startCapture() {
        val granted = ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchCameraInternal()
        else requestCameraPermission.launch(Manifest.permission.CAMERA)
    }

    private fun launchCameraInternal() {
        val file = createTempImageFile()
        val uri = FileProvider.getUriForFile(appContext, fileProviderAuthority, file)
        currentFile = file
        currentUri = uri
        takePicture.launch(uri)
    }

    private fun createTempImageFile(): File {
        val dir = tempDirProvider()
        val factory = fileFactory
        if (factory != null) {
            return PelsCameraFileUtils.prepareOutputFile(factory())
        }
        if (!dir.exists()) dir.mkdirs()
        return File.createTempFile(fileNameProvider(), ".jpg", dir)
    }
}

