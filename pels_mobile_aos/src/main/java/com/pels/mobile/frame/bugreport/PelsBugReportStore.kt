package com.pels.mobile.frame.bugreport

import android.content.Context
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * bugReport 로컬 저장소.
 *
 * - base: {filesDir}/bugReport/
 * - type dir: crash / anr / etc
 * - date dir: yyyy-MM-dd
 * - report file: 중복 방지 파일명 (timestamp + uuid)
 */
object PelsBugReportStore {
    private const val ROOT_DIR_NAME = "bugReport"
    private const val TYPE_CRASH = "crash"
    private const val TYPE_ANR = "anr"
    private const val TYPE_ETC = "etc"

    private fun nowFormatted(pattern: String): String {
        val formatter = DateTimeFormatter.ofPattern(pattern)
        val zdt = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(ZoneId.systemDefault())
        return formatter.format(zdt)
    }

    fun getRootDir(context: Context): File = File(context.filesDir, ROOT_DIR_NAME)

    private fun mapPrefixToType(prefix: String): String {
        val p = prefix.trim().lowercase()
        return when {
            p.startsWith(TYPE_ANR) -> TYPE_ANR
            p.startsWith(TYPE_CRASH) -> TYPE_CRASH
            else -> TYPE_ETC
        }
    }

    fun getTodayDir(context: Context, type: String): File {
        val date = nowFormatted("yyyy-MM-dd")
        return getDateDir(context, type, date)
    }

    fun getDateDir(context: Context, type: String, yyyyMmDd: String): File {
        val root = getRootDir(context)
        if (!root.exists()) root.mkdirs()
        val typeDir = File(root, type)
        if (!typeDir.exists()) typeDir.mkdirs()
        val dir = File(typeDir, yyyyMmDd)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun writeTextReport(
        context: Context,
        prefix: String,
        title: String,
        body: String
    ): File {
        val type = mapPrefixToType(prefix)
        val dir = getTodayDir(context, type)
        val ts = nowFormatted("yyyyMMdd_HHmmss_SSS")
        val uniq = UUID.randomUUID().toString().replace("-", "").take(12)
        val safePrefix = prefix.trim().ifEmpty { "report" }
        val file = File(dir, "${safePrefix}_${ts}_$uniq.txt")
        val text = buildString {
            appendLine("title=$title")
            appendLine("timestamp=$ts")
            appendLine("typeDir=${dir.parentFile?.name}")
            appendLine("dateDir=${dir.name}")
            appendLine("---")
            append(body)
            if (!body.endsWith("\n")) appendLine()
        }
        file.writeText(text, Charsets.UTF_8)
        return file
    }

    /**
     * type/crash|anr|etc 하위 날짜 폴더를 반환한다.
     */
    fun listDateDirsByType(context: Context, type: String): List<File> {
        val root = getRootDir(context)
        if (!root.exists() || !root.isDirectory) return emptyList()
        val typeDir = File(root, type)
        if (!typeDir.exists() || !typeDir.isDirectory) return emptyList()
        return typeDir.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedByDescending { it.name }
            ?: emptyList()
    }

    fun listReportsInDateDir(dateDir: File): List<File> {
        if (!dateDir.exists() || !dateDir.isDirectory) return emptyList()
        return dateDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("txt", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    fun readReport(file: File): String = file.readText(Charsets.UTF_8)

    /**
     * bugReport 전체 삭제(초기화). 실패 시에도 최대한 진행하며, 최종 성공 여부를 반환한다.
     */
    fun clearAll(context: Context): Boolean {
        val root = getRootDir(context)
        if (!root.exists()) return true
        return deleteRecursivelySafe(root)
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

