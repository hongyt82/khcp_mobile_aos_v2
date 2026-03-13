package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.Toast
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestTaskNavigatorBinding
import com.pels.mobile.manager.task.PelsTaskNavigator
import com.pels.mobile.test.PelsTestActivity
import com.pels.mobile.test.PelsTestBaseActivity

/**
 * PelsTaskNavigator 적용 예시 테스트 Activity.
 *
 * 상황별 Task 전환 메서드를 버튼으로 호출하여 실제 동작을 확인할 수 있다.
 */
class PelsTestTaskNavigatorActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestTaskNavigatorBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestTaskNavigatorBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_task_navigator))

        binding.btnClearTaskAndStart.setOnClickListener {
            PelsTaskNavigator.clearTaskAndStart(this, PelsTestActivity::class.java)
        }
        binding.btnStartLoginAndClearTask.setOnClickListener {
            Toast.makeText(this, R.string.test_task_navigator_confirm_login, Toast.LENGTH_SHORT)
                .show()
            PelsTaskNavigator.startLoginAndClearTask(this)
        }
        binding.btnStartAndFinish.setOnClickListener {
            PelsTaskNavigator.startAndFinish(
                this,
                PelsTestIdentifiedListActivity::class.java,
                finishCurrent = true
            )
        }
        binding.btnStartClearTop.setOnClickListener {
            PelsTaskNavigator.startClearTop(this, PelsTestActivity::class.java)
        }
        binding.btnStartSingleTop.setOnClickListener {
            PelsTaskNavigator.startSingleTop(this, PelsTestIdentifiedListActivity::class.java)
        }
        binding.btnStartNoHistory.setOnClickListener {
            PelsTaskNavigator.startNoHistory(this, PelsTestTaskStrategyActivity::class.java)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

