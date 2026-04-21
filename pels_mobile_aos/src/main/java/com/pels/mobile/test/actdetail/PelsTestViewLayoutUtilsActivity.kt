package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.Toast
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestViewLayoutUtilsBinding
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.frame.utils.ViewLayoutUtils

/** ViewLayoutUtils (레이아웃 정보 읽기) 데모 전용 테스트 Activity. */
class PelsTestViewLayoutUtilsActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestViewLayoutUtilsBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestViewLayoutUtilsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_view_layout_utils))

        binding.testLayoutReadBtn.setOnClickListener {
            ViewLayoutUtils.runAfterLayout(binding.testLayoutTarget) { view ->
                val info = ViewLayoutUtils.getViewLayoutInfo(view)
                binding.testLayoutInfo.text = buildString {
                    append("widthPx=%d heightPx=%d\n".format(info.widthPx, info.heightPx))
                    append(
                        "padding L,T,R,B: %d,%d,%d,%d\n".format(
                            info.paddingLeftPx,
                            info.paddingTopPx,
                            info.paddingRightPx,
                            info.paddingBottomPx
                        )
                    )
                    append(
                        "margin L,T,R,B: %d,%d,%d,%d\n".format(
                            info.marginLeftPx,
                            info.marginTopPx,
                            info.marginRightPx,
                            info.marginBottomPx
                        )
                    )
                    append(
                        "onScreen: left=%d top=%d right=%d bottom=%d".format(
                            info.leftOnScreen,
                            info.topOnScreen,
                            info.rightOnScreen,
                            info.bottomOnScreen
                        )
                    )
                }
            }
            Toast.makeText(this, "레이아웃 정보 읽음", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

