package com.pels.mobile.frame.bugreport

import android.content.Context
import android.util.Log
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors

/**
 * 앱 내부 에러 로그(PelsAppLog.e) 누적 저장소.
 *
 * - root: {filesDir}/bugReport/errorLogs/
 * - file: error_yyyy-MM-dd.log (append)
 * - max total: 100MB 초과 시 오래된 파일부터 자동 삭제
 */
object PelsErrorLogStore {
    private const val ROOT_DIR_NAME = "bugReport"
    private const val ERROR_LOG_DIR_NAME = "systemError"
    private const val MAX_TOTAL_BYTES: Long = 100L * 1024L * 1024L

    private val io = Executors.newSingleThreadExecutor { r ->
        // daemon thread로 두면 단말/상황에 따라 쓰기 작업이 유실될 수 있어 일반 스레드로 유지한다.
        Thread(r, "PelsErrorLogWriter")
    }

    private fun nowFormatted(pattern: String): String {
        val formatter = DateTimeFormatter.ofPattern(pattern)
        val zdt = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(ZoneId.systemDefault())
        return formatter.format(zdt)
    }

    fun getDir(context: Context): File {
        // 현재 날짜 디렉터리 (yyyy-MM-dd)
        val day = nowFormatted("yyyy-MM-dd")
        return getDirForDay(context, day)
    }

    fun getDirForDay(context: Context, yyyyMmDd: String): File {
        val root = File(context.filesDir, ROOT_DIR_NAME)
        val parent = File(root, ERROR_LOG_DIR_NAME)
        val dir = File(parent, yyyyMmDd)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun appendError(context: Context, tag: String, msg: String, tr: Throwable?) {
        val appCtx = context.applicationContext
        io.execute {
            try {
                val day = nowFormatted("yyyy-MM-dd")
                val dir = getDirForDay(appCtx, day)
                val file = File(dir, "error.log")
                val ts = nowFormatted("yyyy-MM-dd HH:mm:ss.SSS")
                val line = buildString {
                    append("[$ts] ")
                    append(tag)
                    append(": ")
                    append(msg)
                    append('\n')
                    if (tr != null) {
                        append(tr.stackTraceToString())
                        if (!endsWith("\n")) append('\n')
                    }
                }
                file.appendText(line, Charsets.UTF_8)
                trimToLimit(dir)
            } catch (t: Throwable) {
                // 파일 로그 저장 실패 시 원인 파악을 위해 Logcat에는 남긴다.
                Log.e("PelsErrorLogStore", "appendError failed: ${t.message}", t)
            }
        }
    }

    fun clearAll(context: Context): Boolean {
        val root = File(context.filesDir, ROOT_DIR_NAME)
        val systemErrorDir = File(root, ERROR_LOG_DIR_NAME)
        if (!systemErrorDir.exists()) return true
        return deleteRecursivelySafe(systemErrorDir)
    }

    fun getTotalBytes(context: Context): Long {
        val root = File(context.filesDir, ROOT_DIR_NAME)
        val systemErrorDir = File(root, ERROR_LOG_DIR_NAME)
        if (!systemErrorDir.exists() || !systemErrorDir.isDirectory) return 0L
        val dayDirs = systemErrorDir.listFiles()?.filter { it.isDirectory } ?: return 0L
        return dayDirs.sumOf { day ->
            day.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        }
    }

    private fun trimToLimit(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_TOTAL_BYTES) return

        for (f in files) {
            if (total <= MAX_TOTAL_BYTES) break
            val len = f.length()
            if (f.delete()) total -= len
        }
    }

    private fun deleteRecursivelySafe(target: File): Boolean {
        var ok = true
        if (target.isDirectory) {
            target.listFiles()?.forEach { child ->
                ok = deleteRecursivelySafe(child) && ok
            }
        }
        return try {
            target.delete() && ok
        } catch (_: Throwable) {
            false
        }
    }
}

