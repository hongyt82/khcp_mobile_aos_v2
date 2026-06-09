package com.pels.mobile.test

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.Toast
import com.pels.mobile.R
import com.pels.mobile.frame.config.PelsGlobalConfig
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog
import com.pels.mobile.frame.utils.PelsDebugUtils
import com.pels.mobile.test.urgent.PelsUrgentBugReportActivity

/**
 * 디버그 빌드에서 로그인 화면 하단 로고 롱프레스 → 비밀번호 입력 → 테스트 전용 Activity 진입을 담당.
 * LoginActivity 등에서 [attachTrigger]만 호출하면 됨.
 */
object PelsTestEntryTrigger {

    /**
     * [logoView] 롱프레스 시 비밀번호 다이얼로그를 띄우고 진입을 처리한다.
     *
     * - 입력이 [PelsGlobalConfig.URGENT_ENTRY_PASSWORD] 이면 빌드 타입과 무관하게 응급(Urgent) 화면으로 진입
     * - 디버그 빌드에서만: 기존 테스트 모드 비밀번호([GlobalConfig.TEST_ENTRY_PASSWORD])로 테스트 화면 진입
     */
    @JvmStatic
    fun attachTrigger(activity: Activity, logoView: View) {
        logoView.setOnLongClickListener {
            showTestEntryPasswordDialog(activity)
            true
        }
    }

    /**
     * 로고 롱프레스 후 비밀번호 입력 다이얼로그 표시.
     *
     * - 제목: 릴리즈는 에러 수집 모드, 디버그는 테스트·에러 수집 겸용 문구
     * - [PelsGlobalConfig.URGENT_ENTRY_PASSWORD] → [com.pels.mobile.urgent.PelsUrgentBugReportActivity]
     * - 디버그에서만 [PelsGlobalConfig.TEST_ENTRY_PASSWORD] → [PelsTestActivity]
     */
    @JvmStatic
    fun showTestEntryPasswordDialog(activity: Activity) {
        showTestEntryPasswordDialog(activity, onStayOnScreen = null)
    }

    /**
     * @param onStayOnScreen Urgent/테스트 화면으로 이동하지 않고 다이얼로그만 닫힌 경우 호출.
     *   (Intro 스플래시 등 자동 화면 전환을 재개할 때 사용)
     */
    @JvmStatic
    fun showTestEntryPasswordDialog(activity: Activity, onStayOnScreen: (() -> Unit)?) {
        val titleRes = if (PelsDebugUtils.isDebuggable(activity)) {
            // 디버그: 테스트 모드 + Urgent(에러 수집) 둘 다 가능
            R.string.entry_dialog_title_test_and_urgent
        } else {
            // 릴리즈: Urgent(에러 수집)만 사용
            R.string.urgent_entry_dialog_title
        }
        var entryLaunched = false
        PelsAppAlertDialog.showPasswordInput(
            context = activity,
            titleRes = titleRes,
            messageRes = R.string.test_entry_dialog_message,
            hintRes = R.string.test_entry_password_hint,
            onPositive = { input ->
                if (input == PelsGlobalConfig.URGENT_ENTRY_PASSWORD) {
                    entryLaunched = true
                    activity.startActivity(
                        Intent(
                            activity,
                            PelsUrgentBugReportActivity::class.java
                        )
                    )
                } else if (PelsDebugUtils.isDebuggable(activity) && input == PelsGlobalConfig.TEST_ENTRY_PASSWORD) {
                    entryLaunched = true
                    activity.startActivity(Intent(activity, PelsTestActivity::class.java))
                } else {
                    Toast.makeText(activity, R.string.test_entry_password_wrong, Toast.LENGTH_SHORT)
                        .show()
                }
            },
            onDismiss = if (onStayOnScreen != null) {
                { if (!entryLaunched) onStayOnScreen() }
            } else {
                null
            },
        )
    }
}
