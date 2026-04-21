package com.pels.mobile.test.actdetail

import android.os.Bundle
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestDimensionUtilsBinding
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.frame.utils.DimensionUtils

/** DimensionUtils (dp ⇄ px) 데모 전용 테스트 Activity. */
class PelsTestDimensionUtilsActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestDimensionUtilsBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestDimensionUtilsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_dimension_utils))

        val density = resources.displayMetrics.density
        binding.testDimenDensity.text = "density = %.2f".format(density)
        binding.testDimenDp2px.text = "24 dp → ${DimensionUtils.dpToPx(this, 24)} px"
        binding.testDimenPx2dp.text = "48 px → %.1f dp".format(DimensionUtils.pxToDp(this, 48))
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

