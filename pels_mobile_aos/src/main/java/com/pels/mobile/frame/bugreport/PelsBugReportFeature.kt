package com.pels.mobile.frame.bugreport

import android.app.Application
import com.github.anrwatchdog.ANRWatchDog
import com.pels.mobile.frame.utils.PelsDebugUtils
import com.pels.mobile.frame.preferences.PelsPrefsKeys
import com.pels.mobile.frame.preferences.PelsSharedPrefsProvider

/**
 * BugReport 기능 진입점.
 *
 * - 기본 OFF (prefs)
 * - 켜면: (1) 크래시(uncaught exception) 저장, (2) ANR-WatchDog(옵션) 저장
 * - 기존 앱 로직에 영향 최소화를 위해 idempotent 초기화만 제공한다.
 */
object PelsBugReportFeature {

    private const val DEFAULT_ANR_TIMEOUT_MS = 5_000

    @Volatile
    private var initialized = false

    @Volatile
    private var anrWatchDog: ANRWatchDog? = null

    fun isEnabled(app: Application): Boolean {
        val prefs = PelsSharedPrefsProvider.Companion.getInstance(app).getAppTyped()
        return prefs.getBoolean(PelsPrefsKeys.App.BUG_REPORT_ENABLED, false)
    }

    fun isAnrWatchdogEnabled(app: Application): Boolean {
        val prefs = PelsSharedPrefsProvider.Companion.getInstance(app).getAppTyped()
        return prefs.getBoolean(PelsPrefsKeys.App.BUG_REPORT_ANR_WATCHDOG_ENABLED, false)
    }

    fun setEnabled(app: Application, enabled: Boolean) {
        PelsSharedPrefsProvider.Companion.getInstance(app).getAppTyped()
            .putBoolean(PelsPrefsKeys.App.BUG_REPORT_ENABLED, enabled)
    }

    fun setAnrWatchdogEnabled(app: Application, enabled: Boolean) {
        PelsSharedPrefsProvider.Companion.getInstance(app).getAppTyped()
            .putBoolean(PelsPrefsKeys.App.BUG_REPORT_ANR_WATCHDOG_ENABLED, enabled)
    }

    /**
     * Application.onCreate()에서 호출.
     * - prefs가 OFF면 아무 것도 하지 않는다.
     * - prefs가 ON이면 크래시 핸들러 + (옵션) ANR-WatchDog를 설치한다.
     */
    fun init(app: Application) {
        if (initialized) return
        initialized = true

        if (!isEnabled(app)) return

        installCrashHandler(app)

        if (isAnrWatchdogEnabled(app)) {
            startAnrWatchDog(app)
        }
    }

    private fun installCrashHandler(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val body = buildString {
                    appendLine("type=CRASH")
                    appendLine("thread=${t.name}")
                    appendLine("debuggable=${PelsDebugUtils.isDebuggable(app)}")
                    appendLine()
                    append(e.stackTraceToString())
                }
                PelsBugReportStore.writeTextReport(
                    context = app,
                    prefix = "crash",
                    title = "UncaughtException",
                    body = body
                )
            } catch (_: Throwable) {
                // crash 상황에서 2차 예외로 흐름을 바꾸지 않는다.
            } finally {
                previous?.uncaughtException(t, e)
            }
        }
    }

    private fun startAnrWatchDog(app: Application) {
        // ANR-WatchDog는 별도 thread로 동작. 이미 시작된 경우 중복 시작 방지.
        if (anrWatchDog != null) return

        val wd = ANRWatchDog(DEFAULT_ANR_TIMEOUT_MS)
            .setReportMainThreadOnly()
            .setANRListener { error ->
                try {
                    val body = buildString {
                        appendLine("type=ANR_WATCHDOG")
                        appendLine("timeoutMs=$DEFAULT_ANR_TIMEOUT_MS")
                        appendLine("debuggable=${PelsDebugUtils.isDebuggable(app)}")
                        appendLine()
                        append(error.stackTraceToString())
                    }
                    PelsBugReportStore.writeTextReport(
                        context = app,
                        prefix = "anr",
                        title = "ANR detected by WatchDog",
                        body = body
                    )
                } catch (_: Throwable) {
                    // ignore
                }
            }

        anrWatchDog = wd
        wd.start()
    }
}

