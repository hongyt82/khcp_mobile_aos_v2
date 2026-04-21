package com.pels.mobile.test.actdetail

import android.os.Bundle
import androidx.fragment.app.commit
import com.pels.mobile.R
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.databinding.ActivityTestGcCleanupBinding
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.test.fragment.TestGcCleanupDialogFragment
import com.pels.mobile.test.fragment.TestGcCleanupFragment

/**
 * GC 메모리 해제 적용 예시 및 테스트 Activity.
 */
class PelsTestGcCleanupActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestGcCleanupBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestGcCleanupBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_gc_title))

        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                replace(R.id.fragment_container_gc, TestGcCleanupFragment.getInstance())
            }
        }

        binding.btnShowGcDialog.setOnClickListener {
            TestGcCleanupDialogFragment().show(supportFragmentManager, "TestGcCleanupDialog")
        }
        binding.btnFinishActivity.setOnClickListener { finish() }
    }

    override fun onActivityDestroy() {
        PelsAppLog.d(PelsLogTags.GC_CLEANUP, "[onDestroy] activity=${javaClass.simpleName}")
        super.onActivityDestroy()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

