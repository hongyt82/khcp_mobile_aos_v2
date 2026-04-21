package com.pels.mobile.test.urgent

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.Toast
import com.pels.mobile.R
import com.pels.mobile.frame.bugreport.PelsBugReportFeature
import com.pels.mobile.frame.bugreport.PelsBugReportStore
import com.pels.mobile.frame.bugreport.PelsErrorLogFeature
import com.pels.mobile.databinding.ActivityUrgentBugReportBinding
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog
import com.pels.mobile.test.PelsTestBaseActivity
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * prod(릴리즈)에서도 진입 가능한 응급 BugReport 화면.
 * - 로고 롱프레스 → 비번 "urgent" 입력으로 진입
 * - BugReport 활성화/열람/초기화(삭제) 지원
 */
class PelsUrgentBugReportActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityUrgentBugReportBinding

    private var selectedDateDir: File? = null
    private var dateDirs: List<File> = emptyList()
    private var reportFiles: List<File> = emptyList()

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityUrgentBugReportBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.urgent_bug_report_title))

        setupUi()
        reload()
    }

    /**
     * Urgent 화면의 UI 이벤트를 연결한다.
     *
     * - 토글: BugReport/ANR-WatchDog/SystemError(.log) 저장 활성화 상태를 prefs에 저장
     * - 버튼: 목록 갱신, 전체 삭제, ANR 테스트(메인 스레드 블로킹)
     * - 리스트: 폴더 선택 시 파일 목록 로드, 파일 선택 시 로그 뷰어 표시
     */
    private fun setupUi() {
        binding.switchBugReportEnabled.setOnCheckedChangeListener { _, isChecked ->
            PelsBugReportFeature.setEnabled(application, isChecked)
            Toast.makeText(this, "BugReport ${if (isChecked) "ON" else "OFF"}", Toast.LENGTH_SHORT)
                .show()
            reload()
        }
        binding.switchAnrWatchdogEnabled.setOnCheckedChangeListener { _, isChecked ->
            PelsBugReportFeature.setAnrWatchdogEnabled(application, isChecked)
            Toast.makeText(
                this,
                "ANR-WatchDog ${if (isChecked) "ON" else "OFF"}",
                Toast.LENGTH_SHORT
            ).show()
            reload()
        }
        binding.switchErrorLogEnabled.setOnCheckedChangeListener { _, isChecked ->
            PelsErrorLogFeature.setEnabled(application, isChecked)
            Toast.makeText(this, "ErrorLog ${if (isChecked) "ON" else "OFF"}", Toast.LENGTH_SHORT)
                .show()
            reload()
        }

        binding.btnReload.setOnClickListener { reload() }

        binding.btnClearAll.setOnClickListener {
            val root = PelsBugReportStore.getRootDir(this)
            if (!root.exists()) {
                Toast.makeText(this, "삭제할 데이터가 없습니다.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            PelsAppAlertDialog.showJsConfirm(
                context = this,
                message = "누적된 bugReport 데이터를 모두 삭제합니다.\n\n경로: ${root.absolutePath}",
                onConfirm = {
                    val ok = PelsBugReportStore.clearAll(this)
                    Toast.makeText(this, if (ok) "삭제 완료" else "삭제 실패", Toast.LENGTH_SHORT).show()
                    selectedDateDir = null
                    reload()
                },
                onCancel = {}
            )
        }

        binding.btnSimulateAnr.setOnClickListener {
            Toast.makeText(this, "UI thread will freeze for 7s…", Toast.LENGTH_SHORT).show()
            Handler(Looper.getMainLooper()).post {
                try {
                    Thread.sleep(7_000L)
                } catch (_: InterruptedException) {
                }
            }
            // ANR-WatchDog 감지/저장 후 바로 anr 폴더를 확인할 수 있도록 자동 선택
            Handler(Looper.getMainLooper()).postDelayed({
                selectAnrTodayAndReload()
            }, 1_000L)
        }

        binding.listDateDirs.setOnItemClickListener { _, _, position, _ ->
            selectedDateDir = dateDirs.getOrNull(position)
            reloadReports()
        }

        binding.listReports.setOnItemClickListener { _, _, position, _ ->
            val file = reportFiles.getOrNull(position) ?: return@setOnItemClickListener
            showReport(file)
        }
    }

    /**
     * 화면 상태를 “저장소 기준”으로 다시 로드한다.
     *
     * - 스위치 상태: SharedPreferences(pels_app)에서 재조회 후 UI에 반영
     * - 목록: 날짜 폴더 목록 및 선택된 폴더의 파일 목록 재로딩
     *
     * 구현상 스위치 변경 이벤트가 즉시 재귀 호출(reload)을 하므로,
     * 이 메서드는 setOnCheckedChangeListener를 잠시 제거했다가 다시 연결한다.
     */
    private fun reload() {
        binding.switchBugReportEnabled.setOnCheckedChangeListener(null)
        binding.switchAnrWatchdogEnabled.setOnCheckedChangeListener(null)
        binding.switchErrorLogEnabled.setOnCheckedChangeListener(null)

        val enabled = PelsBugReportFeature.isEnabled(application)
        val anrEnabled = PelsBugReportFeature.isAnrWatchdogEnabled(application)
        val errorLogEnabled = PelsErrorLogFeature.isEnabled(application)
        binding.switchBugReportEnabled.isChecked = enabled
        binding.switchAnrWatchdogEnabled.isChecked = anrEnabled
        binding.switchErrorLogEnabled.isChecked = errorLogEnabled
        binding.switchAnrWatchdogEnabled.isEnabled = enabled

        binding.switchBugReportEnabled.setOnCheckedChangeListener { _, isChecked ->
            PelsBugReportFeature.setEnabled(application, isChecked)
            Toast.makeText(this, "BugReport ${if (isChecked) "ON" else "OFF"}", Toast.LENGTH_SHORT)
                .show()
            reload()
        }
        binding.switchAnrWatchdogEnabled.setOnCheckedChangeListener { _, isChecked ->
            PelsBugReportFeature.setAnrWatchdogEnabled(application, isChecked)
            Toast.makeText(
                this,
                "ANR-WatchDog ${if (isChecked) "ON" else "OFF"}",
                Toast.LENGTH_SHORT
            ).show()
            reload()
        }
        binding.switchErrorLogEnabled.setOnCheckedChangeListener { _, isChecked ->
            PelsErrorLogFeature.setEnabled(application, isChecked)
            Toast.makeText(this, "ErrorLog ${if (isChecked) "ON" else "OFF"}", Toast.LENGTH_SHORT)
                .show()
            reload()
        }

        reloadDateDirs()
        reloadReports()
    }

    /**
     * 날짜 폴더 목록을 로드하여 리스트에 표시한다.
     *
     * 현재 지원하는 상위 타입 폴더:
     * - `crash/YYYY-MM-DD` (크래시 리포트)
     * - `anr/YYYY-MM-DD` (ANR-WatchDog 리포트)
     * - `etc/YYYY-MM-DD` (기타 txt 리포트)
     * - `systemError/YYYY-MM-DD` (에러 로그 .log)
     */
    private fun reloadDateDirs() {
        val root = PelsBugReportStore.getRootDir(this)
        val crashDays = PelsBugReportStore.listDateDirsByType(this, "crash")
        val anrDays = PelsBugReportStore.listDateDirsByType(this, "anr")
        val etcDays = PelsBugReportStore.listDateDirsByType(this, "etc")

        // systemError/YYYY-MM-DD (error log)
        val systemErrorDir = File(root, "systemError")
        val systemErrorDays = if (systemErrorDir.exists() && systemErrorDir.isDirectory) {
            systemErrorDir.listFiles()
                ?.filter { it.isDirectory }
                ?.sortedByDescending { it.name }
                ?: emptyList()
        } else emptyList()

        dateDirs = (crashDays + anrDays + etcDays + systemErrorDays).sortedByDescending { it.name }
        if (selectedDateDir == null && dateDirs.isNotEmpty()) {
            selectedDateDir = dateDirs.first()
        }
        val labels = dateDirs.map { dir ->
            val parent = dir.parentFile?.name ?: "unknown"
            "$parent/${dir.name}"
        }
        binding.listDateDirs.adapter =
            ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        binding.tvRootPath.text = PelsBugReportStore.getRootDir(this).absolutePath
    }

    /**
     * 선택된 폴더([selectedDateDir]) 기준으로 파일 목록을 로드한다.
     *
     * - `systemError/YYYY-MM-DD`: `.log` 파일을 표시
     * - 그 외(crash/anr/etc): `.txt` 리포트를 표시
     */
    private fun reloadReports() {
        val dir = selectedDateDir
        reportFiles = if (dir == null) {
            emptyList()
        } else if (dir.parentFile?.name == "systemError") {
            // systemError/YYYY-MM-DD 하위에는 .log 파일이 저장된다.
            dir.listFiles()
                ?.filter { it.isFile && it.extension.equals("log", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
        } else {
            PelsBugReportStore.listReportsInDateDir(dir)
        }
        val labels = reportFiles.map { it.name }
        binding.listReports.adapter =
            ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        val parent = dir?.parentFile?.name
        binding.tvSelectedDate.text =
            if (dir == null) "(no date selected)" else "${parent ?: "unknown"}/${dir.name}"
        binding.tvReportCount.text = "count=${reportFiles.size}"
    }

    /**
     * ANR 테스트 실행 후, 오늘 날짜의 `anr/YYYY-MM-DD` 폴더로 자동 이동한다.
     * 사용자가 같은 화면에서 바로 ANR 리포트(.txt) 생성 여부를 확인할 수 있게 하기 위한 UX다.
     */
    private fun selectAnrTodayAndReload() {
        // dateDirs는 reload()에서 갱신되지만, 사용자가 ANR 테스트만 누르는 케이스를 대비해 여기서도 갱신
        reloadDateDirs()
        val today = nowDate("yyyy-MM-dd")
        val anrDir = dateDirs.firstOrNull { it.parentFile?.name == "anr" && it.name == today }
        if (anrDir == null) {
            Toast.makeText(this, "ANR 폴더가 아직 생성되지 않았습니다. (anr/$today)", Toast.LENGTH_SHORT).show()
            return
        }
        selectedDateDir = anrDir
        reloadReports()
    }

    /**
     * 내부 저장용 날짜 포맷 유틸.
     * 폴더명(yyyy-MM-dd) 탐색에 사용한다.
     */
    private fun nowDate(pattern: String): String {
        val formatter = DateTimeFormatter.ofPattern(pattern)
        val zdt = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(ZoneId.systemDefault())
        return formatter.format(zdt)
    }

    /**
     * 파일을 읽어 “로그 뷰어 다이얼로그”로 표시한다.
     *
     * - `.txt`(ANR/Crash/etc) 또는 `.log`(systemError) 모두 동일 UI로 표시
     * - 긴 텍스트/스택트레이스 가독성을 위해 monospace + selectable + scroll을 사용한다.
     */
    private fun showReport(file: File) {
        val text = try {
            PelsBugReportStore.readReport(file)
        } catch (e: Exception) {
            "읽기 실패: ${e.message}"
        }
        val meta = buildString {
            appendLine("path=${file.absolutePath}")
            appendLine("size=${file.length()} bytes")
            appendLine("modified=${file.lastModified()}")
        }
        PelsAppAlertDialog.showLogViewer(
            context = this,
            title = file.name,
            meta = meta,
            body = text
        )
    }
}

