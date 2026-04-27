package com.mock.ssotest

import android.content.Context
import java.util.concurrent.atomic.AtomicReference

/**
 * `ssotestmockup`에서 MPortal 인스턴스 정보를 저장/공유하는 단일 저장소(Store).
 *
 * ## 왜 필요한가
 * - Activity/Fragment 어디서든 동일한 모델(`MPortalUserInfo`)을 통해 사번/사용자명/부서명/직위/추가문자열을 조회하기 위함.
 * - MPortal init 성공/실패(에러) 상태도 함께 들고 있어 디버깅/화면 출력에 활용 가능.
 *
 * ## 저장 형태
 * - **In-Memory (Snapshot)**: `snapshotRef`에 보관. 프로세스가 살아있는 동안 빠르게 공유.
 * - **SharedPreferences (영구 저장)**: `persistUserInfo()`로 저장, `restoreUserInfoIfExists()`로 복원.
 *
 * ## 현재 정책(프로젝트에서 합의된 동작)
 * - **ANR/크래시 등으로 앱이 내려갔다가 재시작되는 경우**: SharedPreferences에 저장된 `UserInfo`가 남아있으면 복원됨.
 * - **사용자 직접 종료(MainActivity finishing) 또는 특정 이벤트(가상 MockUp reset)**:
 *   `clearAll(context)` 호출을 통해 In-Memory + SharedPreferences 모두 초기화됨.
 */
object MPortalInstanceStore {

    /**
     * MPortal init 성공 시 어디서든 참조할 사용자 정보 DTO.
     *
     * ## 용도
     * - Activity/Fragment에서 `MPortalInstanceStore.getUserInfo()`로 꺼내서 화면에 표시하거나 로직에 사용.
     *
     * ## 필드 매핑
     * - `empNo`  : MPortal `eno` (사번)
     * - `empName`: MPortal `enm` (사용자명)
     * - `empDn`  : MPortal `dnm` (부서명)
     * - `empGrade`: MPortal `gnm` (직위)
     * - `empEtc` : MPortal `etc` (추가 문자열)
     */
    data class MPortalUserInfo(
        var empNo: String? = null,   // 사번 (eno)
        var empName: String? = null, // 사용자명 (enm)
        var empDn: String? = null,   // 부서명 (dnm)
        var empGrade: String? = null,// 직위 (gnm)
        var empEtc: String? = null,  // 추가 문자열 (etc)
    ) {
        /**
         * 화면/로그 출력용 문자열 포맷.
         *
         * - `getDisplayText()`가 성공 케이스에서 이 포맷을 사용.
         * - UI에서 빠르게 상태 확인이 필요할 때 사용.
         */
        fun toInstanceInfoText(): String = buildString {
            appendLine("eno: ${empNo.orEmpty()}")
            appendLine("enm: ${empName.orEmpty()}")
            appendLine("dnm: ${empDn.orEmpty()}")
            appendLine("gnm: ${empGrade.orEmpty()}")
            append("etc: ${empEtc.orEmpty()}")
        }
    }

    /**
     * Store에 저장되는 스냅샷 단위.
     *
     * ## 용도
     * - init 성공/실패 여부를 함께 관리
     * - 실패 시 error 정보(type/message)를 포함
     * - 발생 시각(atMillis)을 포함하여 디버깅에 도움
     */
    data class Snapshot(
        val initSuccess: Boolean, // 성공시
        val userInfo: MPortalUserInfo?, // 사용자 정보 DTO
        val errorType: String?, // 에러 유형
        val errorMessage: String?, // 에러 메세지
        val atMillis: Long, // 발생 시점
    )

    /**
     * Snapshot 저장소.
     *
     * ## 의도
     * - init 성공/실패가 동시/중첩으로 기록되는 상황을 최소화
     * - 멀티스레드 환경에서도 최신 Snapshot을 안전하게 교체/조회
     */
    private val snapshotRef = AtomicReference<Snapshot?>(null)

    /**
     * SharedPreferences 키들.
     *
     * - 앱 프로세스가 죽었다가 다시 살아나는 케이스(ANR/크래시 재실행 등)에 대비.
     * - 보안/정책이 필요하다면 여기 저장 방식(암호화 등)을 교체하면 됨.
     */
    private const val PREF_NAME = "mportal_instance_store"
    private const val KEY_EMP_NO = "empNo"
    private const val KEY_EMP_NAME = "empName"
    private const val KEY_EMP_DN = "empDn"
    private const val KEY_EMP_GRADE = "empGrade"
    private const val KEY_EMP_ETC = "empEtc"
    private const val KEY_AT_MILLIS = "atMillis"

    /**
     * MPortal init 성공 시 Snapshot을 성공 상태로 기록.
     *
     * ## 언제 호출하나
     * - `IntroActivity`에서 외부(MPortal)로부터 값을 정상적으로 전달받았을 때.
     *
     * ## 후속 동작(권장)
     * - 프로세스 재시작 대비가 필요하면 `persistUserInfo(context)`를 추가 호출.
     */
    fun setInitSuccess(userInfo: MPortalUserInfo) {
        snapshotRef.set(
            Snapshot(
                initSuccess = true,
                userInfo = userInfo,
                errorType = null,
                errorMessage = null,
                atMillis = System.currentTimeMillis(),
            )
        )
    }

    /**
     * MPortal init 실패 시 Snapshot을 실패 상태로 기록.
     *
     * ## 언제 호출하나
     * - `IntroActivity`에서 MPortal init 과정에서 예외가 발생했을 때.
     *
     * ## 주의
     * - 실패 Snapshot은 `userInfo=null`이므로, UI에서는 `getUserInfo()==null`로 판단 가능.
     */
    fun setInitFailure(t: Throwable) {
        snapshotRef.set(
            Snapshot(
                initSuccess = false,
                userInfo = null,
                errorType = t.javaClass.name,
                errorMessage = t.message,
                atMillis = System.currentTimeMillis(),
            )
        )
    }

    /**
     * 현재 Snapshot 조회.
     *
     * ## 용도
     * - 디버깅, 상태 점검, 또는 상세 UI 출력 시 사용.
     */
    fun getSnapshot(): Snapshot? = snapshotRef.get()

    /**
     * 사용자 DTO 조회(가장 자주 쓰는 API).
     *
     * ## 사용처
     * - Activity/Fragment 어디서든 호출하여 현재 사용자 정보를 가져옴.
     *
     * ## 반환
     * - 성공 시: `MPortalUserInfo`
     * - 실패/미초기화 시: `null`
     */
    fun getUserInfo(): MPortalUserInfo? = snapshotRef.get()?.userInfo

    /**
     * SharedPreferences에 현재 UserInfo를 저장.
     *
     * ## 목적
     * - ANR/크래시 등으로 프로세스가 내려간 뒤 재실행되어도, 마지막 정상 UserInfo를 복원하기 위함.
     *
     * ## 호출 타이밍(권장)
     * - `setInitSuccess()` 직후.
     */
    fun persistUserInfo(context: Context) {
        val info = getUserInfo() ?: return
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EMP_NO, info.empNo)
            .putString(KEY_EMP_NAME, info.empName)
            .putString(KEY_EMP_DN, info.empDn)
            .putString(KEY_EMP_GRADE, info.empGrade)
            .putString(KEY_EMP_ETC, info.empEtc)
            .putLong(KEY_AT_MILLIS, System.currentTimeMillis())
            .apply()
    }

    /**
     * SharedPreferences에 저장된 UserInfo가 있으면 Snapshot으로 복원.
     *
     * ## 반환값
     * - `true`: 복원 성공(저장된 값이 존재했고, Snapshot이 null인 경우에만 주입)
     * - `false`: 저장된 값이 없음
     *
     * ## 특징
     * - `compareAndSet(null, ...)`로 동작하여, 이미 Snapshot이 있으면 덮어쓰지 않음.
     *   (실행 시점에 따라 "restore가 최신 값을 덮는 문제"를 피하려는 목적)
     */
    fun restoreUserInfoIfExists(context: Context): Boolean {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val hasAny =
            sp.contains(KEY_EMP_NO) ||
                    sp.contains(KEY_EMP_NAME) ||
                    sp.contains(KEY_EMP_DN) ||
                    sp.contains(KEY_EMP_GRADE) ||
                    sp.contains(KEY_EMP_ETC)
        if (!hasAny) return false

        val restored = MPortalUserInfo(
            empNo = sp.getString(KEY_EMP_NO, null),
            empName = sp.getString(KEY_EMP_NAME, null),
            empDn = sp.getString(KEY_EMP_DN, null),
            empGrade = sp.getString(KEY_EMP_GRADE, null),
            empEtc = sp.getString(KEY_EMP_ETC, null),
        )

        snapshotRef.compareAndSet(
            null,
            Snapshot(
                initSuccess = true,
                userInfo = restored,
                errorType = null,
                errorMessage = null,
                atMillis = sp.getLong(KEY_AT_MILLIS, System.currentTimeMillis()),
            )
        )
        return true
    }

    /**
     * SharedPreferences에 저장된 UserInfo를 제거.
     *
     * ## 목적
     * - 사용자 직접 종료/특정 이벤트(로그아웃/초기화 등) 이후 다음 실행에서 복원되지 않도록 하기 위함.
     */
    fun clearPersisted(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    /**
     * In-Memory + SharedPreferences를 모두 초기화(완전 초기화).
     *
     * ## 언제 호출하나
     * - 사용자 직접 종료 시점으로 간주되는 지점(MainActivity finishing)
     * - 특정 이벤트(가상 MockUp reset / 추후 실제 로그아웃 이벤트)
     */
    fun clearAll(context: Context) {
        clear()
        clearPersisted(context)
    }

    /**
     * UI/로그에 출력하기 위한 상태 문자열.
     *
     * - 성공: "init: SUCCESS" + userInfo 출력
     * - 실패: "init: FAIL" + error 출력
     *
     * ## 사용처
     * - Intro/Main에서 현재 상태를 바로 확인하는 디버그 텍스트
     */
    fun getDisplayText(): String? {
        val s = snapshotRef.get() ?: return null
        return buildString {
            appendLine("init: ${if (s.initSuccess) "SUCCESS" else "FAIL"}")
            appendLine("atMillis: ${s.atMillis}")
            if (s.initSuccess) {
                val info = s.userInfo
                if (info != null) {
                    appendLine("---- instance ----")
                    append(info.toInstanceInfoText())
                }
            } else {
                appendLine("---- error ----")
                appendLine("type: ${s.errorType ?: "-"}")
                append("message: ${s.errorMessage ?: "-"}")
            }
        }
    }

    /**
     * In-Memory Snapshot만 초기화.
     *
     * ## 특징
     * - 프로세스가 살아있는 동안만 영향을 미침.
     * - SharedPreferences 값은 남아있을 수 있으므로,
     *   완전 초기화가 필요하면 `clearAll(context)`를 사용.
     */
    fun clear() {
        snapshotRef.set(null)
    }
}

