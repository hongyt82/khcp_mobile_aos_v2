package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.pels.mobile.R
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.retrofit.config.PelsApiConfig
import com.pels.mobile.utils.camera.capture.PelsCameraCaptureUploader
import com.pels.mobile.utils.camera.file.PelsCameraFileUtils
import com.pels.mobile.utils.camera.image.PelsImageResizeUtils
import com.pels.mobile.utils.camera.image.PelsUploadedImageLoadUtils
import com.pels.mobile.utils.camera.upload.PelsMultipartUploadUtils
import com.pels.mobile.databinding.ActivityTestFileUploadCameraBinding
import com.pels.mobile.test.PelsTestBaseActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 카메라 인텐트로 촬영한 이미지를 FileUpload.do로 업로드하고,
 * 응답 FILE_PATH(URL/경로)를 확인하는 테스트 액티비티.
 */
class PelsTestFileUploadCameraActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestFileUploadCameraBinding

    private lateinit var camera: PelsCameraCaptureUploader
    private var photoFile: File? = null

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestFileUploadCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_file_upload_camera))

        camera = PelsCameraCaptureUploader(
            appContext = applicationContext,
            caller = this,
            fileFactory = {
                val raw = binding.etFileName.text?.toString().orEmpty()
                val safe = PelsCameraFileUtils.sanitizeBaseName(raw)
                val dir = externalCacheDir ?: cacheDir
                val base = if (safe.isNotBlank()) safe else "PELS_IMG"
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
                        binding.ivPreview.setImageURI(uri)
                        binding.tvLocalPath.text = "LOCAL: ${file.absolutePath}"
                        binding.tvImageInfo.text = if (info == null) {
                            "IMAGE: -"
                        } else {
                            "IMAGE: raw=${info.rawWidth}x${info.rawHeight}, rot=${info.rotationDegrees}, display=${info.displayWidth}x${info.displayHeight}"
                        }
                        binding.tvUploadedUrl.text =
                            getString(R.string.test_file_upload_camera_uploaded_url_placeholder)
                        binding.ivUploadedPreview.setImageDrawable(null)
                        binding.btnUpload.isEnabled = true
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
        binding.btnUpload.setOnClickListener {
            uploadCurrentPhoto()
        }
    }

    private fun uploadCurrentPhoto() {
        val file = photoFile
        if (file == null || !file.exists() || file.length() <= 0) {
            Toast.makeText(this, "업로드할 사진이 없습니다. 먼저 촬영하세요.", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progress.visibility = android.view.View.VISIBLE
        binding.btnUpload.isEnabled = false

        lifecycleScope.launch {
            val part = withContext(Dispatchers.IO) {
                // 서버 규격: 4MB 이하·EXIF orientation 정규(0) 등은 업로드 직전 가공으로 맞춤
                val parent = file.parentFile ?: file.absoluteFile.parentFile
                val uploadFile = PelsCameraFileUtils.prepareOutputFile(
                    File(parent, "UP_${file.nameWithoutExtension}.jpg")
                )
                PelsImageResizeUtils.resizeJpegForServerUpload(
                    inputFile = file,
                    outputFile = uploadFile,
                )
                // 서버 파트명이 다르면 "file"을 서버 규격에 맞게 변경 필요
                PelsMultipartUploadUtils.createImagePart(
                    file = uploadFile,
                    formFieldName = "file",
                    contentType = "image/jpeg"
                )
            }

            val result = PelsApiClient.sampleApi().fileUpload(part)

            withContext(Dispatchers.Main) {
                binding.progress.visibility = android.view.View.GONE
                binding.btnUpload.isEnabled = true

                result.fold(
                    onSuccess = { resp ->
                        val path = resp?.FILE_PATH
                        binding.tvUploadedUrl.text = "UPLOADED: ${path ?: "-"}"
                        PelsUploadedImageLoadUtils.loadUploadedImageIntoView(
                            scope = lifecycleScope,
                            imageView = binding.ivUploadedPreview,
                            filePath = path,
                            baseUrl = PelsApiConfig.baseUrl
                        ) {
                            Toast.makeText(
                                this@PelsTestFileUploadCameraActivity,
                                "업로드 경로 이미지 로드 실패",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        Toast.makeText(
                            this@PelsTestFileUploadCameraActivity,
                            "업로드 성공",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onFailure = { e ->
                        binding.tvUploadedUrl.text = "UPLOADED: 실패 (${e.message ?: "unknown"})"
                        binding.ivUploadedPreview.setImageDrawable(null)
                        Toast.makeText(
                            this@PelsTestFileUploadCameraActivity,
                            "업로드 실패",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

