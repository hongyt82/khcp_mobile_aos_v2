package com.pels.mobile.frame.network

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags

/**
 * 단말 네트워크 상태를 실시간으로 감지하고 [state]로 Observing 할 수 있게 하는 프레임.
 *
 * - 앱이 살아 있는 동안 지속 감지 (Application에서 init 한 번 호출).
 * - [state]를 Observe 하면 네트워크 변경 시마다 [PelsNetworkState] 수신.
 * - 헤더 네트워크 표기 등 공통 UI에서 동일한 상태를 구독해 사용.
 *
 * 초록: 양호, 빨강: 차단/두절, 노랑: 신호 약함.
 */
object PelsNetworkMonitor {

    private const val COLOR_GOOD = 0xFF66BB6A.toInt()      // 초록
    private const val COLOR_BLOCKED = 0xFFE53935.toInt()   // 빨강
    private const val COLOR_WEAK = 0xFFFFA726.toInt()      // 노랑
    private const val COLOR_UNKNOWN = 0xFF9E9E9E.toInt()   // 회색

    private val _state = MutableLiveData<PelsNetworkState>(PelsNetworkState.UNKNOWN)
    val state: LiveData<PelsNetworkState> = _state

    private var connectivityManager: ConnectivityManager? = null
    private var callback: ConnectivityManager.NetworkCallback? = null

    /**
     * Application.onCreate()에서 한 번 호출. 이후 앱 생존 동안 계속 감지.
     */
    @JvmStatic
    fun init(application: Application) {
        if (connectivityManager != null) return
        val cm =
            application.getSystemService(Application.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
        connectivityManager = cm
        PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "init: registerDefaultNetworkCallback")
        registerDefaultNetworkCallback(cm)
    }

    private fun registerDefaultNetworkCallback(cm: ConnectivityManager) {
        callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val caps = cm.getNetworkCapabilities(network) ?: run {
                    _state.postValue(PelsNetworkState.WEAK)
                    PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "onAvailable network=$network caps=null -> state=WEAK")
                    return
                }
                val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                val s = if (validated) PelsNetworkState.GOOD else PelsNetworkState.WEAK
                _state.postValue(s)
                PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "onAvailable network=$network validated=$validated -> state=$s")
            }

            override fun onLost(network: Network) {
                _state.postValue(PelsNetworkState.BLOCKED)
                PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "onLost network=$network -> state=BLOCKED")
            }

            override fun onUnavailable() {
                _state.postValue(PelsNetworkState.BLOCKED)
                PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "onUnavailable -> state=BLOCKED")
            }

            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities
            ) {
                val validated =
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                val s = if (validated) PelsNetworkState.GOOD else PelsNetworkState.WEAK
                _state.postValue(s)
                PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "onCapabilitiesChanged network=$network validated=$validated -> state=$s")
            }
        }
        cm.registerDefaultNetworkCallback(callback!!)
        PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "registerDefaultNetworkCallback: registered")
        val active = cm.activeNetwork
        if (active != null) {
            val caps = cm.getNetworkCapabilities(active)
            if (caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                _state.postValue(PelsNetworkState.GOOD)
                PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "initial state after register: active=$active -> GOOD")
            } else if (caps != null) {
                _state.postValue(PelsNetworkState.WEAK)
                PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "initial state after register: active=$active -> WEAK")
            } else {
                PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "initial state after register: active=$active caps=null -> (unchanged)")
            }
        } else {
            _state.postValue(PelsNetworkState.BLOCKED)
            PelsAppLog.d(PelsLogTags.NETWORK_MONITOR, "initial state after register: no active network -> BLOCKED")
        }
    }

    /** [PelsNetworkState]에 대응하는 헤더 표시용 색상 (ARGB). */
    @JvmStatic
    fun stateToColor(state: PelsNetworkState): Int = when (state) {
        PelsNetworkState.GOOD -> COLOR_GOOD
        PelsNetworkState.BLOCKED -> COLOR_BLOCKED
        PelsNetworkState.WEAK -> COLOR_WEAK
        PelsNetworkState.UNKNOWN -> COLOR_UNKNOWN
    }
}
