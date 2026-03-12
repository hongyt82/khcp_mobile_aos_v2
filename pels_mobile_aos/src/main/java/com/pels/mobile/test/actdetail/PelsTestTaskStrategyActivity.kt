package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.Toast
import androidx.fragment.app.commit
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestTaskStrategyBinding
import com.pels.mobile.manager.task.PelsFragmentTaskStrategy
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.test.fragment.TestTaskStrategyFragment

/**
 * PelsFragmentTaskStrategy 적용 예시 테스트 Activity.
 *
 * Fragment(TestTaskStrategyFragment)가 전략을 구현하고,
 * 아래 버튼으로 각 상황을 시뮬레이션하여 실제 동작을 확인할 수 있다.
 */
class PelsTestTaskStrategyActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestTaskStrategyBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestTaskStrategyBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_task_strategy))

        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                replace(R.id.fragment_container_task_strategy, TestTaskStrategyFragment())
            }
        }

        binding.btnSimulateAppExit.setOnClickListener {
            notifyStrategy { it.onAppExitConfirmed() }
            Toast.makeText(this, R.string.test_task_strategy_toast_app_exit, Toast.LENGTH_SHORT)
                .show()
        }
        binding.btnSimulateInAppExit.setOnClickListener {
            notifyStrategy { it.onInAppExitOrReset() }
            Toast.makeText(this, R.string.test_task_strategy_toast_in_app_exit, Toast.LENGTH_SHORT)
                .show()
        }
        binding.btnSimulateBackground.setOnClickListener {
            notifyStrategy { it.onEnterBackground() }
            Toast.makeText(this, R.string.test_task_strategy_toast_background, Toast.LENGTH_SHORT)
                .show()
        }
        binding.btnSimulateProcessNewStart.setOnClickListener {
            notifyStrategy { it.onProcessNewStart() }
            Toast.makeText(this, R.string.test_task_strategy_toast_new_start, Toast.LENGTH_SHORT)
                .show()
        }
    }

    /**
     * 호스팅 중인 Fragment 중 PelsFragmentTaskStrategy 구현체에 전략 메서드를 호출.
     * MainActivity의 PelsMainFragmentNavigator.notifyAppExitConfirmed()와 동일한 패턴.
     */
    private fun notifyStrategy(block: (PelsFragmentTaskStrategy) -> Unit) {
        val fragment =
            supportFragmentManager.findFragmentById(R.id.fragment_container_task_strategy)
        (fragment as? PelsFragmentTaskStrategy)?.let(block)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

