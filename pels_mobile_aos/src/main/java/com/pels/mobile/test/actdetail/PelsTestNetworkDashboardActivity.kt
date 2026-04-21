package com.pels.mobile.test.actdetail

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.SystemClock
import android.telephony.TelephonyManager
import androidx.core.view.isVisible
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestNetworkDashboardBinding
import com.pels.mobile.test.PelsTestBaseActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 네트워크 대시보드(테스트):
 * - 단말 전체 Tx/Rx 트래픽(초당 delta) 실시간 표시
 * - 현재 네트워크 타입(WIFI/CELLULAR/기타) + 신호세기(평균 이상/이하) 실시간 표시
 * - 특정 URL 다운로드/업로드 속도 측정(스트리밍 기반)
 *
 * 주의:
 * - "단말 전체 트래픽"은 TrafficStats total 기반이므로 다른 앱 트래픽도 포함될 수 있다.
 * - 셀룰러 신호 레벨은 단말/권한/OS 정책에 따라 null일 수 있어 best-effort로 표시한다.
 */
class PelsTestNetworkDashboardActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestNetworkDashboardBinding

    // Android에서 invalid RSSI로 널리 쓰이는 값. (프레임워크 상수 노출이 환경에 따라 달라 직접 상수로 둔다)
    private val INVALID_RSSI_DBM = -127

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var monitorJob: Job? = null
    private var downloadJob: Job? = null
    private var uploadJob: Job? = null

    // rolling average (last N samples)
    private val rssiSamples = ArrayDeque<Int>()
    private val cellLevelSamples = ArrayDeque<Int>()
    private val sampleWindow = 30

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestNetworkDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_network_dashboard))

        binding.btnStartMonitor.setOnClickListener { startMonitor() }
        binding.btnStopMonitor.setOnClickListener { stopMonitor() }

        binding.btnStartDownload.setOnClickListener { startDownload() }
        binding.btnStopDownload.setOnClickListener { stopDownload() }

        binding.btnStartUpload.setOnClickListener { startUpload() }
        binding.btnStopUpload.setOnClickListener { stopUpload() }

        // 기본값(필요 시 바꿔서 테스트)
        binding.etDownloadUrl.setText("https://speed.hetzner.de/10MB.bin")
        binding.etUploadUrl.setText("") // 서버가 없으면 빈 값으로 둔다.
        binding.etUploadBytes.setText((5L * 1024 * 1024).toString())

        startMonitor()
    }

    override fun onDestroy() {
        stopDownload()
        stopUpload()
        stopMonitor()
        scope.launch { scope.coroutineContext[Job]?.cancel() }
        ioScope.launch { ioScope.coroutineContext[Job]?.cancel() }
        super.onDestroy()
    }

    private fun startMonitor() {
        if (monitorJob?.isActive == true) return
        binding.btnStartMonitor.isEnabled = false
        binding.btnStopMonitor.isEnabled = true

        monitorJob = scope.launch {
            var lastRx = TrafficStats.getTotalRxBytes()
            var lastTx = TrafficStats.getTotalTxBytes()
            var lastTs = SystemClock.elapsedRealtime()

            while (isActive) {
                val nowRx = TrafficStats.getTotalRxBytes()
                val nowTx = TrafficStats.getTotalTxBytes()
                val nowTs = SystemClock.elapsedRealtime()
                val dtMs = max(1L, nowTs - lastTs)

                val rxDelta = max(0L, nowRx - lastRx)
                val txDelta = max(0L, nowTx - lastTx)

                val rxBps = rxDelta * 1000.0 / dtMs.toDouble()
                val txBps = txDelta * 1000.0 / dtMs.toDouble()

                binding.tvTrafficTotal.text = getString(
                    R.string.test_network_dash_total_format,
                    formatBytes(nowRx),
                    formatBytes(nowTx)
                )
                binding.tvTrafficRate.text = getString(
                    R.string.test_network_dash_rate_format,
                    formatBps(rxBps),
                    formatBps(txBps)
                )

                updateNetworkAndSignalUi()

                lastRx = nowRx
                lastTx = nowTx
                lastTs = nowTs
                delay(1000)
            }
        }
    }

    private fun stopMonitor() {
        monitorJob?.cancel()
        monitorJob = null
        binding.btnStartMonitor.isEnabled = true
        binding.btnStopMonitor.isEnabled = false
    }

    private fun updateNetworkAndSignalUi() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(network)

        val type = when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "WIFI"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "CELLULAR"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "ETHERNET"
            else -> "UNKNOWN"
        }
        binding.tvNetworkType.text = getString(R.string.test_network_dash_network_type_format, type)

        // WIFI RSSI
        val wifiRssi: Int? = runCatching {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            wm.connectionInfo?.rssi
        }.getOrNull()
            ?.takeIf { it != INVALID_RSSI_DBM }

        if (type == "WIFI" && wifiRssi != null) {
            rssiSamples.addLast(wifiRssi)
            while (rssiSamples.size > sampleWindow) rssiSamples.removeFirst()

            val avg = averageOf(rssiSamples)
            val level = wifiLevelFromRssi(avg)
            val label =
                if (level >= 3) getString(R.string.test_network_dash_signal_above) else getString(
                    R.string.test_network_dash_signal_below
                )

            binding.tvSignal.text = getString(
                R.string.test_network_dash_wifi_signal_format,
                wifiRssi,
                avg,
                level,
                label
            )
            return
        }

        // CELLULAR signalStrength.level (best-effort)
        if (type == "CELLULAR") {
            val level: Int? = runCatching {
                val tm = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                tm.signalStrength?.level
            }.getOrNull()

            if (level != null) {
                cellLevelSamples.addLast(level)
                while (cellLevelSamples.size > sampleWindow) cellLevelSamples.removeFirst()
                val avg = averageOf(cellLevelSamples)
                val label =
                    if (avg >= 3.0) getString(R.string.test_network_dash_signal_above) else getString(
                        R.string.test_network_dash_signal_below
                    )
                binding.tvSignal.text = getString(
                    R.string.test_network_dash_cell_signal_format,
                    level,
                    avg,
                    label
                )
            } else {
                binding.tvSignal.text = getString(R.string.test_network_dash_signal_unavailable)
            }
            return
        }

        binding.tvSignal.text = getString(R.string.test_network_dash_signal_unavailable)
    }

    private fun averageOf(values: ArrayDeque<Int>): Double {
        if (values.isEmpty()) return 0.0
        var sum = 0L
        values.forEach { sum += it.toLong() }
        return sum.toDouble() / values.size.toDouble()
    }

    private fun startDownload() {
        val url = binding.etDownloadUrl.text?.toString()?.trim().orEmpty()
        if (url.isBlank()) return
        if (downloadJob?.isActive == true) return

        binding.btnStartDownload.isEnabled = false
        binding.btnStopDownload.isEnabled = true
        binding.progressDownload.isVisible = true
        binding.tvDownloadResult.text = getString(R.string.test_network_dash_working)

        downloadJob = ioScope.launch {
            val startMs = SystemClock.elapsedRealtime()
            var bytesRead = 0L

            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                    connectTimeout = 10_000
                    readTimeout = 20_000
                }
                try {
                    conn.connect()
                    if (conn.responseCode !in 200..299) {
                        throw IllegalStateException("http ${conn.responseCode} ${conn.responseMessage}")
                    }
                    BufferedInputStream(conn.inputStream).use { input ->
                        val buf = ByteArray(DEFAULT_BUF)
                        while (isActive) {
                            val n = input.read(buf)
                            if (n < 0) break
                            bytesRead += n.toLong()
                            val elapsed = max(1L, SystemClock.elapsedRealtime() - startMs)
                            val mbps = bytesRead * 8.0 / elapsed.toDouble() / 1000.0
                            scope.launch {
                                binding.tvDownloadResult.text = getString(
                                    R.string.test_network_dash_download_format,
                                    formatBytes(bytesRead),
                                    elapsed / 1000.0,
                                    mbps
                                )
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                scope.launch {
                    binding.tvDownloadResult.text = getString(
                        R.string.test_network_dash_error_format,
                        e.message ?: e.javaClass.simpleName
                    )
                }
            } finally {
                scope.launch {
                    binding.progressDownload.isVisible = false
                    binding.btnStartDownload.isEnabled = true
                    binding.btnStopDownload.isEnabled = false
                }
            }
        }
    }

    private fun stopDownload() {
        downloadJob?.cancel()
        downloadJob = null
        binding.progressDownload.isVisible = false
        binding.btnStartDownload.isEnabled = true
        binding.btnStopDownload.isEnabled = false
    }

    private fun startUpload() {
        val url = binding.etUploadUrl.text?.toString()?.trim().orEmpty()
        val bytesToSend = binding.etUploadBytes.text?.toString()?.trim()?.toLongOrNull() ?: 0L
        if (url.isBlank() || bytesToSend <= 0L) return
        if (uploadJob?.isActive == true) return

        binding.btnStartUpload.isEnabled = false
        binding.btnStopUpload.isEnabled = true
        binding.progressUpload.isVisible = true
        binding.tvUploadResult.text = getString(R.string.test_network_dash_working)

        uploadJob = ioScope.launch {
            val payload =
                ByteArray(bytesToSend.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()) { 0x41 }
            val startMs = SystemClock.elapsedRealtime()
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    instanceFollowRedirects = true
                    connectTimeout = 10_000
                    readTimeout = 20_000
                    setRequestProperty("Content-Type", "application/octet-stream")
                    setFixedLengthStreamingMode(payload.size)
                }
                val code: Int
                try {
                    BufferedOutputStream(conn.outputStream).use { out ->
                        out.write(payload)
                        out.flush()
                    }
                    code = conn.responseCode
                } finally {
                    conn.disconnect()
                }
                val elapsed = max(1L, SystemClock.elapsedRealtime() - startMs)
                val mbps = payload.size.toLong() * 8.0 / elapsed.toDouble() / 1000.0
                scope.launch {
                    binding.tvUploadResult.text = getString(
                        R.string.test_network_dash_upload_format,
                        payload.size.toLong(),
                        code,
                        elapsed / 1000.0,
                        mbps
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                scope.launch {
                    binding.tvUploadResult.text = getString(
                        R.string.test_network_dash_error_format,
                        e.message ?: e.javaClass.simpleName
                    )
                }
            } finally {
                scope.launch {
                    binding.progressUpload.isVisible = false
                    binding.btnStartUpload.isEnabled = true
                    binding.btnStopUpload.isEnabled = false
                }
            }
        }
    }

    private fun stopUpload() {
        uploadJob?.cancel()
        uploadJob = null
        binding.progressUpload.isVisible = false
        binding.btnStartUpload.isEnabled = true
        binding.btnStopUpload.isEnabled = false
    }

    private fun wifiLevelFromRssi(rssiAvg: Double): Int {
        // WifiManager.calculateSignalLevel is deprecated on some, so keep simple mapping.
        // -50 ~ -60: 매우 좋음(4), -60 ~ -67: 좋음(3), -67 ~ -75: 보통(2), -75 ~ -85: 나쁨(1), 그 이하: 매우 나쁨(0)
        return when {
            rssiAvg >= -60 -> 4
            rssiAvg >= -67 -> 3
            rssiAvg >= -75 -> 2
            rssiAvg >= -85 -> 1
            else -> 0
        }
    }

    private fun formatBytes(bytes: Long): String {
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.2f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.2f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    private fun formatBps(bps: Double): String {
        val kbps = bps / 1024.0
        val mbps = kbps / 1024.0
        return when {
            mbps >= 1 -> String.format(Locale.US, "%.2f MB/s", mbps)
            kbps >= 1 -> String.format(Locale.US, "%.2f KB/s", kbps)
            else -> String.format(Locale.US, "%.0f B/s", bps)
        }
    }

    companion object {
        private const val DEFAULT_BUF = 8 * 1024
    }
}

