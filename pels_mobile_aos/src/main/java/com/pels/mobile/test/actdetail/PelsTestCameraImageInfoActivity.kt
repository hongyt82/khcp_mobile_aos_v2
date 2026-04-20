package com.pels.mobile.test.actdetail

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.lifecycleScope
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestCameraImageInfoBinding
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.utils.camera.capture.PelsCameraCaptureUploader
import com.pels.mobile.utils.camera.file.PelsCameraFileUtils
import com.pels.mobile.utils.camera.image.PelsImageInfo
import com.pels.mobile.utils.camera.image.PelsImageInfoUtils
import com.pels.mobile.utils.camera.image.PelsImageResizeOptions
import com.pels.mobile.utils.camera.image.PelsImageResizeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * 카메라 촬영 → 미리보기 + 하단에 원본/서버 업로드용 가공본([PelsImageResizeUtils.resizeJpegForServerUpload]) 메타 정보 표시.
 * 업로드 API는 호출하지 않는다.
 */
class PelsTestCameraImageInfoActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestCameraImageInfoBinding
    private lateinit var camera: PelsCameraCaptureUploader
    private var photoFile: File? = null
    private var preparedFile: File? = null

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestCameraImageInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_camera_image_info))

        camera = PelsCameraCaptureUploader(
            appContext = applicationContext,
            caller = this,
            fileFactory = {
                val raw = binding.etFileName.text?.toString().orEmpty()
                val safe = PelsCameraFileUtils.sanitizeBaseName(raw)
                val dir = externalCacheDir ?: cacheDir
                val base = if (safe.isNotBlank()) safe else "PELS_IMG_INFO"
                PelsCameraFileUtils.prepareOutputFile(File(dir, "${base}.jpg"))
            }
        ).also { ctrl ->
            ctrl.setStateListener { state ->
                when (state) {
                    is PelsCameraCaptureUploader.CaptureState.PermissionDenied -> {
                        Toast.makeText(this, "카메라 권한이 필요합니다.", Toast.LENGTH_SHORT).show()
                    }

                    is PelsCameraCaptureUploader.CaptureState.Captured -> {
                        val file = state.result.file
                        val uri = state.result.uri
                        val info = state.result.imageInfo
                        photoFile = file
                        preparedFile?.delete()
                        preparedFile = null

                        binding.ivPreview.setImageURI(uri)
                        binding.tvCaptureBlock.text = formatCaptureBlock(file, info)
                        binding.tvPreparedBlock.text =
                            getString(R.string.test_camera_image_info_prepared_working)
                        binding.ivPreparedPreview.setImageDrawable(null)
                        binding.progressPrepared.visibility = View.VISIBLE

                        lifecycleScope.launch { runPreparedPipeline(file) }
                    }

                    is PelsCameraCaptureUploader.CaptureState.CaptureFailed -> {
                        Toast.makeText(this, "촬영 실패", Toast.LENGTH_SHORT).show()
                    }

                    else -> Unit
                }
            }
        }

        binding.btnTakePhoto.setOnClickListener {
            camera.startCapture()
        }
    }

    private suspend fun runPreparedPipeline(captureFile: File) {
        val prepared = try {
            withContext(Dispatchers.IO) {
                val parent = captureFile.parentFile ?: captureFile.absoluteFile.parentFile
                val out = PelsCameraFileUtils.prepareOutputFile(
                    File(parent, "UP_${captureFile.nameWithoutExtension}.jpg")
                )
                PelsImageResizeUtils.resizeJpegForServerUpload(
                    inputFile = captureFile,
                    outputFile = out,
                )
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                binding.progressPrepared.visibility = View.GONE
                binding.tvPreparedBlock.text = getString(
                    R.string.test_camera_image_info_prepared_error,
                    e.message ?: e.javaClass.simpleName
                )
            }
            return
        }

        preparedFile = prepared
        val pInfo = withContext(Dispatchers.IO) { PelsImageInfoUtils.readImageInfo(prepared) }

        withContext(Dispatchers.Main) {
            binding.progressPrepared.visibility = View.GONE
            uriForAppFile(prepared)?.let { binding.ivPreparedPreview.setImageURI(it) }
            binding.tvPreparedBlock.text = formatPreparedBlock(prepared, pInfo)
        }
    }

    private fun uriForAppFile(file: File): Uri? = runCatching {
        FileProvider.getUriForFile(
            this,
            "${applicationContext.packageName}.fileprovider",
            file
        )
    }.getOrNull()

    private fun formatCaptureBlock(file: File, info: PelsImageInfo?): String {
        val sb = StringBuilder()
        sb.appendLine(getString(R.string.test_camera_image_info_label_original))
        sb.appendLine(getString(R.string.test_camera_image_info_path, file.absolutePath))
        sb.appendLine(getString(R.string.test_camera_image_info_size, formatBytes(file.length())))
        if (info == null) {
            sb.append(getString(R.string.test_camera_image_info_meta_failed))
        } else {
            sb.appendLine(
                getString(
                    R.string.test_camera_image_info_raw_rot_display,
                    info.rawWidth,
                    info.rawHeight,
                    info.rotationDegrees,
                    info.displayWidth,
                    info.displayHeight
                )
            )
            sb.append(
                getString(
                    R.string.test_camera_image_info_exif_orientation,
                    readExifOrientationRaw(file)
                )
            )
        }
        return sb.toString().trimEnd()
    }

    private fun formatPreparedBlock(file: File, info: PelsImageInfo?): String {
        val maxB = PelsImageResizeOptions.DEFAULT_UPLOAD_MAX_BYTES
        val under = file.length() <= maxB
        val sb = StringBuilder()
        sb.appendLine(getString(R.string.test_camera_image_info_label_prepared))
        sb.appendLine(getString(R.string.test_camera_image_info_policy_line, formatBytes(maxB)))
        sb.appendLine(getString(R.string.test_camera_image_info_path, file.absolutePath))
        sb.appendLine(getString(R.string.test_camera_image_info_size, formatBytes(file.length())))
        sb.appendLine(
            getString(
                R.string.test_camera_image_info_under_limit,
                if (under) getString(R.string.test_camera_image_info_yes) else getString(R.string.test_camera_image_info_no)
            )
        )
        if (info == null) {
            sb.append(getString(R.string.test_camera_image_info_meta_failed))
        } else {
            sb.appendLine(
                getString(
                    R.string.test_camera_image_info_raw_rot_display,
                    info.rawWidth,
                    info.rawHeight,
                    info.rotationDegrees,
                    info.displayWidth,
                    info.displayHeight
                )
            )
            sb.append(
                getString(
                    R.string.test_camera_image_info_exif_orientation,
                    readExifOrientationRaw(file)
                )
            )
        }
        return sb.toString().trimEnd()
    }

    private fun readExifOrientationRaw(file: File): String = runCatching {
        val exif = ExifInterface(file.absolutePath)
        val v = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_UNDEFINED
        )
        v.toString()
    }.getOrDefault("-")

    private fun formatBytes(len: Long): String = when {
        len < 1024L -> "${len} B"
        len < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", len / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", len / 1024.0 / 1024.0)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
