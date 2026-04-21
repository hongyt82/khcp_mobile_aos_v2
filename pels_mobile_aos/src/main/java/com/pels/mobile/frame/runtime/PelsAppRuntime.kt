package com.pels.mobile.frame.runtime

import android.app.Application
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.pels.mobile.frame.utils.TimeUtils
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.frame.preferences.PelsPrefsKeys
import com.pels.mobile.frame.preferences.PelsSharedPrefsProvider

/**
 * 앱이 살아 있는 동안 전역에서 참조하는 런타임 상태·플래그를 한 곳에서 관리.
 *
 * - 최초 실행(OnBoarding) 여부, 앱 포그라운드/백그라운드 등 유사한 전역 상태를
 *   이 클래스에 선언해 두고 어디서든 [AppRuntime]으로 가져다 쓸 수 있다.
 * - [init]은 Application.onCreate()에서 한 번만 호출한다. (AppX에서 호출)
 *
 * 사용 예:
 * - [isFirstLaunchEver]: 최초 실행 시에만 분기 (인트로/OnBoarding 등)
 * - [isAppInBackground]: 포그라운드 복귀 시에만 동작하는 로직 분기
 */
object PelsAppRuntime : DefaultLifecycleObserver {

    private var appContext: Application? = null

    /** 앱이 백그라운드인지 (ProcessLifecycleOwner 기준) */
    @Volatile
    var isAppInBackground: Boolean = false
        private set

    /**
     * 설치 후 최초 실행 여부. true = 아직 OnBoarding 미완료.
     * OnBoarding 완료 시 [markOnboardingCompleted] 호출.
     */
    @Volatile
    var isFirstLaunchEver: Boolean = true
        private set

    /**
     * Application 시작 시 한 번 호출. 전역 상태 초기화 및 ProcessLifecycle 구독.
     */
    @JvmStatic
    fun init(application: Application) {
        if (appContext != null) return
        appContext = application
        val ctx = appContext ?: return
        val appTyped = PelsSharedPrefsProvider.Companion.getInstance(ctx).getAppTyped()
        isFirstLaunchEver = !appTyped.getBoolean(PelsPrefsKeys.App.ONBOARDING_COMPLETED, false)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    /**
     * OnBoarding(또는 인트로) 완료 시 호출. 이후 [isFirstLaunchEver]는 false 로 유지된다.
     */
    @JvmStatic
    fun markOnboardingCompleted() {
        if (!isFirstLaunchEver) return
        isFirstLaunchEver = false
        val ctx = appContext ?: return
        PelsSharedPrefsProvider.Companion.getInstance(ctx).getAppTyped()
            .putBoolean(PelsPrefsKeys.App.ONBOARDING_COMPLETED, true)
    }

    override fun onStart(owner: LifecycleOwner) {
        isAppInBackground = false
        val ctx = appContext
        if (ctx != null) {
            val appTyped = PelsSharedPrefsProvider.Companion.getInstance(ctx).getAppTyped()
            // 앱 최초 접속 시각은 1회만 기록 (키가 없을 때만)
            if (!appTyped.contains(PelsPrefsKeys.App.FIRST_OPEN_AT_MS)) {
                appTyped.putLong(PelsPrefsKeys.App.FIRST_OPEN_AT_MS, TimeUtils.nowEpochMillis())
            }
        }
        PelsAppLog.w(PelsLogTags.APP, "Application onStart")
    }

    override fun onStop(owner: LifecycleOwner) {
        isAppInBackground = true
        val ctx = appContext
        if (ctx != null) {
            val appTyped = PelsSharedPrefsProvider.Companion.getInstance(ctx).getAppTyped()
            appTyped.putLong(PelsPrefsKeys.App.LAST_CLOSE_AT_MS, TimeUtils.nowEpochMillis())
        }
        PelsAppLog.w(PelsLogTags.APP, "Application onStop")
    }

    /**
     * 테스트 전용: 전역 상태를 초기화하여 다음 [init] 호출이 정상 동작하도록 한다.
     * 프로덕션 코드에서는 호출하지 말 것.
     */
    @JvmStatic
    @VisibleForTesting
    fun resetForTest() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(this)
        appContext = null
        isFirstLaunchEver = true
        isAppInBackground = false
    }
}
