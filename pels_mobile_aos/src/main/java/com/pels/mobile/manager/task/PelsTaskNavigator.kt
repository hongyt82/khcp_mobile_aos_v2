package com.pels.mobile.manager.task

import android.app.Activity
import android.content.Intent
import com.pels.mobile.PelsLoginActivity
import com.pels.mobile.api.session.PelsSessionTimeoutHandler

/**
 * Activity / Task 단위 이동 공용 유틸.
 * Intent 플래그·상황별로 함수화하여 필요한 위치에서 공용 사용.
 */
object PelsTaskNavigator {

    /**
     * 현재 태스크를 비우고 [targetClass] 를 루트로 새로 시작한 뒤 현재 Activity 종료.
     * (백 키로 이전 화면 복귀 불가)
     *
     * @param beforeStart startActivity 전에 실행할 작업 (예: 세션 초기화)
     * @param intentExtras Intent 에 putExtra 등 추가 (선택)
     */
    fun clearTaskAndStart(
        activity: Activity,
        targetClass: Class<out Activity>,
        beforeStart: (() -> Unit)? = null,
        intentExtras: (Intent.() -> Unit)? = null
    ) {
        beforeStart?.invoke()
        activity.startActivity(Intent(activity, targetClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            intentExtras?.invoke(this)
        })
        activity.finish()
    }

    /**
     * 세션 초기화 후 Login 화면을 루트로 태스크를 비우고 이동. 현재 Activity 종료.
     * 세션 만료·로그아웃 등에서 사용.
     */
    fun startLoginAndClearTask(activity: Activity) {
        PelsSessionTimeoutHandler.getInstance(activity).clearSession()
        clearTaskAndStart(activity, PelsLoginActivity::class.java)
    }

    /**
     * [targetClass] 를 일반 스택으로 띄운 뒤, 필요 시 현재 Activity 종료.
     * 예: Login → Main (finishCurrent = true), 메뉴에서 상세 화면 (finishCurrent = false)
     *
     * @param finishCurrent true 이면 현재 Activity finish (백 키로 복귀 불가)
     */
    fun startAndFinish(
        activity: Activity,
        targetClass: Class<out Activity>,
        finishCurrent: Boolean = true,
        intentExtras: (Intent.() -> Unit)? = null
    ) {
        activity.startActivity(Intent(activity, targetClass).apply {
            intentExtras?.invoke(this)
        })
        if (finishCurrent) activity.finish()
    }

    /**
     * CLEAR_TOP + SINGLE_TOP: 대상이 스택에 있으면 그 위를 비우고 맨 앞으로 가져옴. 없으면 새로 생성.
     * 동일 화면 중복 쌓임 방지·최상단 재사용 시 사용.
     */
    fun startClearTop(
        activity: Activity,
        targetClass: Class<out Activity>,
        intentExtras: (Intent.() -> Unit)? = null
    ) {
        activity.startActivity(Intent(activity, targetClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            intentExtras?.invoke(this)
        })
    }

    /**
     * NEW_TASK: 새 태스크에서 [targetClass] 시작. (다른 태스크로 분리할 때)
     */
    fun startNewTask(
        activity: Activity,
        targetClass: Class<out Activity>,
        intentExtras: (Intent.() -> Unit)? = null
    ) {
        activity.startActivity(Intent(activity, targetClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            intentExtras?.invoke(this)
        })
    }

    /**
     * SINGLE_TOP: 대상이 이미 스택 최상단이면 재사용(onNewIntent), 아니면 새 인스턴스 생성.
     */
    fun startSingleTop(
        activity: Activity,
        targetClass: Class<out Activity>,
        intentExtras: (Intent.() -> Unit)? = null
    ) {
        activity.startActivity(Intent(activity, targetClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            intentExtras?.invoke(this)
        })
    }

    /**
     * NO_HISTORY: [targetClass] 를 띄우되, 사용자가 벗어나면 스택에 남기지 않음.
     * (현재 Activity 는 finish 하지 않음)
     */
    fun startNoHistory(
        activity: Activity,
        targetClass: Class<out Activity>,
        intentExtras: (Intent.() -> Unit)? = null
    ) {
        activity.startActivity(Intent(activity, targetClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
            intentExtras?.invoke(this)
        })
    }
}

