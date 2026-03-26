# Camera Capture + Upload Usage

`com.pels.mobile.camera` 패키지(하위 패키지 포함)의 공용 컨트롤러를 사용해 **카메라 촬영 → 파일 생성 → (옵션) 업로드**까지를
Activity/Fragment 어디서든 동일한 패턴으로 재사용하는 방법을 정리한다.

## 전제 조건

### 1) Manifest: FileProvider 등록

카메라 `TakePicture()`는 **쓰기 가능한 Uri**가 필요하므로 `FileProvider`가 필수다.

- `AndroidManifest.xml`:
  - `<provider android:name="androidx.core.content.FileProvider" ...>`
  - `authorities="${applicationId}.fileprovider"`
- `res/xml/file_paths.xml`:
  - `cache-path`, `external-cache-path`, `external-files-path` 중 1개 이상 필요

현재 프로젝트는 `pels_mobile_aos/src/main/res/xml/file_paths.xml`에 경로가 정의되어 있다.

---

## 공용 구성 요소

### A) `PelsCameraCaptureUploader` (촬영만)

- 파일: `pels_mobile_aos/src/main/java/com/pels/mobile/camera/capture/PelsCameraCaptureUploader.kt`
- 역할:
  - 카메라 권한 요청
  - 출력 파일 생성
  - `FileProvider` Uri 생성
  - `ActivityResultContracts.TakePicture()` 실행
  - 결과를 상태 콜백으로 전달

#### 상태 콜백

- `PermissionDenied(permission)`
- `Captured(result: CaptureResult(file, uri, imageInfo))`
- `CaptureFailed(reason)`

#### 파일명/경로 지정

촬영 결과가 저장될 파일은 아래 중 하나로 제어한다.

- **정확한 파일명/경로가 필요하면**: `fileFactory: (() -> File)?`
  - 내부에서 `PelsCameraFileUtils.prepareOutputFile(...)`로
    - 부모 디렉토리 자동 생성
    - 동일 이름 존재 시 `_1`, `_2` suffix 자동 부여
- **prefix 정도만 바꾸면 되면**: `fileNameProvider: () -> String` (temp prefix)

#### 이미지 width/height 얻기 (EXIF 회전 반영)

`Captured` 콜백에서 `result.imageInfo`로 바로 확인할 수 있다.

- `rawWidth/rawHeight`: 파일 자체 픽셀 크기 (회전 미반영)
- `rotationDegrees`: EXIF 회전값(0/90/180/270)
- `displayWidth/displayHeight`: 회전 반영 후 “표시 기준” 크기

---

### B) `PelsCameraCaptureAndUploadController<R>` (촬영+업로드 원샷)

- 파일: `pels_mobile_aos/src/main/java/com/pels/mobile/camera/upload/PelsCameraCaptureAndUploadController.kt`
- 역할:
  - 내부적으로 `PelsCameraCaptureUploader`를 사용해 촬영
  - 촬영 성공 시 즉시 업로드까지 진행
  - 업로드 로직은 `upload: suspend (MultipartBody.Part) -> Result<R?>`로 주입
  - (옵션) 업로드 전 리사이즈/압축은 `resizeOptions`로 제어

#### 상태 콜백

- `PermissionDenied(permission)`
- `CaptureFailed(reason)`
- `Captured(file, imageInfo)`
- `Uploading(file, uploadFile)`
- `Uploaded(file, uploadFile, response)`
- `UploadFailed(file, uploadFile, error)`

#### 업로드 전 리사이즈/압축 옵션

`resizeOptions: PelsImageResizeOptions`를 사용한다.

- `enabled=false` (기본): 원본 그대로 업로드
- `enabled=true`: 업로드 전에 JPEG 리사이즈/압축 파일을 생성해 업로드
  - EXIF 회전 반영 후 `maxWidth/maxHeight`를 넘지 않도록 축소
  - `jpegQuality` 적용
  - 이때 `State.Uploading`/`Uploaded`에 전달되는 `uploadFile`이 업로드 실제 파일이다.

---

## Activity에서 사용하기

### 1) 촬영만 (`PelsCameraCaptureUploader`)

```kotlin
class MyActivity : AppCompatActivity() {
  private lateinit var uploader: com.pels.mobile.camera.capture.PelsCameraCaptureUploader

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    uploader = com.pels.mobile.camera.capture.PelsCameraCaptureUploader(
      appContext = applicationContext,
      caller = this,
      fileFactory = {
        val dir = externalCacheDir ?: cacheDir
        val base = com.pels.mobile.camera.file.PelsCameraFileUtils.sanitizeBaseName("DOC_12345").ifBlank { "PELS_IMG" }
        com.pels.mobile.camera.file.PelsCameraFileUtils.prepareOutputFile(File(dir, "$base.jpg"))
      }
    ).also { ctrl ->
      ctrl.setStateListener { state ->
        when (state) {
          is PelsCameraCaptureUploader.CaptureState.Captured -> {
            val file = state.result.file
            val uri = state.result.uri
            val info = state.result.imageInfo
            // 예: display size
            // info?.displayWidth, info?.displayHeight, info?.rotationDegrees
            // 미리보기/다음 처리
          }
          is PelsCameraCaptureUploader.CaptureState.PermissionDenied -> { /* 안내 */ }
          is PelsCameraCaptureUploader.CaptureState.CaptureFailed -> { /* 안내 */ }
          else -> Unit
        }
      }
    }
  }

  fun onClickCapture() {
    uploader.startCapture()
  }
}
```

### 2) 촬영+업로드 (`PelsCameraCaptureAndUploadController`)

```kotlin
class MyActivity : AppCompatActivity() {
  private lateinit var controller: com.pels.mobile.camera.upload.PelsCameraCaptureAndUploadController<PelsFileUploadResponse>

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    controller = com.pels.mobile.camera.upload.PelsCameraCaptureAndUploadController(
      appContext = applicationContext,
      caller = this,
      scope = lifecycleScope,
      // 업로드 전 리사이즈가 필요하면 enabled=true로 설정
      // resizeOptions = PelsImageResizeOptions(enabled = true, maxWidth = 1280, maxHeight = 1280, jpegQuality = 85),
      fileFactory = {
        val dir = externalCacheDir ?: cacheDir
        val base = com.pels.mobile.camera.file.PelsCameraFileUtils.sanitizeBaseName("WORK_20260326").ifBlank { "PELS_IMG" }
        com.pels.mobile.camera.file.PelsCameraFileUtils.prepareOutputFile(File(dir, "$base.jpg"))
      },
      upload = { part ->
        // 예: FileUpload.do (sampleApi)
        PelsApiClient.sampleApi().fileUpload(part)
      }
    ).also { ctrl ->
      ctrl.setStateListener { state ->
        when (state) {
          is PelsCameraCaptureAndUploadController.State.Captured -> {
            // 촬영 직후 이미지 크기 확인
            val info = state.imageInfo
          }
          is PelsCameraCaptureAndUploadController.State.Uploading -> {
            // 업로드 실제 파일 = state.uploadFile (리사이즈 enabled 시 원본과 다를 수 있음)
          }
          is PelsCameraCaptureAndUploadController.State.Uploaded -> {
            val uploadedPath = state.response?.FILE_PATH
            val uploadFileUsed = state.uploadFile
          }
          is PelsCameraCaptureAndUploadController.State.UploadFailed -> { /* 에러 */ }
          else -> Unit
        }
      }
    }
  }

  fun onClickCaptureAndUpload() {
    controller.startCaptureAndUpload()
  }
}
```

---

## Fragment에서 사용하기

Fragment도 `ActivityResultCaller`를 구현하므로 동일하게 구성할 수 있다.

### 1) 촬영만 (`PelsCameraCaptureUploader`)

```kotlin
class MyFragment : Fragment() {
  private lateinit var uploader: com.pels.mobile.camera.capture.PelsCameraCaptureUploader

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    uploader = com.pels.mobile.camera.capture.PelsCameraCaptureUploader(
      appContext = requireContext().applicationContext,
      caller = this,
    )
    uploader.setStateListener { state ->
      when (state) {
        is PelsCameraCaptureUploader.CaptureState.Captured -> {
          // state.result.file / state.result.uri
        }
        else -> Unit
      }
    }
  }

  fun onClickCapture() {
    uploader.startCapture()
  }
}
```

### 2) 촬영+업로드 (`PelsCameraCaptureAndUploadController`)

```kotlin
class MyFragment : Fragment() {
  private lateinit var controller: com.pels.mobile.camera.upload.PelsCameraCaptureAndUploadController<PelsFileUploadResponse>

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    controller = com.pels.mobile.camera.upload.PelsCameraCaptureAndUploadController(
      appContext = requireContext().applicationContext,
      caller = this,
      scope = viewLifecycleOwner.lifecycleScope,
      // resizeOptions = PelsImageResizeOptions(enabled = true, maxWidth = 1280, maxHeight = 1280, jpegQuality = 85),
      upload = { part -> PelsApiClient.sampleApi().fileUpload(part) }
    )
    controller.setStateListener { state ->
      when (state) {
        is PelsCameraCaptureAndUploadController.State.Uploaded -> {
          val path = state.response?.FILE_PATH
        }
        else -> Unit
      }
    }
  }

  fun onClickCaptureAndUpload() {
    controller.startCaptureAndUpload()
  }
}
```

---

## 팁/운영 기준

- **파일명 통제는 `fileFactory` 권장**: 업무 규칙(문서번호/사용자ID/날짜)을 포함시키기 쉽다.
- **충돌 방지/디렉토리 생성은 `com.pels.mobile.camera.file.PelsCameraFileUtils.prepareOutputFile` 사용**: 테스트/실서버 모두 안정적.
- **이미지 크기 필요 시 `imageInfo` 사용**: EXIF 회전 반영 display size까지 제공한다.
- **업로드 최적화(용량/속도)**: `resizeOptions.enabled=true`로 리사이즈/압축 후 업로드한다.
- **multipart 파트명**은 서버 규격에 따라 다를 수 있다.
  - 현재 `FileUpload.do` 테스트는 `"file"` 파트명을 사용한다.
  - 변경 필요 시 업로더에서 `PelsMultipartUploadUtils.createImagePart(... formFieldName=...)`를 조정한다.

