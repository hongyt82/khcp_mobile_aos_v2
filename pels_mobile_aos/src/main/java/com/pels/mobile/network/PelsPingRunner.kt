package com.pels.mobile.network

import kotlinx.coroutines.delay
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

/**
 * 공통 Ping 테스트 프레임.
 *
 * - URL/host 문자열 + 포트/기간 설정을 받아 DNS 해석 및 TCP 연결 시도를 수행.
 * - Activity/Fragment에서는 콜백(onLog/onStats)을 통해 UI 를 자유롭게 구성한다.
 *
 * 사용 예 (코루틴 내):
 *
 * val config = PelsPingConfig(targetInput = "...", port = 443, durationSec = 10)
 * val summary = PelsPingRunner.runPing(
 *     config = config,
 *     onLog = { line -> withContext(Dispatchers.Main) { appendResult(line) } },
 *     onStats = { attempts, success, rtts -> withContext(Dispatchers.Main) { updateStats(attempts, success, rtts) } }
 * )
 */
object PelsPingRunner {

    data class PelsPingConfig(
        val targetInput: String,
        val port: Int? = null,
        val durationSec: Int? = null,
        val maxAttemptsPerPort: Int = 5,
        val fixedModeDelayMillis: Long = 500L,
        val intervalModeDelayMillis: Long = 1000L,
        val connectTimeoutMillis: Int = 3000
    )

    data class PelsPingSummary(
        val connected: Boolean,
        val attempts: Int,
        val successCount: Int,
        val rtts: List<Long>,
        val logs: List<String>
    )

    /**
     * Ping 실행. 반드시 코루틴(예: IO 디스패처)에서 호출할 것.
     *
     * @param config 설정 (타겟, 포트, 기간 등)
     * @param onLog 각 단계별 로그 라인을 전달받는 콜백 (선택)
     * @param onStats 시도/성공/RTT 통계를 전달받는 콜백 (선택)
     */
    suspend fun runPing(
        config: PelsPingConfig,
        onLog: suspend (String) -> Unit = {},
        onStats: suspend (attempts: Int, successCount: Int, rtts: List<Long>) -> Unit = { _, _, _ -> }
    ): PelsPingSummary {
        val logs = mutableListOf<String>()

        suspend fun log(line: String) {
            logs += line
            onLog(line)
        }

        val url = kotlin.runCatching {
            val input = config.targetInput
            if (input.startsWith("http://") || input.startsWith("https://")) {
                URL(input)
            } else {
                URL("https://$input")
            }
        }.getOrElse {
            log("URL 파싱 실패: ${it.message}")
            return PelsPingSummary(
                connected = false,
                attempts = 0,
                successCount = 0,
                rtts = emptyList(),
                logs = logs.toList()
            )
        }

        val host = url.host.ifBlank { config.targetInput }
        log("호스트: $host")

        // 1) DNS 해석
        val inet = kotlin.runCatching {
            InetAddress.getByName(host)
        }.fold(
            onSuccess = {
                log("DNS 해석 성공: ${it.hostAddress}")
                it
            },
            onFailure = {
                log("DNS 해석 실패: ${it.message}")
                null
            }
        )

        if (inet == null) {
            return PelsPingSummary(
                connected = false,
                attempts = 0,
                successCount = 0,
                rtts = emptyList(),
                logs = logs.toList()
            )
        }

        // 2) 포트 후보 계산
        val portsToTry = if (config.port != null && config.port in 1..65535) {
            listOf(config.port)
        } else {
            listOf(
                if (url.port > 0) url.port else url.defaultPort.takeIf { it > 0 } ?: 443,
                80
            ).distinct()
        }
        log("테스트 포트 후보: ${portsToTry.joinToString()}")

        var connected = false
        val rtts = mutableListOf<Long>()
        var attempts = 0
        var successCount = 0

        suspend fun notifyStats() = onStats(attempts, successCount, rtts.toList())

        if (config.durationSec != null && config.durationSec > 0) {
            // Interval 모드: 지정된 기간 동안 첫 번째 포트 대상으로 연속 측정
            val port = portsToTry.first()
            log("Interval 모드: 포트 $port, 기간=${config.durationSec}s, 약 1초 간격으로 연속 측정합니다.")
            val endTime = System.currentTimeMillis() + config.durationSec * 1000L
            while (System.currentTimeMillis() < endTime) {
                attempts++
                val start = System.currentTimeMillis()
                val ok = kotlin.runCatching {
                    Socket().use { socket ->
                        socket.connect(
                            InetSocketAddress(inet, port),
                            config.connectTimeoutMillis
                        )
                    }
                }.isSuccess
                val rtt = System.currentTimeMillis() - start
                if (ok) {
                    successCount++
                    rtts += rtt
                    log("[$attempts] TCP 연결 성공: ${inet.hostAddress}:$port (RTT ≈ ${rtt}ms)")
                    connected = true
                } else {
                    log("[$attempts] TCP 연결 실패: ${inet.hostAddress}:$port (타임아웃 또는 차단)")
                }
                notifyStats()
                delay(config.intervalModeDelayMillis)
            }
        } else {
            // 고정 횟수 모드: 각 포트에 대해 최대 maxAttemptsPerPort 회 측정
            outer@ for (port in portsToTry) {
                log("포트 $port 에 대해 최대 ${config.maxAttemptsPerPort}회 시도합니다.")
                for (i in 1..config.maxAttemptsPerPort) {
                    attempts++
                    val start = System.currentTimeMillis()
                    val ok = kotlin.runCatching {
                        Socket().use { socket ->
                            socket.connect(
                                InetSocketAddress(inet, port),
                                config.connectTimeoutMillis
                            )
                        }
                    }.isSuccess
                    val rtt = System.currentTimeMillis() - start
                    if (ok) {
                        successCount++
                        rtts += rtt
                        log("[$attempts] TCP 연결 성공: ${inet.hostAddress}:$port (RTT ≈ ${rtt}ms)")
                        connected = true
                    } else {
                        log("[$attempts] TCP 연결 실패: ${inet.hostAddress}:$port (타임아웃 또는 차단)")
                    }
                    notifyStats()
                    if (i < config.maxAttemptsPerPort) delay(config.fixedModeDelayMillis)
                }
                if (connected) break@outer
            }
        }

        if (!connected) {
            log("최종 결과: DNS는 응답했지만, 시도한 포트들로는 TCP 연결에 실패했습니다.")
        } else {
            log("최종 결과: 도메인에 대한 TCP 연결이 성공했습니다.")
        }

        return PelsPingSummary(
            connected = connected,
            attempts = attempts,
            successCount = successCount,
            rtts = rtts.toList(),
            logs = logs.toList()
        )
    }
}

