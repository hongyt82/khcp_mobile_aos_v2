package com.pels.mobile

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.databinding.DataBindingUtil
import com.pels.mobile.api.data.dto.response.PelsLoginMResponse
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.frame.base.PelsBaseActivity
import com.pels.mobile.databinding.ActivitySplashBinding
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.frame.utils.ActivityState
import com.pels.mobile.manager.DOLoginDBManager
import com.pels.mobile.test.PelsTestEntryTrigger
import kr.vs21.mportalkit.lib.MPortal

/**
 * PelsIntroActivity 는 포털앱 기준으로 호출되는 전면 최초 Entry 화면이다.
 */
class PelsIntroActivity : PelsBaseActivity() {

    private val tag = "PelsIntroActivity"
    private val mainHandler = Handler(Looper.getMainLooper())
    private var navigateRunnable: Runnable? = null
    private var ssoReadyForNavigation = false
    private var autoNavigationCompleted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = DataBindingUtil.setContentView<ActivitySplashBinding>(this, R.layout.activity_splash)

        if (ActivityState.isMainRunning) {
            finish()
            return
        }

        binding.imageView.setOnLongClickListener {
            cancelAutoNavigation()
            PelsTestEntryTrigger.showTestEntryPasswordDialog(this) {
                scheduleAutoNavigation()
            }
            true
        }

        val ssoReady = initSSOLogin()
        ssoReadyForNavigation = ssoReady
        PelsAppLog.d(tag, "ssoReady=$ssoReady")
        scheduleAutoNavigation()
    }

    override fun onResume() {
        super.onResume()
        // Urgent/테스트 화면에서 돌아온 경우 자동 이동을 다시 예약한다.
        if (!autoNavigationCompleted && navigateRunnable == null && !isFinishing) {
            scheduleAutoNavigation()
        }
    }

    override fun onDestroy() {
        cancelAutoNavigation()
        super.onDestroy()
    }

    private fun scheduleAutoNavigation(delayMs: Long = NAVIGATION_DELAY_MS) {
        if (autoNavigationCompleted || isFinishing) return
        cancelAutoNavigation()
        val runnable = Runnable {
            navigateRunnable = null
            if (autoNavigationCompleted || isFinishing || isDestroyed) return@Runnable
            autoNavigationCompleted = true
            // sso 정보를 정상적으로 전달 true PelMainActivity 로 이동
            // sso 정보를 정상적으로 전달받지 못하면 false PelsLoginActivity 로 이동
            val next = if (ssoReadyForNavigation) {
                PelsMainActivity::class.java
            } else {
                PelsLoginActivity::class.java
            }
            PelsAppLog.d(tag, "next=$next")
            startActivity(Intent(this, next))
            finish()
        }
        navigateRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun cancelAutoNavigation() {
        navigateRunnable?.let { mainHandler.removeCallbacks(it) }
        navigateRunnable = null
    }

    /**
     * 포털(실배포) 또는 Caller(Mock)로부터 전달된 사용자 정보를 세션에 주입한다.
     *
     * @return 성공 여부. true면 Main으로, false면 Login으로 폴백한다.
     */
    private fun initSSOLogin(): Boolean {
        val portalIntent = intent
        val useMock = portalIntent.getBooleanExtra(EXTRA_USE_CALLER_MOCK, false)
        return try {
            val loginResponse = if (useMock) {
                // MockUp
                buildUserInfoFromCallerExtras(portalIntent)
            } else {
                // 실배포: 포털앱에서 전달받는 케이스
                MPortal.getInstance().init(portalIntent)
                val mpi = MPortal.getInstance()
                PelsLoginMResponse(
                    userId = mpi.eno,
                    userName = mpi.enm,
                    deptNm = mpi.dnm,
                    //gNm = mpi.gnm //직책
                )
            }

            // 전달값이 비정상/미존재하면 SSO로 간주하지 않음 (데이터 기준으로 blank 오는 부분에 대한 사항 없을것 같긴한데 혹시나)
            val userId = loginResponse.userId?.trim().orEmpty()
            if (userId.isBlank()) {
                PelsAppLog.captureError(
                    PelsLogTags.SSO,
                    "initSSOLogin failed: blank_userId mock=$useMock",
                    null,
                )
                return false
            }

            PelsLoginSessionStore.setLoginResponse(loginResponse)
            DOLoginDBManager.getInstance().insertLoginUser(loginResponse)
            //사용이력 전송 (앱코드, 서비스코드, 사번) optional => 현재의 값은 DB 에서만 확인되는 값이라고 한다. 외부 웹 UI 는 따로 제공하지 않는다함.
            //MPortal.getInstance().sendLog("APP09", "TEST01", mpi.eno)
            true
        } catch (t: Throwable) {
            PelsAppLog.captureError(
                PelsLogTags.SSO,
                "initSSOLogin exception: mock=$useMock msg=${t.message}",
                t,
            )
            Toast.makeText(this, "SSO 초기화 실패: 로그인으로 이동합니다.", Toast.LENGTH_SHORT).show()
            false
        }
    }

    /**
     * ssotestcaller PelsIntroActivity 쪽에서 현재 pels 앱을 호출하였고 그시점에 dummy 데이터 전달 값
     */
    private fun buildUserInfoFromCallerExtras(portalIntent: Intent): PelsLoginMResponse {
        fun getAnyAsString(key: String): String? {
            val v = portalIntent.extras?.get(key) ?: return null
            return v.toString().trim().takeIf { it.isNotBlank() }
        }

        val userId = getAnyAsString(EXTRA_EMP_NO)
        val userName = getAnyAsString(EXTRA_EMP_NAME)
        val deptNm = getAnyAsString(EXTRA_EMP_DN)

        return PelsLoginMResponse(
            userId = userId,
            userName = userName,
            deptNm = deptNm,
        )
    }

    /**
     * MockUp Extra Data Key (CallerMainActivity 쪽에 선언되어 있는 부분)
     */
    companion object {
        private const val NAVIGATION_DELAY_MS = 2000L

        // ssotestcaller에서 전달하는 mock 플래그 / 사용자 정보 key들
        private const val EXTRA_USE_CALLER_MOCK = "com.mock.ssotestcaller.EXTRA_USE_CALLER_MOCK"
        private const val EXTRA_EMP_NO = "com.mock.ssotestcaller.EXTRA_EMP_NO"
        private const val EXTRA_EMP_NAME = "com.mock.ssotestcaller.EXTRA_EMP_NAME"
        private const val EXTRA_EMP_DN = "com.mock.ssotestcaller.EXTRA_EMP_DN"
    }
}
