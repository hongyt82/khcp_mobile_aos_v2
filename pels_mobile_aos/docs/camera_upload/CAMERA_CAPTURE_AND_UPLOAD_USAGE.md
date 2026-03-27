# Camera Capture + Upload Guide

`com.pels.mobile.camera` 공용 모듈 기준으로, 현재 프로젝트에 반영된 카메라 촬영/업로드/업로드 결과 이미지 표시 흐름을 한 번에 정리한다.

이 문서만 보면 작업자가 바로 다음 작업을 진행할 수 있도록 **구성 요소**, **상태 흐름**, **테스트 화면 반영 범위**, **확장 포인트**를 포함한다.

---

## 1) 현재 반영 범위 (요약)

- 촬영 전용 컨트롤러: `PelsCameraCaptureUploader`
- 촬영+업로드 컨트롤러: `PelsCameraCaptureAndUploadController<R>`
- EXIF 회전 보정 디코더 공용화: `PelsImageDecodeUtils`
- 업로드 응답 `FILE_PATH` 로더 공용화: `PelsUploadedImageLoadUtils`
- 업로드 경로 로더 로그 태그/로그 추가:
  - 태그: `PelsLogTags.UPLOADED_IMAGE_LOADER`
  - 로거: `PelsAppLog`
- 테스트 화면 2곳에 업로드 이미지 미리보기 반영 완료:
  - `PelsTestFileUploadCameraActivity`
  - `PelsTestCameraCaptureAndUploadActivity`

---

## 2) 필수 전제 조건

### FileProvider

카메라 `TakePicture()`는 쓰기 가능한 Uri가 필요하므로 `FileProvider`가 필수다.

- `AndroidManifest.xml`
  - `<provider android:name="androidx.core.content.FileProvider" ...>`
  - `authorities="${applicationId}.fileprovider"`
- `res/xml/file_paths.xml`
  - `cache-path`, `external-cache-path`, `external-files-path` 중 최소 1개

프로젝트 기준 설정 위치:
- `pels_mobile_aos/src/main/res/xml/file_paths.xml`

---

## 3) 공용 구성 요소 상세

### A. `PelsCameraCaptureUploader` (촬영만 담당)

파일:
- `pels_mobile_aos/src/main/java/com/pels/mobile/camera/capture/PelsCameraCaptureUploader.kt`

역할:
- 카메라 권한 요청/체크
- 촬영 출력 파일 생성
- `FileProvider` Uri 생성
- `TakePicture()` 호출
- 촬영 결과를 상태 콜백으로 전달

핵심 상태:
- `PermissionDenied(permission)`
- `Captured(result: CaptureResult(file, uri, imageInfo))`
- `CaptureFailed(reason)`

포인트:
- `imageInfo`에 EXIF 회전 반영 정보 포함
  - `rawWidth/rawHeight`
  - `rotationDegrees`
  - `displayWidth/displayHeight`

---

### B. `PelsCameraCaptureAndUploadController<R>` (촬영 후 즉시 업로드)

파일:
- `pels_mobile_aos/src/main/java/com/pels/mobile/camera/upload/PelsCameraCaptureAndUploadController.kt`

역할:
- 내부에서 `PelsCameraCaptureUploader` 호출
- 촬영 성공 시 multipart 생성 후 업로드까지 진행
- 업로드 함수 주입 방식:
  - `upload: suspend (MultipartBody.Part) -> Result<R?>`

핵심 상태:
- `PermissionDenied`
- `CaptureFailed`
- `Captured(file, imageInfo)`
- `Uploading(file, uploadFile)`
- `Uploaded(file, uploadFile, response)`
- `UploadFailed(file, uploadFile, error)`

추가 포인트:
- `resizeOptions.enabled=true`면 업로드 전 리사이즈/압축 파일 생성
- 실제 업로드 파일은 `uploadFile`

---

### C. `PelsImageDecodeUtils` (디코딩 + EXIF 회전 보정 공용)

파일:
- `pels_mobile_aos/src/main/java/com/pels/mobile/camera/image/PelsImageDecodeUtils.kt`

제공 함수:
- `decodeBitmapFileWithExifRotation(file)`
- `decodeBitmapWithExifRotation(bytes)`
- `rotateBitmapByExif(bitmap, exif)`

용도:
- 업로드 결과 이미지든 로컬 파일이든, 회전 깨짐(90/180/270)을 일관되게 보정

---

### D. `PelsUploadedImageLoadUtils` (업로드 응답 경로 로더 공용)

파일:
- `pels_mobile_aos/src/main/java/com/pels/mobile/camera/image/PelsUploadedImageLoadUtils.kt`

제공 함수:
- `loadUploadedImageIntoView(scope, imageView, filePath, baseUrl, onLoadFailed)`

재사용성 설계:
- 특정 화면 바인딩에 종속되지 않도록 `ImageView`를 외부에서 주입
- `Activity`, `Fragment`, 공용 UI 컴포넌트에서 동일 사용 가능
- 로드 실패 처리 콜백(`onLoadFailed`) 주입 가능

`decodeUploadedPath` 내부 처리 순서:
1. `http://` / `https://` → 절대 URL 로드
2. `/...` → `baseUrl + filePath`
3. 그 외:
   - 로컬 파일 경로가 존재하면 로컬 fallback
   - 없으면 `baseUrl + "/" + filePath`

모든 디코딩은 `PelsImageDecodeUtils`를 사용해 EXIF 회전 보정 적용

---

## 4) 로깅 표준 (업로드 경로 로더)

태그 선언:
- 파일: `pels_mobile_aos/src/main/java/com/pels/mobile/config/PelsLogTags.kt`
- 태그: `UPLOADED_IMAGE_LOADER`

로깅 사용:
- `PelsUploadedImageLoadUtils`에서 `PelsAppLog` 사용
- 로그 포인트:
  - 로드 시작/성공/실패
  - `decodeUploadedPath` 진입
  - 케이스 분기별 로그
    - absolute_url
    - relative_path_with_slash
    - local_file_fallback
    - relative_path_without_slash
  - 예외 발생 시 stack trace 포함 에러 로그

---

## 5) 테스트 화면 반영 현황

### 5.1 `PelsTestFileUploadCameraActivity`

파일:
- `pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestFileUploadCameraActivity.kt`
- `pels_mobile_aos/src/main/res/layout/activity_test_file_upload_camera.xml`

반영 내용:
- 촬영 후 `imageInfo` 표기 (`IMAGE: raw=..., rot=..., display=...`)
- 업로드 후 `FILE_PATH` 텍스트 표기
- 하단 `ivUploadedPreview`에 업로드 이미지 로드
  - 공용 함수 `PelsUploadedImageLoadUtils.loadUploadedImageIntoView` 사용

### 5.2 `PelsTestCameraCaptureAndUploadActivity`

파일:
- `pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestCameraCaptureAndUploadActivity.kt`
- `pels_mobile_aos/src/main/res/layout/activity_test_camera_capture_and_upload.xml`

반영 내용:
- `State.Uploaded`에서 `FILE_PATH` 확보 후 공용 로더 호출
- 하단 `ivUploadedPreview` 추가 및 표시
- 시작/실패/재촬영 시 미리보기 초기화 처리

---

## 6) 바로 복붙 가능한 사용 패턴

```kotlin
PelsUploadedImageLoadUtils.loadUploadedImageIntoView(
    scope = viewLifecycleOwner.lifecycleScope, // 또는 lifecycleScope
    imageView = binding.ivUploadedPreview,
    filePath = response?.FILE_PATH,
    baseUrl = PelsApiConfig.baseUrl
) {
    Toast.makeText(requireContext(), "업로드 경로 이미지 로드 실패", Toast.LENGTH_SHORT).show()
}
```

---

## 7) Activity / Fragment 선언 예시

### 7.1 Activity 예시 (`PelsCameraCaptureAndUploadController` + 업로드 미리보기)

```kotlin
class SampleCaptureUploadActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySampleBinding
    private lateinit var controller: PelsCameraCaptureAndUploadController<PelsFileUploadResponse>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySampleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        controller = PelsCameraCaptureAndUploadController(
            appContext = applicationContext,
            caller = this,
            scope = lifecycleScope,
            formFieldName = "file",
            contentType = "image/jpeg",
            upload = { part -> PelsApiClient.sampleApi().fileUpload(part) }
        ).also { ctrl ->
            ctrl.setStateListener { state ->
                when (state) {
                    is PelsCameraCaptureAndUploadController.State.Uploaded -> {
                        val filePath = state.response?.FILE_PATH
                        PelsUploadedImageLoadUtils.loadUploadedImageIntoView(
                            scope = lifecycleScope,
                            imageView = binding.ivUploadedPreview,
                            filePath = filePath,
                            baseUrl = PelsApiConfig.baseUrl
                        ) {
                            Toast.makeText(this, "이미지 로드 실패", Toast.LENGTH_SHORT).show()
                        }
                    }
                    is PelsCameraCaptureAndUploadController.State.UploadFailed -> {
                        binding.ivUploadedPreview.setImageDrawable(null)
                    }
                    else -> Unit
                }
            }
        }

        binding.btnCaptureAndUpload.setOnClickListener {
            binding.ivUploadedPreview.setImageDrawable(null)
            controller.startCaptureAndUpload()
        }
    }
}
```

### 7.2 Fragment 예시 (`PelsCameraCaptureUploader` + 업로드 API 별도 호출)

```kotlin
class SampleCaptureFragment : Fragment(R.layout.fragment_sample_capture) {
    private var _binding: FragmentSampleCaptureBinding? = null
    private val binding get() = _binding!!

    private lateinit var uploader: PelsCameraCaptureUploader
    private var photoFile: File? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSampleCaptureBinding.bind(view)

        uploader = PelsCameraCaptureUploader(
            appContext = requireContext().applicationContext,
            caller = this
        ).also { ctrl ->
            ctrl.setStateListener { state ->
                when (state) {
                    is PelsCameraCaptureUploader.CaptureState.Captured -> {
                        photoFile = state.result.file
                        binding.ivPreview.setImageURI(state.result.uri)
                    }
                    else -> Unit
                }
            }
        }

        binding.btnCapture.setOnClickListener { uploader.startCapture() }

        binding.btnUpload.setOnClickListener {
            val file = photoFile ?: return@setOnClickListener
            viewLifecycleOwner.lifecycleScope.launch {
                val part = withContext(Dispatchers.IO) {
                    PelsMultipartUploadUtils.createImagePart(
                        file = file,
                        formFieldName = "file",
                        contentType = "image/jpeg"
                    )
                }
                val result = PelsApiClient.sampleApi().fileUpload(part)
                result.onSuccess { resp ->
                    PelsUploadedImageLoadUtils.loadUploadedImageIntoView(
                        scope = viewLifecycleOwner.lifecycleScope,
                        imageView = binding.ivUploadedPreview,
                        filePath = resp?.FILE_PATH,
                        baseUrl = PelsApiConfig.baseUrl
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
```

---

## 8) 작업자가 다음에 확장할 지점

- 대용량 이미지 메모리 최적화
  - 샘플링 디코드(`inSampleSize`) 옵션 추가
- EXIF flip/mirror 케이스 확장
  - 현재는 rotate(90/180/270) 중심
- 로더 옵션화
  - placeholder/error drawable 파라미터
  - timeout/retry 전략
- 테스트/운영 분리
  - 테스트 화면 토스트 중심, 운영 화면은 사용자 메시지 정책 분리 권장

---

## 9) 운영 체크리스트

- `file_paths.xml` / `FileProvider` 설정 확인
- 서버 multipart 파트명 확인 (`file` 고정인지)
- `FILE_PATH` 반환 형식 확인
  - 절대 URL인지
  - 상대 경로(`/...`)인지
  - 기타 문자열인지
- 디버그 로그 확인
  - `UPLOADED_IMAGE_LOADER` 태그로 분기/실패 원인 추적

