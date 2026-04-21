package com.pels.mobile.test.actdetail

import android.os.Bundle
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestMaskingUtilsBinding
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.frame.utils.MaskingUtils

class PelsTestMaskingUtilsActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestMaskingUtilsBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestMaskingUtilsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_masking_utils_title))

        binding.btnRunTail.setOnClickListener {
            val input = binding.etInput.text?.toString().orEmpty()
            val tail = binding.etTailCount.text?.toString()?.toIntOrNull() ?: 0
            val out = MaskingUtils.maskTail(input, tail) ?: ""
            binding.tvResult.text = "maskTail(input=\"$input\", maskCount=$tail)\n→ $out"
        }

        binding.btnRunRange.setOnClickListener {
            val input = binding.etInput.text?.toString().orEmpty()
            val start = binding.etRangeStart.text?.toString()?.toIntOrNull() ?: 0
            val end = binding.etRangeEnd.text?.toString()?.toIntOrNull() ?: 0
            val out = MaskingUtils.maskRange(input, start, end) ?: ""
            binding.tvResult.text =
                "maskRange(input=\"$input\", start=$start, endExclusive=$end)\n→ $out"
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

