package com.mock.ssotest

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import com.mock.ssotest.databinding.ActivityIntroBinding
import kr.vs21.mportalkit.lib.MPortal

/**
 * IntroActivity (최초 받는 구역)
 */
class IntroActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIntroBinding
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_intro)

        // 프로세스 재시작/앱 재실행 케이스에서도 이전 UserInfo 가 저장되어 있으면 복원
        MPortalInstanceStore.restoreUserInfoIfExists(applicationContext)

        // 앱-to-앱(Intent wake) 진입 처리
        handlePortalIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // 옵션: launchMode(singleTop 등) 또는 FLAG_ACTIVITY_SINGLE_TOP 등에 의해
        // 기존 인스턴스가 재사용되는 경우에만 onNewIntent()로 들어온다.
        // 지금은 launchMode 가 없는 사항을 가정하며 이후에 어떻게 변동되어질지 모르니 일단 옵션으로만 놔둔다.
        setIntent(intent)
        handlePortalIntent(intent)
    }

    private fun handlePortalIntent(portalIntent: Intent?) {
        handler.removeCallbacksAndMessages(null)

        // 방어: intent 자체가 없는 경우는 외부 전달이 불가능한 케이스
        if (portalIntent == null) {
            showFailureAndFinish(IllegalArgumentException("Intent is null"))
            return
        }

        try {
            // 구분 정책:
            // 1) CallerMainActivity가 설정한 플래그가 있으면 -> Caller Extra 기반(Mock) 처리
            // 2) 그 외에는 -> MPortal.getInstance().init(intent) 기반 처리
            val userInfo = if (portalIntent.getBooleanExtra(EXTRA_USE_CALLER_MOCK, false)) {
                buildUserInfoFromCallerExtras(portalIntent)
            } else {
                // 포털앱에서 직접 전달받는 케이스
                MPortal.getInstance().init(portalIntent)
                buildUserInfoFromMPortal()
            }

            // 새 Intent가 오면 항상 최신 값 사용자정보로 overwrite
            MPortalInstanceStore.setInitSuccess(userInfo)
            MPortalInstanceStore.persistUserInfo(applicationContext)

            val source = if (portalIntent.getBooleanExtra(EXTRA_USE_CALLER_MOCK, false)) {
                "CALLER_EXTRA(MOCK)"
            } else {
                "MPORTAL_INIT"
            }
            val displayText = buildSuccessDisplayText(source)
            Log.i(TAG, "MPortal.getInstanceInfo\n$displayText")
            binding.tvInstanceInfo.text = displayText

            handler.postDelayed(
                {
                    startActivity(
                        Intent(this, MainActivity::class.java)
                            .putExtra(EXTRA_INSTANCE_INFO, displayText)
                    )
                    finish()
                },
                2000L
            )
        } catch (t: Throwable) {
            // 포털앱에서 직접 전달받을시에 실패했다고 하면 이쪽을 탄다.
            Log.e(TAG, "MPortal init failed", t)
            MPortalInstanceStore.setInitFailure(t)
            showFailureAndFinish(t)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun buildSuccessDisplayText(source: String): String {
        val storeUserInfo = MPortalInstanceStore.getUserInfo()
        return buildString {
            appendLine("=== source ===")
            appendLine(source)
            appendLine()
            appendLine("=== getUserInfo() ===")
            if (storeUserInfo != null) {
                appendLine("userInfo: EXISTS")
                appendLine(storeUserInfo.toInstanceInfoText())
            } else {
                appendLine("userInfo: NULL")
            }
            appendLine()
            append(
                MPortalInstanceStore.getDisplayText() ?: storeUserInfo?.toInstanceInfoText()
                    .orEmpty()
            )
        }
    }

    private fun buildFailureDisplayText(t: Throwable): String {
        val storeUserInfo = MPortalInstanceStore.getUserInfo()
        return buildString {
            appendLine("=== getUserInfo() ===")
            if (storeUserInfo != null) {
                appendLine("userInfo: EXISTS")
                appendLine(storeUserInfo.toInstanceInfoText())
            } else {
                appendLine("userInfo: NULL")
            }
            appendLine()
            append(
                MPortalInstanceStore.getDisplayText()
                    ?: "init: FAIL\nmessage: ${t.message ?: t.javaClass.simpleName}"
            )
        }
    }

    private fun showFailureAndFinish(t: Throwable) {
        val displayText = buildFailureDisplayText(t)
        binding.tvInstanceInfo.text = displayText
        Toast.makeText(this, "비정상적인 실행입니다.\n(${t.message ?: "init 실패"})", Toast.LENGTH_LONG)
            .show()
        finish()
    }

    /**
     * Init 완료후 가져오는 Instance
     */
    private fun buildUserInfoFromMPortal(): MPortalInstanceStore.MPortalUserInfo {
        val mpi = MPortal.getInstance()
        return MPortalInstanceStore.MPortalUserInfo(
            empNo = mpi.eno,
            empName = mpi.enm,
            empDn = mpi.dnm,
            empGrade = mpi.gnm,
            empEtc = mpi.etc,
        )
    }

    /**
     * Caller 앱으로 부터 전달받는 Extra 일체 (MockUp Data)
     */
    private fun buildUserInfoFromCallerExtras(intent: Intent): MPortalInstanceStore.MPortalUserInfo {
        fun anyToString(v: Any?): String? {
            return when (v) {
                null -> null
                is String -> v
                else -> v.toString()
            }
        }

        val extras = intent.extras
        return MPortalInstanceStore.MPortalUserInfo(
            empNo = anyToString(extras?.get(EXTRA_EMP_NO)),
            empName = anyToString(extras?.get(EXTRA_EMP_NAME)),
            empDn = anyToString(extras?.get(EXTRA_EMP_DN)),
            empGrade = anyToString(extras?.get(EXTRA_EMP_GRADE)),
            empEtc = anyToString(extras?.get(EXTRA_EMP_ETC)),
        )
    }

    companion object {
        private const val TAG = "IntroActivity"
        const val EXTRA_INSTANCE_INFO = "extra_instance_info"

        // ssotestcaller에서 전달하는 Mock 플래그/Key (App-to-App 테스트용)
        private const val EXTRA_USE_CALLER_MOCK = "com.mock.ssotestcaller.EXTRA_USE_CALLER_MOCK"
        private const val EXTRA_EMP_NO = "com.mock.ssotestcaller.EXTRA_EMP_NO"
        private const val EXTRA_EMP_NAME = "com.mock.ssotestcaller.EXTRA_EMP_NAME"
        private const val EXTRA_EMP_DN = "com.mock.ssotestcaller.EXTRA_EMP_DN"
        private const val EXTRA_EMP_GRADE = "com.mock.ssotestcaller.EXTRA_EMP_GRADE"
        private const val EXTRA_EMP_ETC = "com.mock.ssotestcaller.EXTRA_EMP_ETC"
    }
}