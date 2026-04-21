package com.pels.mobile.frame.camera.upload

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

object PelsMultipartUploadUtils {
    /**
     * FileUpload.do 등 multipart 업로드용 파일 파트 생성 유틸.
     *
     * @param formFieldName 서버가 요구하는 파트명. (기본 "file")
     * @param contentType 기본 image/jpeg
     */
    fun createImagePart(
        file: File,
        formFieldName: String = "file",
        contentType: String = "image/jpeg",
    ): MultipartBody.Part {
        val body = file.asRequestBody(contentType.toMediaType())
        return MultipartBody.Part.createFormData(formFieldName, file.name, body)
    }
}

