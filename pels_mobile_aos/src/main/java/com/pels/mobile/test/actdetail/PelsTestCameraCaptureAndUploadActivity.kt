package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.pels.mobile.R
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.response.PelsFileUploadResponse
import com.pels.mobile.api.retrofit.config.PelsApiConfig
import com.pels.mobile.camera.file.PelsCameraFileUtils
import com.pels.mobile.camera.image.PelsUploadedImageLoadUtils
import com.pels.mobile.camera.upload.PelsCameraCaptureAndUploadController
import com.pels.mobile.databinding.ActivityTestCameraCaptureAndUploadBinding
import com.pels.mobile.test.PelsTestBaseActivity
import java.io.File

/**
 * PelsCameraCaptureAndUploadController 테스트:
 * 1) 촬영 → 2) 즉시 업로드(FileUpload.do) → 3) FILE_PATH 확인
 */
class PelsTestCameraCaptureAndUploadActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestCameraCaptureAndUploadBinding
    private lateinit var controller: PelsCameraCaptureAndUploadController<PelsFileUploadResponse>

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestCameraCaptureAndUploadBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_camera_capture_and_upload))

        controller = PelsCameraCaptureAndUploadController(
            appContext = applicationContext,
            caller = this,
            scope = lifecycleScope,
            formFieldName = "file",
            contentType = "image/jpeg",
            fileFactory = {
                val raw = binding.etFileName.text?.toString().orEmpty()
                val safe = PelsCameraFileUtils.sanitizeBaseName(raw)
                val dir = externalCacheDir ?: cacheDir
                val base = if (safe.isNotBlank()) safe else "PELS_IMG"
                PelsCameraFileUtils.prepareOutputFile(File(dir, "${base}.jpg"))
            },
            upload = { part -> PelsApiClient.sampleApi().fileUpload(part) }
        ).also { ctrl ->
            ctrl.setStateListener { state ->
                when (state) {
                    is PelsCameraCaptureAndUploadController.State.PermissionDenied -> {
                        binding.progress.visibility = android.view.View.GONE
                        binding.tvStatus.text = "STATUS: permission denied (${state.permission})"
                        Toast.makeText(this, "카메라 권한이 필요합니다.", Toast.LENGTH_SHORT).show()
                    }

                    is PelsCameraCaptureAndUploadController.State.CaptureFailed -> {
                        binding.progress.visibility = android.view.View.GONE
                        binding.tvStatus.text = "STATUS: capture failed (${state.reason ?: "-"})"
                        Toast.makeText(this, "촬영 실패", Toast.LENGTH_SHORT).show()
                    }

                    is PelsCameraCaptureAndUploadController.State.Captured -> {
                        binding.tvLocalPath.text = "LOCAL: ${state.file.absolutePath}"
                        binding.tvStatus.text = "STATUS: captured"
                        binding.ivUploadedPreview.setImageDrawable(null)
                        val info = state.imageInfo
                        binding.tvImageInfo.text = if (info == null) {
                            "IMAGE: -"
                        } else {
                            "IMAGE: raw=${info.rawWidth}x${info.rawHeight}, rot=${info.rotationDegrees}, display=${info.displayWidth}x${info.displayHeight}"
                        }
                    }

                    is PelsCameraCaptureAndUploadController.State.Uploading -> {
                        binding.progress.visibility = android.view.View.VISIBLE
                        binding.tvStatus.text = "STATUS: uploading…"
                    }

                    is PelsCameraCaptureAndUploadController.State.Uploaded -> {
                        binding.progress.visibility = android.view.View.GONE
                        binding.tvStatus.text = "STATUS: uploaded"
                        val path = state.response?.FILE_PATH
                        binding.tvUploadedUrl.text = "UPLOADED: ${path ?: "-"}"
                        PelsUploadedImageLoadUtils.loadUploadedImageIntoView(
                            scope = lifecycleScope,
                            imageView = binding.ivUploadedPreview,
                            filePath = path,
                            baseUrl = PelsApiConfig.baseUrl
                        ) {
                            Toast.makeText(
                                this@PelsTestCameraCaptureAndUploadActivity,
                                "업로드 경로 이미지 로드 실패",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        Toast.makeText(this, "업로드 성공", Toast.LENGTH_SHORT).show()
                    }

                    is PelsCameraCaptureAndUploadController.State.UploadFailed -> {
                        binding.progress.visibility = android.view.View.GONE
                        binding.tvStatus.text = "STATUS: upload failed (${state.error.message ?: "unknown"})"
                        binding.tvUploadedUrl.text = "UPLOADED: 실패"
                        binding.ivUploadedPreview.setImageDrawable(null)
                        Toast.makeText(this, "업로드 실패", Toast.LENGTH_SHORT).show()
                    }

                    else -> Unit
                }
            }
        }

        binding.btnCaptureAndUpload.setOnClickListener {
            binding.tvStatus.text = "STATUS: start"
            binding.tvLocalPath.text = getString(R.string.test_camera_capture_and_upload_local_path_placeholder)
            binding.tvImageInfo.text = getString(R.string.test_camera_capture_and_upload_image_info_placeholder)
            binding.tvUploadedUrl.text = getString(R.string.test_camera_capture_and_upload_uploaded_url_placeholder)
            binding.ivUploadedPreview.setImageDrawable(null)
            controller.startCaptureAndUpload()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

