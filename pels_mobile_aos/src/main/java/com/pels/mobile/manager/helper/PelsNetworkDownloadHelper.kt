package com.pels.mobile.manager.helper

import android.content.Context
import android.os.SystemClock
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import kotlinx.coroutines.withTimeout
import okhttp3.ResponseBody
import java.io.File
import java.io.IOException

/**
 * 네트워크 다운로드 공용 실행기.
 *
 * - ViewModel에서 다운로드 정책(타임아웃/부분파일/버퍼) 을 분리
 * - 다운로드 실패 시 부분 파일 정리
 * - 진행률 콜백 제공
 * - 네트워크 재시도는 이미 PelsApiDispatcher 에서 하고 있기 때문에 따로는 없다.
 * - 네트워크 호출 자체의 재시도/타임아웃(connect/read)은 API 클라이언트(OkHttp/Retrofit) 설정에 위임한다.
 * - 이 헬퍼는 전체 작업 시간을 [PelsDownloadPolicy.overallTimeoutMs]로 제한한다 왜냐고 안되면 계속 기다릴것인가 그건 아님.
 */
object PelsNetworkDownloadHelper {

    data class Progress(
        val downloadedBytes: Long,
        val totalBytes: Long,
    )

    /**
     * [fetchBody]로 받은 [ResponseBody]를 [destFile]에 저장한다.
     *
     * @param fetchBody 네트워크 호출. 성공 시 ResponseBody를 반환해야 한다.
     * @param onProgress totalBytes가 0 이하이면 진행률 계산 불가(unknown)로 보고 totalBytes=0으로 전달한다.
     */
    suspend fun downloadToFile(
        destFile: File,
        policy: PelsDownloadPolicy = PelsDownloadPolicy(),
        fetchBody: suspend () -> ResponseBody,
        onProgress: ((Progress) -> Unit)? = null,
        bugReportContext: Context? = null,
        sourceUrl: String? = null,
    ) {
        require(policy.bufferSizeBytes >= 1024) { "bufferSizeBytes too small" }

        destFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        // temp 임시 파일을 사용한다. .part
        // 현재의 부분을 사용하는 이유는 중간에 다운로드를 받다가 실패하는 경우 완전한 파일이 아닌데 남는 경우의 처리
        val tmpFile = if (policy.useTempFile) {
            File(destFile.parentFile ?: destFile.absoluteFile.parentFile, "${destFile.name}.part")
        } else {
            destFile
        }

        // Download Log Trace Start
        val trace = PelsDownloadTrace(
            context = bugReportContext,
            sourceUrl = sourceUrl,
            destFile = destFile,
            tmpFile = tmpFile,
            policy = policy
        )
        trace.mark(
            phase = "start",
            extra = buildString {
                appendLine("action=downloadToFile")
            }
        )

        try {
            // 이전 실패/강제종료로 남아있는 .part가 있으면 시작 시점에 정리한다.
            // (동일 dest에 대해 "length > 0 라서 성공으로 오인"되는 케이스를 줄이기 위한 안전장치)
            if (policy.useTempFile && tmpFile.exists()) {
                runCatching { tmpFile.delete() }
            }

            withTimeout(policy.overallTimeoutMs) {
                // 실제 수행 시작
                trace.mark(phase = "fetch_begin")

                val body = fetchBody()
                body.use { b ->
                    val total = runCatching { b.contentLength() }.getOrDefault(-1L)
                    val totalSafe = if (total > 0) total else 0L
                    val contentType = b.contentType()?.toString()
                    var downloaded = 0L

                    PelsAppLog.d(
                        PelsLogTags.DOC_DOWNLOAD,
                        buildString {
                            append("fetch_ok ")
                            append("sourceUrl=").append(sourceUrl ?: "null")
                            append(" destFile=").append(destFile.name)
                            append(" contentType=").append(contentType ?: "null")
                            append(" contentLength(raw)=").append(total)
                            append(" totalBytes(forProgress)=").append(totalSafe)
                            if (total <= 0) {
                                append(" [WARN: Content-Length 없음 → 퍼센트 진행률 계산 불가]")
                            }
                        }
                    )

                    // 실제 성공 완료
                    trace.mark(
                        phase = "fetch_ok",
                        extra = "contentLength=$total contentType=$contentType"
                    )

                    b.byteStream().use { input ->
                        tmpFile.outputStream().use { output ->
                            val buffer = ByteArray(policy.bufferSizeBytes)

                            var lastSnapshotAtMs = SystemClock.elapsedRealtime()

                            var lastProgressLogAtMs = SystemClock.elapsedRealtime()
                            var lastLoggedPercent = -1

                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                downloaded += read.toLong()
                                onProgress?.invoke(Progress(downloaded, totalSafe))

                                val now = SystemClock.elapsedRealtime()
                                // 진행 상태는 15초 단위로 스냅샷 갱신 (파일 생성 안함)
                                if (now - lastSnapshotAtMs >= 15_000L) {
                                    lastSnapshotAtMs = now
                                    trace.updateProgress(
                                        downloadedBytes = downloaded,
                                        totalBytes = totalSafe
                                    )
                                }

                                // Content-Length 디버그: 5초마다 또는 10% 단위로 스냅샷
                                val shouldLogProgress = when {
                                    totalSafe <= 0 -> now - lastProgressLogAtMs >= 5_000L
                                    else -> {
                                        val percent = ((downloaded * 100) / totalSafe).toInt()
                                        percent != lastLoggedPercent && (percent % 10 == 0 || percent >= 99)
                                    }
                                }
                                if (shouldLogProgress) {
                                    lastProgressLogAtMs = now
                                    if (totalSafe > 0) {
                                        lastLoggedPercent = ((downloaded * 100) / totalSafe).toInt()
                                    }
                                    PelsAppLog.d(
                                        PelsLogTags.DOC_DOWNLOAD,
                                        "streaming downloaded=$downloaded totalBytes=$totalSafe " +
                                                "contentLength(raw)=$total " +
                                                (if (totalSafe > 0) "percent=$lastLoggedPercent%" else "[no Content-Length]")
                                    )
                                }
                            }

                            PelsAppLog.d(
                                PelsLogTags.DOC_DOWNLOAD,
                                "stream_done downloaded=$downloaded contentLength(raw)=$total " +
                                        "totalBytes=$totalSafe destFile=${destFile.name} " +
                                        (if (totalSafe > 0 && downloaded != totalSafe) {
                                            "[WARN: downloaded != contentLength]"
                                        } else if (totalSafe <= 0) {
                                            "[INFO: Content-Length 없이 완료, actualSize=$downloaded]"
                                        } else {
                                            "[OK]"
                                        })
                            )
                        }
                    }
                }
            }

            // 성공 시 destFile로 파일 병합
            if (policy.useTempFile) {
                // renameTo는 실패할 수 있어, 우선 기존 파일 삭제 후 rename 시도
                if (destFile.exists()) destFile.delete()
                val renamed = tmpFile.renameTo(destFile)
                if (!renamed) {
                    // rename 실패 시 copy + delete fallback
                    tmpFile.copyTo(destFile, overwrite = true)
                    tmpFile.delete()
                }
            }

            trace.mark(
                phase = "done",
                extra = "destSize=${destFile.length()}"
            )
            trace.flushDone()
        } catch (e: Throwable) {
            trace.mark(phase = "fail")
            trace.flushFail(e)

            if (policy.deletePartialOnFailure) {
                // 다운로드 받다가 실패나는 경우 삭제
                // tmpFile (다운로드 상황에서의 임시 파일) 삭제
                runCatching { tmpFile.delete() }
                // destFile (실제 대상 파일도 동반 삭제)
                if (policy.useTempFile) runCatching { destFile.delete() }
            }
            // withTimeout은 CancellationException을 던지므로 그대로 전파
            throw e
        }
    }

    /**
     * Result(ResponseBody) 형태 API를 위한 어댑터.
     * - 실패 Result거나 body가 null이면 예외를 던져 상위에서 동일하게 처리할 수 있게 한다.
     */
    suspend fun downloadToFileFromResult(
        destFile: File,
        policy: PelsDownloadPolicy = PelsDownloadPolicy(),
        fetch: suspend () -> Result<ResponseBody?>,
        onProgress: ((Progress) -> Unit)? = null,
        bugReportContext: Context? = null,
        sourceUrl: String? = null,
    ) {
        downloadToFile(
            destFile = destFile,
            policy = policy,
            fetchBody = {
                val r = fetch()
                if (!r.isSuccess) {
                    throw (r.exceptionOrNull() ?: IOException("download failed"))
                }
                r.getOrNull() ?: throw IOException("download body null")
            },
            onProgress = onProgress,
            bugReportContext = bugReportContext,
            sourceUrl = sourceUrl,
        )
    }
}

