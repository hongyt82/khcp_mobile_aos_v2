package com.pels.mobile.api.module

import com.pels.mobile.api.base.PelsApiClientBase
import com.pels.mobile.api.base.PelsBaseApi
import com.pels.mobile.api.data.SampleItem
import com.pels.mobile.api.data.SamplePostRequest
import com.pels.mobile.api.data.SamplePostResponse
import com.pels.mobile.api.data.dto.response.PelsFileUploadResponse
import okhttp3.MultipartBody
import okhttp3.ResponseBody

/**
 * [PelsApiService] 견본 API를 사용하는 모듈.
 * GET(getItem, getItemList 등)·POST(createItem, uploadItem 등) 예시를 담당한다.
 * 새 API 연동 시 이 패턴을 참고한다.
 */
class PelsSampleApi : PelsBaseApi() {

    private val service get() = PelsApiClientBase.getMainService()

    /** GET 예시 1: Path 단건 조회 */
    suspend fun getItem(id: Int): Result<SampleItem?> = execute {
        service.getItem(id).execute()
    }

    /** GET 예시 2: Query 목록 조회 */
    suspend fun getItemList(
        type: String? = null,
        page: Int? = null,
        size: Int? = null
    ): Result<List<SampleItem>?> = execute {
        service.getItemList(type, page, size).execute()
    }

    /** GET 예시 3: Path + Query */
    suspend fun getListByCategory(category: String, sort: String? = null): Result<List<SampleItem>?> = execute {
        service.getListByCategory(category, sort).execute()
    }

    /** GET 예시 4: 스트리밍 다운로드 */
    suspend fun downloadItem(id: Int): Result<ResponseBody?> = execute {
        service.downloadItem(id).execute()
    }

    /** POST 예시 1: Body 요청/응답 */
    suspend fun createItem(request: SamplePostRequest): Result<SamplePostResponse?> = execute {
        service.createItem(request).execute()
    }

    /** POST 예시 2: Header + Body */
    suspend fun uploadItem(customId: String, request: SamplePostRequest): Result<SamplePostResponse?> = execute {
        service.uploadItem(customId, request).execute()
    }

    /** POST 예시 3: 응답 없음 */
    suspend fun executeAction(id: Int, request: SamplePostRequest): Result<Unit?> = execute {
        service.executeAction(id, request).execute()
    }

    /**
     * FileUpload.do 테스트용 업로드.
     *
     * - [multipartFile]은 `MultipartBody.Part.createFormData(...)`로 생성한다.
     * - host는 [PelsApiConfig.baseUrl]을 사용한다. (별도 10.53.0.21:8200 고정 사용 안 함)
     */
    suspend fun fileUpload(multipartFile: MultipartBody.Part): Result<PelsFileUploadResponse?> = execute {
        service.fileUpload(multipartFile).execute()
    }
}
