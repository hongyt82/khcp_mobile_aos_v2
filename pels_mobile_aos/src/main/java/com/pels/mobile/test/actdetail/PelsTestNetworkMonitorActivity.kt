package com.pels.mobile.test.actdetail

import android.os.Bundle
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestNetworkMonitorBinding
import com.pels.mobile.utils.network.PelsNetworkMonitor
import com.pels.mobile.test.PelsTestBaseActivity

/** NetworkMonitor 상태 확인 전용 테스트 Activity. */
class PelsTestNetworkMonitorActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestNetworkMonitorBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestNetworkMonitorBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_network_monitor))

        PelsNetworkMonitor.state.observe(this) { state ->
            binding.testNetworkBar.setBackgroundColor(PelsNetworkMonitor.stateToColor(state))
            binding.testNetworkState.text = state.name
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

