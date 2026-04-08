package com.pels.mobile.test

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.Toast
import com.pels.mobile.R
import com.pels.mobile.utils.config.PelsGlobalConfig
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog
import com.pels.mobile.utils.PelsDebugUtils

/**
 * 디버그 빌드에서 로그인 화면 하단 로고 롱프레스 → 비밀번호 입력 → 테스트 전용 Activity 진입을 담당.
 * LoginActivity 등에서 [attachTrigger]만 호출하면 됨.
 */
object PelsTestEntryTrigger {

    /**
     * 디버그 빌드일 때만 [logoView] 롱프레스 시 비밀번호 다이얼로그를 띄우고,
     * 비밀번호가 맞으면 [TestActivity]로 이동하도록 연결.
     */
    @JvmStatic
    fun attachTrigger(activity: Activity, logoView: View) {
        if (!PelsDebugUtils.isDebuggable(activity)) return
        logoView.setOnLongClickListener {
            showTestEntryPasswordDialog(activity)
            true
        }
    }

    /**
     * 테스트 모드 진입용 비밀번호 입력 다이얼로그 표시.
     * [GlobalConfig.TEST_ENTRY_PASSWORD]와 일치하면 [TestActivity] 시작.
     */
    @JvmStatic
    fun showTestEntryPasswordDialog(activity: Activity) {
        PelsAppAlertDialog.showPasswordInput(
            context = activity,
            titleRes = R.string.test_entry_dialog_title,
            messageRes = R.string.test_entry_dialog_message,
            hintRes = R.string.test_entry_password_hint,
            onPositive = { input ->
                if (input == PelsGlobalConfig.TEST_ENTRY_PASSWORD) {
                    activity.startActivity(Intent(activity, PelsTestActivity::class.java))
                } else {
                    Toast.makeText(activity, R.string.test_entry_password_wrong, Toast.LENGTH_SHORT)
                        .show()
                }
            },
            onNegative = null
        )
    }
}
