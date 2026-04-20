package com.pels.mobile.manager.helper

import android.app.Application
import android.content.Context
import android.os.SystemClock
import com.pels.mobile.utils.bugreport.PelsBugReportFeature
import com.pels.mobile.utils.bugreport.PelsBugReportStore
import java.io.File

/**
 * 다운로드 1회 실행에 대한 BugReport 트레이스 수집기.
 *
 * - 실행 로직과 로깅을 분리하기 위한 목적의 클래스
 * - BugReport가 OFF면 거의 no-op로 동작하도록 구성
 * - 성공/실패 시점에만 report 파일을 1개 생성한다.
 */
internal class PelsDownloadTrace(
    context: Context?,
    private val sourceUrl: String?,
    private val destFile: File,
    private val tmpFile: File,
    private val policy: PelsDownloadPolicy,
) {
    private val app: Application? = context as? Application
    private val enabled: Boolean = app?.let { PelsBugReportFeature.isEnabled(it) } == true
    private val t0: Long = SystemClock.elapsedRealtime()
    private val sb = StringBuilder(512)

    // progress snapshot (너무 많은 로그를 남기지 않기 위해 "마지막 상태"만 보관)
    private var lastDownloadedBytes: Long = 0L
    private var lastTotalBytes: Long = 0L
    private var lastProgressAtMs: Long = 0L

    fun mark(phase: String, extra: String? = null) {
        if (!enabled) return
        val now = SystemClock.elapsedRealtime()
        sb.appendLine("phase=$phase")
        sb.appendLine("elapsedMs=${now - t0}")
        if (!extra.isNullOrBlank()) {
            sb.appendLine(extra.trimEnd())
        }
        sb.appendLine("---")
    }

    fun updateProgress(downloadedBytes: Long, totalBytes: Long) {
        if (!enabled) return
        lastDownloadedBytes = downloadedBytes
        lastTotalBytes = totalBytes
        lastProgressAtMs = SystemClock.elapsedRealtime()
    }

    fun flushDone() {
        flush(title = "download.done", throwable = null)
    }

    fun flushFail(t: Throwable) {
        flush(title = "download.fail", throwable = t)
    }

    private fun flush(title: String, throwable: Throwable?) {
        val a = app ?: return
        if (!enabled) return
        val now = SystemClock.elapsedRealtime()

        val header = buildString {
            appendLine("url=${sourceUrl.orEmpty()}")
            appendLine("destFile=${destFile.absolutePath}")
            appendLine("tmpFile=${tmpFile.absolutePath}")
            appendLine("useTempFile=${policy.useTempFile}")
            appendLine("timeoutMs=${policy.overallTimeoutMs}")
            appendLine("bufferSizeBytes=${policy.bufferSizeBytes}")
            appendLine("destExists=${destFile.exists()}")
            appendLine("destSize=${runCatching { destFile.length() }.getOrDefault(-1L)}")
            appendLine("tmpExists=${tmpFile.exists()}")
            appendLine("tmpSize=${runCatching { tmpFile.length() }.getOrDefault(-1L)}")
            appendLine("lastDownloadedBytes=$lastDownloadedBytes")
            appendLine("lastTotalBytes=$lastTotalBytes")
            appendLine("lastProgressAtElapsedMs=${if (lastProgressAtMs > 0) (lastProgressAtMs - t0) else -1L}")
            appendLine("totalElapsedMs=${now - t0}")
        }

        val body = buildString {
            appendLine(header.trimEnd())
            appendLine()
            append(sb.toString().trimEnd())
            if (throwable != null) {
                appendLine()
                appendLine("exception=${throwable::class.java.name}")
                appendLine("message=${throwable.message.orEmpty()}")
                appendLine()
                append(throwable.stackTraceToString())
            }
            if (!endsWith("\n")) appendLine()
        }

        runCatching {
            PelsBugReportStore.writeTextReport(
                context = a,
                prefix = "etc_download",
                title = title,
                body = body
            )
        }
    }
}

