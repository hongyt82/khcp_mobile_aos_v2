package com.pels.mobile.test

import android.content.Intent
import android.os.Bundle
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestBinding
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog
import com.pels.mobile.test.actdetail.PelsTestAndroidJsBridgeAllActivity
import com.pels.mobile.test.actdetail.PelsTestAndroidJsBridgeAckActivity
import com.pels.mobile.test.actdetail.PelsTestAndroidJsBridgeActivity
import com.pels.mobile.test.actdetail.PelsTestApiActivity
import com.pels.mobile.test.actdetail.PelsTestCameraCaptureAndUploadActivity
import com.pels.mobile.test.actdetail.PelsTestCameraImageInfoActivity
import com.pels.mobile.test.actdetail.PelsTestFileUploadCameraActivity
import com.pels.mobile.test.actdetail.PelsTestExamCfyUpdateApiActivity
import com.pels.mobile.test.actdetail.PelsTestExamDetailApiActivity
import com.pels.mobile.test.actdetail.PelsTestExamJsonSaveApiActivity
import com.pels.mobile.test.actdetail.PelsTestExamEtcFileListApiActivity
import com.pels.mobile.test.actdetail.PelsTestExamSearchApiActivity
import com.pels.mobile.test.actdetail.PelsTestLoginApiActivity
import com.pels.mobile.test.actdetail.PelsTestDimensionUtilsActivity
import com.pels.mobile.test.actdetail.PelsTestEncPrefsActivity
import com.pels.mobile.test.actdetail.PelsTestGcCleanupActivity
import com.pels.mobile.test.actdetail.PelsTestIdentifiedListActivity
import com.pels.mobile.test.actdetail.PelsTestNetworkMonitorActivity
import com.pels.mobile.test.actdetail.PelsTestNetworkDashboardActivity
import com.pels.mobile.test.actdetail.PelsTestSearchMatchAndPrefsActivity
import com.pels.mobile.test.actdetail.PelsTestTaskNavigatorActivity
import com.pels.mobile.test.actdetail.PelsTestTaskStrategyActivity
import com.pels.mobile.test.actdetail.PelsTestViewLayoutUtilsActivity
import com.pels.mobile.test.actdetail.PelsTestWebViewBridgeActivity
import com.pels.mobile.test.actdetail.PelsTestPingActivity
import com.pels.mobile.test.actdetail.PelsTestJsonUtilsActivity
import com.pels.mobile.test.actdetail.PelsTestMaskingUtilsActivity
import com.pels.mobile.test.actdetail.PelsTestBugReportActivity

/**
 * 테스트 모드 진입 시 최초 화면. 섹션별 테스트 Activity로 이동하는 목록을 제공.
 * 이후 테스트 항목이 늘어나면 여기에 버튼/항목과 startActivity만 추가하면 됨.
 */
class PelsTestActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_mode_title))

        binding.testSectionNetworkMonitor.setOnClickListener {
            startActivity(Intent(this, PelsTestNetworkMonitorActivity::class.java))
        }
        binding.testSectionNetworkDashboard.setOnClickListener {
            startActivity(Intent(this, PelsTestNetworkDashboardActivity::class.java))
        }
        binding.testSectionPing.setOnClickListener {
            startActivity(Intent(this, PelsTestPingActivity::class.java))
        }
        binding.testSectionDimensionUtils.setOnClickListener {
            startActivity(Intent(this, PelsTestDimensionUtilsActivity::class.java))
        }
        binding.testSectionViewLayoutUtils.setOnClickListener {
            startActivity(Intent(this, PelsTestViewLayoutUtilsActivity::class.java))
        }
        binding.testSectionApi.setOnClickListener {
            startActivity(Intent(this, PelsTestApiActivity::class.java))
        }
        binding.testSectionFileUploadCamera.setOnClickListener {
            startActivity(Intent(this, PelsTestFileUploadCameraActivity::class.java))
        }
        binding.testSectionCameraCaptureAndUpload.setOnClickListener {
            startActivity(Intent(this, PelsTestCameraCaptureAndUploadActivity::class.java))
        }
        binding.testSectionCameraImageInfo.setOnClickListener {
            startActivity(Intent(this, PelsTestCameraImageInfoActivity::class.java))
        }
        binding.testSectionLoginApi.setOnClickListener {
            startActivity(Intent(this, PelsTestLoginApiActivity::class.java))
        }
        binding.testSectionExamSearchApi.setOnClickListener {
            startActivity(Intent(this, PelsTestExamSearchApiActivity::class.java))
        }
        binding.testSectionExamDetailApi.setOnClickListener {
            startActivity(Intent(this, PelsTestExamDetailApiActivity::class.java))
        }
        binding.testSectionExamCfyUpdateApi.setOnClickListener {
            startActivity(Intent(this, PelsTestExamCfyUpdateApiActivity::class.java))
        }
        binding.testSectionExamJsonSaveApi.setOnClickListener {
            startActivity(Intent(this, PelsTestExamJsonSaveApiActivity::class.java))
        }
        binding.testSectionExamEtcFileListApi.setOnClickListener {
            startActivity(Intent(this, PelsTestExamEtcFileListApiActivity::class.java))
        }
        binding.testSectionSearchMatchPrefs.setOnClickListener {
            startActivity(Intent(this, PelsTestSearchMatchAndPrefsActivity::class.java))
        }
        binding.testSectionEncPrefs.setOnClickListener {
            startActivity(Intent(this, PelsTestEncPrefsActivity::class.java))
        }
        binding.testSectionIdentifiedList.setOnClickListener {
            startActivity(Intent(this, PelsTestIdentifiedListActivity::class.java))
        }
        binding.testSectionTaskStrategy.setOnClickListener {
            startActivity(Intent(this, PelsTestTaskStrategyActivity::class.java))
        }
        binding.testSectionTaskNavigator.setOnClickListener {
            startActivity(Intent(this, PelsTestTaskNavigatorActivity::class.java))
        }
        binding.testSectionGcCleanup.setOnClickListener {
            startActivity(Intent(this, PelsTestGcCleanupActivity::class.java))
        }
        binding.testSectionWebviewBridge.setOnClickListener {
            startActivity(Intent(this, PelsTestWebViewBridgeActivity::class.java))
        }
        binding.testSectionAndroidJsBridge.setOnClickListener {
            startActivity(Intent(this, PelsTestAndroidJsBridgeActivity::class.java))
        }
        binding.testSectionAndroidJsBridgeAck.setOnClickListener {
            startActivity(Intent(this, PelsTestAndroidJsBridgeAckActivity::class.java))
        }
        binding.testSectionAndroidJsBridgeAll.setOnClickListener {
            startActivity(Intent(this, PelsTestAndroidJsBridgeAllActivity::class.java))
        }
        binding.testSectionJsonUtils.setOnClickListener {
            startActivity(Intent(this, PelsTestJsonUtilsActivity::class.java))
        }
        binding.testSectionMaskingUtils.setOnClickListener {
            startActivity(Intent(this, PelsTestMaskingUtilsActivity::class.java))
        }
        binding.testSectionBugReport.setOnClickListener {
            startActivity(Intent(this, PelsTestBugReportActivity::class.java))
        }
        binding.testSectionFeatureGuide.setOnClickListener {
            PelsAppAlertDialog.showMessage(
                context = this,
                titleRes = R.string.test_feature_guide_title,
                messageRes = R.string.test_feature_guide_message
            )
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
