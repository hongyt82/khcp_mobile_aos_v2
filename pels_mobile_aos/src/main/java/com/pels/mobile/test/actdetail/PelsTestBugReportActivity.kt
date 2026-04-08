package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.Toast
import com.pels.mobile.R
import com.pels.mobile.utils.bugreport.PelsBugReportFeature
import com.pels.mobile.utils.bugreport.PelsBugReportStore
import com.pels.mobile.databinding.ActivityTestBugReportBinding
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog
import com.pels.mobile.test.PelsTestBaseActivity
import java.io.File

class PelsTestBugReportActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestBugReportBinding

    private var selectedDateDir: File? = null
    private var dateDirs: List<File> = emptyList()
    private var reportFiles: List<File> = emptyList()

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestBugReportBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_bug_report))

        setupUi()
        reload()
    }

    private fun setupUi() {
        binding.switchBugReportEnabled.setOnCheckedChangeListener { _, isChecked ->
            PelsBugReportFeature.setEnabled(application, isChecked)
            Toast.makeText(this, "BugReport ${if (isChecked) "ON" else "OFF"}", Toast.LENGTH_SHORT).show()
            reload()
        }
        binding.switchAnrWatchdogEnabled.setOnCheckedChangeListener { _, isChecked ->
            PelsBugReportFeature.setAnrWatchdogEnabled(application, isChecked)
            Toast.makeText(this, "ANR-WatchDog ${if (isChecked) "ON" else "OFF"}", Toast.LENGTH_SHORT).show()
            reload()
        }

        binding.btnReload.setOnClickListener { reload() }

        binding.btnSimulateCrash.setOnClickListener {
            // 저장되는지 확인하기 위한 강제 크래시 (uncaught)
            throw RuntimeException("Test crash from PelsTestBugReportActivity")
        }

        binding.btnSimulateAnr.setOnClickListener {
            // 메인 스레드 블로킹으로 ANR-WatchDog 감지 유도 (기본 5초)
            Toast.makeText(this, "UI thread will freeze for 7s…", Toast.LENGTH_SHORT).show()
            Handler(Looper.getMainLooper()).post {
                try {
                    Thread.sleep(7_000L)
                } catch (_: InterruptedException) {
                }
            }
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

    private fun reload() {
        binding.switchBugReportEnabled.setOnCheckedChangeListener(null)
        binding.switchAnrWatchdogEnabled.setOnCheckedChangeListener(null)

        val enabled = PelsBugReportFeature.isEnabled(application)
        val anrEnabled = PelsBugReportFeature.isAnrWatchdogEnabled(application)
        binding.switchBugReportEnabled.isChecked = enabled
        binding.switchAnrWatchdogEnabled.isChecked = anrEnabled
        binding.switchAnrWatchdogEnabled.isEnabled = enabled

        binding.switchBugReportEnabled.setOnCheckedChangeListener { _, isChecked ->
            PelsBugReportFeature.setEnabled(application, isChecked)
            Toast.makeText(this, "BugReport ${if (isChecked) "ON" else "OFF"}", Toast.LENGTH_SHORT).show()
            reload()
        }
        binding.switchAnrWatchdogEnabled.setOnCheckedChangeListener { _, isChecked ->
            PelsBugReportFeature.setAnrWatchdogEnabled(application, isChecked)
            Toast.makeText(this, "ANR-WatchDog ${if (isChecked) "ON" else "OFF"}", Toast.LENGTH_SHORT).show()
            reload()
        }

        reloadDateDirs()
        reloadReports()
    }

    private fun reloadDateDirs() {
        val crashDays = PelsBugReportStore.listDateDirsByType(this, "crash")
        val anrDays = PelsBugReportStore.listDateDirsByType(this, "anr")
        val etcDays = PelsBugReportStore.listDateDirsByType(this, "etc")
        dateDirs = (crashDays + anrDays + etcDays).sortedByDescending { it.name }
        if (selectedDateDir == null && dateDirs.isNotEmpty()) {
            selectedDateDir = dateDirs.first()
        }
        val labels = dateDirs.map { dir ->
            val type = dir.parentFile?.name ?: "unknown"
            "$type/${dir.name}"
        }
        binding.listDateDirs.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        binding.tvRootPath.text = PelsBugReportStore.getRootDir(this).absolutePath
    }

    private fun reloadReports() {
        val dir = selectedDateDir
        reportFiles = if (dir != null) PelsBugReportStore.listReportsInDateDir(dir) else emptyList()
        val labels = reportFiles.map { it.name }
        binding.listReports.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        binding.tvSelectedDate.text = dir?.name ?: "(no date selected)"
        binding.tvReportCount.text = "count=${reportFiles.size}"
    }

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

