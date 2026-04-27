package com.mock.ssotest

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import com.mock.ssotest.databinding.ActivityMainBinding

/**
 * MainActivity 에서 전달받는 사항
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)

        // 프로세스 재시작 케이스에서도 이전 UserInfo 가 있으면 복원 (Application 에서도 수행하지만 안전망)
        MPortalInstanceStore.restoreUserInfoIfExists(applicationContext)

        // MockUp 이벤트: long click 으로 "로그아웃/데이터 초기화" 시점 흉내내기 (즉시 초기화)
        binding.tvInstanceInfoMain.setOnLongClickListener {
            MPortalInstanceStore.clearAll(applicationContext)
            Toast.makeText(
                this,
                "MockUp: UserInfo cleared (logout/reset simulated)",
                Toast.LENGTH_SHORT
            ).show()
            binding.tvInstanceInfoMain.text = buildScreenText(
                lifecycleTag = "onCreate(longClick reset)",
                fallbackText = getFallbackInfoText(),
            )
            true
        }

        // 예시 1) onCreate 에서 즉시 Store 조회
        binding.tvInstanceInfoMain.text = buildScreenText(
            lifecycleTag = "onCreate",
            fallbackText = getFallbackInfoText(),
        )
    }

    override fun onResume() {
        super.onResume()
        // 예시 2) onResume (복귀 시점)에도 Store 다시 조회 가능
        binding.tvInstanceInfoMain.text = buildScreenText(
            lifecycleTag = "onResume",
            fallbackText = getFallbackInfoText(),
        )
    }

    // 예시 3) 특정 함수(비즈니스/버튼/네트워크 콜백 등)에서 Store 조회
    private fun renderUserInfoFromStoreForAnyFunction() {
        val text = buildScreenText(
            lifecycleTag = "renderUserInfoFromStoreForAnyFunction",
            fallbackText = getFallbackInfoText(),
        )
        binding.tvInstanceInfoMain.text = text
    }

    private fun getFallbackInfoText(): String {
        return intent.getStringExtra(IntroActivity.EXTRA_INSTANCE_INFO)
            ?: MPortalInstanceStore.getDisplayText()
            ?: "(no instance info received)"
    }

    private fun buildScreenText(lifecycleTag: String, fallbackText: String): String {
        val userInfo = MPortalInstanceStore.getUserInfo()
        return buildString {
            appendLine("=== MainActivity/$lifecycleTag ===")
            appendLine("=== getUserInfo() ===")
            if (userInfo != null) {
                appendLine("userInfo: EXISTS")
                appendLine(userInfo.toInstanceInfoText())
            } else {
                appendLine("userInfo: NULL")
            }
            appendLine()
            appendLine("=== fallback ===")
            append(fallbackText)
        }
    }

    override fun onDestroy() {
        handleOnDestroyCleanupPolicy()
        super.onDestroy()
    }

    /**
     * 정책:
     * - ANR/크래시로 프로세스가 내려가면 onDestroy 보장이 없으므로, SharedPreferences 값이 남아 복원됨
     * - 사용자가 "직접 종료" (MainActivity finishing) 하는 경우에는 UserInfo 를 완전히 초기화
     */
    private fun handleOnDestroyCleanupPolicy() {
        if (!isFinishing) return

        // 사용자 직접 종료(Back, finishAffinity 등) 시점으로 간주하고 clear 수행
        MPortalInstanceStore.clearAll(applicationContext)
    }
}
