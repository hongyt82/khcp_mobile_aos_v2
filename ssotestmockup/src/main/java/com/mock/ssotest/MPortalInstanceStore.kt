package com.mock.ssotest

import java.util.concurrent.atomic.AtomicReference

/**
 * In-memory 형태로 MPortal init 성공시의 값과 실패시에 사항을
 * 모두 저장하는 객체
 * Process lifetime only (cleared when app process dies).
 */
object MPortalInstanceStore {

    data class Snapshot(
        val initSuccess: Boolean, // 성공시
        val instanceInfo: String?, // 전달받은 객체 일체
        val errorType: String?, // 에러 유형
        val errorMessage: String?, // 에러 메세지
        val atMillis: Long, // 발생 시점
    )

    /**
     * 객체가 중첩되거나 오류정보가 발생하면 안됨으로 원자 객체 사용
     */
    private val snapshotRef = AtomicReference<Snapshot?>(null)

    /**
     * 성공시 기록 SnapShot 정보 일체 구성
     */
    fun setInitSuccess(instanceInfo: String) {
        snapshotRef.set(
            Snapshot(
                initSuccess = true,
                instanceInfo = instanceInfo,
                errorType = null,
                errorMessage = null,
                atMillis = System.currentTimeMillis(),
            )
        )
    }

    /**
     * 실패시 기록 SnapShot 정보 일체 구성
     */
    fun setInitFailure(t: Throwable) {
        snapshotRef.set(
            Snapshot(
                initSuccess = false,
                instanceInfo = null,
                errorType = t.javaClass.name,
                errorMessage = t.message,
                atMillis = System.currentTimeMillis(),
            )
        )
    }

    /**
     * SnapShot 객체 get
     */
    fun getSnapshot(): Snapshot? = snapshotRef.get()

    fun getDisplayText(): String? {
        val s = snapshotRef.get() ?: return null
        return buildString {
            appendLine("init: ${if (s.initSuccess) "SUCCESS" else "FAIL"}")
            appendLine("atMillis: ${s.atMillis}")
            if (s.initSuccess) {
                if (!s.instanceInfo.isNullOrBlank()) {
                    appendLine("---- instance ----")
                    append(s.instanceInfo)
                }
            } else {
                appendLine("---- error ----")
                appendLine("type: ${s.errorType ?: "-"}")
                append("message: ${s.errorMessage ?: "-"}")
            }
        }
    }

    /**
     * SnapShot 객체 Clear
     */
    fun clear() {
        snapshotRef.set(null)
    }
}

