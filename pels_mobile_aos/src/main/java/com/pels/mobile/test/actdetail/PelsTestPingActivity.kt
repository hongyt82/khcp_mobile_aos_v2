package com.pels.mobile.test.actdetail

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestPingBinding
import com.pels.mobile.frame.network.PelsNetworkMonitor
import com.pels.mobile.frame.network.PelsNetworkState
import com.pels.mobile.test.PelsTestBaseActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pels.mobile.frame.network.PelsPingRunner

/**
 * 단말 네트워크 상태 및 특정 도메인(URL) 접속 가능 여부를 확인하는 Ping 테스트 Activity.
 *
 * - 상단 상태: [PelsNetworkMonitor]의 state(GOOD/WEAK/BLOCKED/UNKNOWN)를 그대로 표시.
 * - 입력: http/https 포함 URL 또는 host만 입력 가능.
 * - 테스트: DNS 해석 + TCP 연결 시도(기본 443 → 80 순) 결과를 로그 형식으로 출력.
 *
 * MDM/전용망 환경에서는 단말 정책·USIM·위치에 따라 결과가 달라질 수 있으며,
 * 이 Activity는 단말에서 실제로 보이는 네트워크 상태를 그대로 보여 주는 용도로만 사용한다.
 */
class PelsTestPingActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestPingBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestPingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_ping))

        setupNetworkStateObserver()
        setupUi()
    }

    private fun setupNetworkStateObserver() {
        PelsNetworkMonitor.state.observe(this) { state ->
            val label = when (state) {
                PelsNetworkState.GOOD -> "GOOD (정상)"
                PelsNetworkState.WEAK -> "WEAK (약함/검증 안 됨)"
                PelsNetworkState.BLOCKED -> "BLOCKED (차단/두절)"
                PelsNetworkState.UNKNOWN -> "UNKNOWN"
            }
            binding.tvNetworkStateValue.text = label
            val color = PelsNetworkMonitor.stateToColor(state)
            binding.viewNetworkStateBar.setBackgroundColor(color)
            // 네트워크 유형은 ConnectivityManager에서 직접 조회
            binding.tvNetworkTypeValue.text = getCurrentNetworkType()
        }
    }

    private fun setupUi() {
        binding.btnRunPing.setOnClickListener {
            val target = binding.etTargetHost.text?.toString()?.trim().orEmpty()
            if (target.isEmpty()) {
                Toast.makeText(this, "도메인 또는 URL을 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val portText = binding.etTargetPort.text?.toString()?.trim().orEmpty()
            val port = portText.toIntOrNull()
            if (portText.isNotEmpty() && (port == null || port <= 0 || port > 65535)) {
                Toast.makeText(this, "포트는 1~65535 사이의 숫자로 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val durationText = binding.etDurationSeconds.text?.toString()?.trim().orEmpty()
            val durationSec = durationText.toIntOrNull()
            if (durationText.isNotEmpty() && (durationSec == null || durationSec <= 0)) {
                Toast.makeText(this, "기간(초)은 1 이상의 숫자로 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            runPing(target, port, durationSec)
        }
    }

    private fun getCurrentNetworkType(): String {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return "알 수 없음"
        val network = cm.activeNetwork ?: return "NO ACTIVE NETWORK"
        val caps = cm.getNetworkCapabilities(network) ?: return "UNKNOWN"
        val types = mutableListOf<String>()
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) types += "WIFI"
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) types += "CELLULAR"
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) types += "ETHERNET"
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) types += "VPN"
        if (types.isEmpty()) return "UNKNOWN"
        return types.joinToString(" / ")
    }

    private fun appendResult(line: String) {
        val current = binding.tvPingResult.text?.toString().orEmpty()
        binding.tvPingResult.text = if (current.isBlank() || current == "결과가 여기 표시됩니다.") {
            line
        } else {
            "$current\n$line"
        }
        // 결과가 추가될 때마다 스크롤을 맨 아래로 이동
        binding.pingScrollView.post {
            binding.pingScrollView.fullScroll(android.view.View.FOCUS_DOWN)
        }
    }

    private fun runPing(targetInput: String, userPort: Int?, durationSec: Int?) {
        val durationInfo = if (durationSec != null) " duration=${durationSec}s" else ""
        appendResult("▶ 테스트 시작: $targetInput" + if (userPort != null) " (port=$userPort)" else "" + durationInfo)

        lifecycleScope.launch(Dispatchers.IO) {
            val config = PelsPingRunner.PelsPingConfig(
                targetInput = targetInput,
                port = userPort,
                durationSec = durationSec
            )

            PelsPingRunner.runPing(
                config = config,
                onLog = { line ->
                    withContext(Dispatchers.Main) {
                        appendResult(line)
                    }
                },
                onStats = { attempts, successCount, rtts ->
                    updatePingStatsOnMain(attempts, successCount, rtts)
                }
            )
        }
    }

    private suspend fun updatePingStatsOnMain(
        attempts: Int,
        successCount: Int,
        rtts: List<Long>
    ) {
        withContext(Dispatchers.Main) {
            val text = if (attempts == 0 || rtts.isEmpty()) {
                "시도: ${attempts}회, 성공: ${successCount}회, RTT 데이터 없음"
            } else {
                val min = rtts.minOrNull() ?: 0L
                val max = rtts.maxOrNull() ?: 0L
                val avg = rtts.average().toLong()
                "시도: ${attempts}회, 성공: ${successCount}회\nRTT(ms) min=$min / max=$max / avg≈$avg"
            }
            binding.tvPingStats.text = text
        }
    }
}

