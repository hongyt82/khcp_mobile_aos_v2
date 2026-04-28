package com.mock.ssotestcaller

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.mock.ssotestcaller.databinding.ActivityCallerMainBinding

/**
 * ssotestmockup, PelsApp 앱을 호출하는 최상위 포털앱을 대신하는 앱이다.
 */
class CallerMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCallerMainBinding
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCallerMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        /**
         * ssotestmockup 전용 Call
         */
        binding.btnCallNormal.setOnClickListener {
            val intent = buildExplicitIntroIntent().apply {
                putExtra(EXTRA_USE_CALLER_MOCK, true)
                putExtra(EXTRA_EMP_NO, "10001234")
                putExtra(EXTRA_EMP_NAME, "홍길동")
                putExtra(EXTRA_EMP_DN, "개발팀")
                putExtra(EXTRA_EMP_GRADE, "책임")
                putExtra(EXTRA_EMP_ETC, "from ssotestcaller")
            }
            startIfAvailable(intent)
        }

        /**
         * pelsApp 전용 Call
         *
         * 호출을 하는 쪽에서는 현재의 코드
         * val userInfo = if (portalIntent.getBooleanExtra(EXTRA_USE_CALLER_MOCK, false)) {
         *                 buildUserInfoFromCallerExtras(portalIntent)
         *             } else {
         *                 // 포털앱에서 직접 전달받는 케이스
         *                 MPortal.getInstance().init(portalIntent)
         *                 buildUserInfoFromMPortal()
         *             }
         */
        binding.btnCallPelsApp.setOnClickListener {
            val intent = buildExplicitPelsIntroIntent().apply {
                putExtra(EXTRA_USE_CALLER_MOCK, true)
                putExtra(EXTRA_EMP_NO, "M1EU0004")
                putExtra(EXTRA_EMP_NAME, "테스트3")
                putExtra(EXTRA_EMP_DN, "화학부")
                putExtra(EXTRA_EMP_GRADE, "그룹장")
                putExtra(EXTRA_EMP_ETC, "from ssotestcaller")
            }
            startIfAvailable(intent)
        }

        binding.btnCallEmpty.setOnClickListener {
            startIfAvailable(buildExplicitIntroIntent())
        }

        binding.btnCallInvalid.setOnClickListener {
            val intent = buildExplicitIntroIntent().apply {
                putExtra(EXTRA_USE_CALLER_MOCK, true)
                // 일부러 타입/형식 꼬기(상위 앱이 비정상 데이터를 싣는 상황 재현)
                putExtra(EXTRA_EMP_NO, 1234) // int
                putExtra("mock_payload", ByteArray(0)) // empty binary
                putExtra(EXTRA_EMP_NAME, "\u0000\u0001\u0002")
            }
            startIfAvailable(intent)
        }

        binding.btnCallRepeat.setOnClickListener {
            val i1 = buildExplicitIntroIntent().apply {
                putExtra(EXTRA_USE_CALLER_MOCK, true)
                putExtra("mock_seq", 1)
            }
            val i2 = buildExplicitIntroIntent().apply {
                putExtra(EXTRA_USE_CALLER_MOCK, true)
                putExtra("mock_seq", 2)
            }
            if (!isTargetInstalled()) {
                Toast.makeText(this, "ssotestmockup 미설치", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            startActivity(i1)
            handler.postDelayed({ startActivity(i2) }, 150L)
        }
    }

    /**
     * NEW TASK => android:exported=true
     * onCreate
     * launchMode not set
     */
    private fun buildExplicitIntroIntent(): Intent {
        return Intent().apply {
            component = ComponentName(TARGET_PACKAGE, TARGET_INTRO_ACTIVITY)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * NEW TASK => android:exported=true
     * onCreate
     * launchMode not set
     */
    private fun buildExplicitPelsIntroIntent(): Intent {
        return Intent().apply {
            component = ComponentName(TARGET_PACKAGE_PELS, TARGET_INTRO_PELS_ACTIVITY)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun startIfAvailable(intent: Intent) {
        if (!isTargetInstalled()) {
            Toast.makeText(this, "ssotestmockup 미설치", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(intent)
        } catch (t: Throwable) {
            Toast.makeText(this, "실행 실패: ${t.message ?: t.javaClass.simpleName}", Toast.LENGTH_LONG)
                .show()
        }
    }

    /**
     * Target 설치 여부
     */
    private fun isTargetInstalled(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= 33) {
                packageManager.getPackageInfo(
                    TARGET_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(TARGET_PACKAGE, 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    companion object {

        private const val TARGET_PACKAGE = "com.mock.ssotest"

        private const val TARGET_PACKAGE_PELS = "com.pels.mobile"

        private const val TARGET_INTRO_ACTIVITY = "com.mock.ssotest.IntroActivity"

        private const val TARGET_INTRO_PELS_ACTIVITY = "com.pels.mobile.PelsIntroActivity"

        /**
         * ssotestmockup(IntroActivity)에서 Caller Extra로 처리할지 여부를 판단하는 플래그
         */
        const val EXTRA_USE_CALLER_MOCK = "com.mock.ssotestcaller.EXTRA_USE_CALLER_MOCK"

        /**
         * Caller가 전달하는 사용자 정보 Key들
         */
        const val EXTRA_EMP_NO = "com.mock.ssotestcaller.EXTRA_EMP_NO"
        const val EXTRA_EMP_NAME = "com.mock.ssotestcaller.EXTRA_EMP_NAME"
        const val EXTRA_EMP_DN = "com.mock.ssotestcaller.EXTRA_EMP_DN"
        const val EXTRA_EMP_GRADE = "com.mock.ssotestcaller.EXTRA_EMP_GRADE"
        const val EXTRA_EMP_ETC = "com.mock.ssotestcaller.EXTRA_EMP_ETC"
    }
}

