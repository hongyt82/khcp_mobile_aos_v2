package com.pels.mobile.utils.camera.file

import java.io.File

object PelsCameraFileUtils {

    /**
     * 부모 디렉토리 자동 생성 + 파일명 충돌 방지 처리.
     *
     * - parent가 없으면 mkdirs()
     * - 동일 파일명이 있으면 `_1`, `_2` suffix를 붙여 유니크 파일로 반환
     */
    fun prepareOutputFile(requested: File): File {
        val parent = requested.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }

        if (!requested.exists()) return requested

        val name = requested.name
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""

        var i = 1
        while (true) {
            val candidate = File(parent ?: requested.absoluteFile.parentFile, "${base}_$i$ext")
            if (!candidate.exists()) return candidate
            i++
        }
    }

    /**
     * 입력 이름에서 파일명으로 안전하게 사용할 문자열만 남긴다.
     * (공백/특수문자 최소 정리 수준)
     */
    fun sanitizeBaseName(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    }
}

