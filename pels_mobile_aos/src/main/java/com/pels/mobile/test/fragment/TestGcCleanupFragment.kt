package com.pels.mobile.test.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.pels.mobile.R
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.databinding.FragmentTestGcCleanupBinding
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable

/**
 * GC 메모리 해제 테스트용 Fragment.
 */
class TestGcCleanupFragment : Fragment(), PelsFragmentStaticRefReleasable {

    companion object {
        @Volatile
        private var instance: TestGcCleanupFragment? = null

        fun getInstance(): TestGcCleanupFragment =
            instance ?: synchronized(this) {
                instance ?: TestGcCleanupFragment().also { instance = it }
            }
    }

    private var _binding: FragmentTestGcCleanupBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTestGcCleanupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvFragmentGcDesc.text = getString(R.string.test_gc_fragment_desc)
        PelsAppLog.d(PelsLogTags.GC_CLEANUP, "[TestGcCleanupFragment] onViewCreated instance held")
    }

    override fun releaseStaticRefOnDestroy() {
        if (instance === this) {
            instance = null
            PelsAppLog.d(
                PelsLogTags.GC_CLEANUP,
                "[TestGcCleanupFragment] releaseStaticRefOnDestroy instance=null"
            )
        }
    }

    override fun releaseStaticRefOnDetach(isRemoving: Boolean) {
        if (isRemoving) {
            instance = null
            PelsAppLog.d(
                PelsLogTags.GC_CLEANUP,
                "[TestGcCleanupFragment] releaseStaticRefOnDetach(isRemoving) instance=null"
            )
        }
    }

    override fun onDetach() {
        super.onDetach()
        PelsFragmentCleanup.onDetach(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        PelsFragmentCleanup.onDestroy(this)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

