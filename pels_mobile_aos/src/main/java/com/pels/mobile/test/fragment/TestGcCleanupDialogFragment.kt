package com.pels.mobile.test.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.pels.mobile.frame.base.PelsDialogFragmentBase
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.databinding.DialogTestGcCleanupBinding

/**
 * GC 메모리 해제 테스트용 DialogFragment.
 */
class TestGcCleanupDialogFragment : PelsDialogFragmentBase() {

    private var _binding: DialogTestGcCleanupBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogTestGcCleanupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnDialogDismiss.setOnClickListener { dismiss() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        PelsAppLog.d(
            PelsLogTags.GC_CLEANUP,
            "[TestGcCleanupDialogFragment] onDestroyView binding=null"
        )
    }
}

