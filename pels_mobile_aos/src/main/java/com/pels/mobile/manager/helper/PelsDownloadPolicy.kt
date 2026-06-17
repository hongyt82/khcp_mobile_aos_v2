package com.pels.mobile.manager.helper

/**
 * 다운로드(네트워크, 파일) 정책관련 설정 Config
 *
 * 주의: Retrofit/OkHttp의 connect/read/call timeout은 클라이언트 설정에 의존하며
 * 이 정책의 [overallTimeoutMs]는 다운로드 전체 작업에 대한 사항을 코루틴 레벨에서 설정하여 제한한다.
 * 왜냐면 문제가 발생하였을때 계속 대기할 수는 없기에
 */
data class PelsDownloadPolicy(
    /** 다운로드 전체 작업 상한. (네트워크 지연/무한 대기 방지용) */
    val overallTimeoutMs: Long = 300_000L,
    /** 실패 시 목적 파일/임시 파일 등 부분 파일을 정리할지 여부 */
    val deletePartialOnFailure: Boolean = true,
    /**
     * 목적 파일에 바로 쓰지 않고 임시 파일에 쓴 뒤 성공 시 rename으로 교체할지.
     * (부분 다운로드 파일이 성공 파일로 인지되는 것을 방지)
     */
    val useTempFile: Boolean = true,
    /** 파일 복사 버퍼 크기 */
    val bufferSizeBytes: Int = 8 * 1024,
)

