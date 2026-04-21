package com.pels.mobile

import android.app.Application
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.network.PelsNetworkMonitor
import com.pels.mobile.frame.runtime.PelsAppRuntime
import com.pels.mobile.frame.bugreport.PelsBugReportFeature

/**
 * 앱 전역 Application 클래스.
 * - [AppLog] 초기화
 * - [AppRuntime] 초기화 (전역 런타임 상태·플래그는 [AppRuntime]에서 참조)
 */
class PelsAppX : Application() {

    override fun onCreate() {
        super.onCreate()
        PelsAppLog.init(this)
        PelsAppRuntime.init(this)
        PelsNetworkMonitor.init(this)
        PelsBugReportFeature.init(this)
    }
}
