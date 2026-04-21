package com.pels.mobile.fragments.menu

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.LiveData
import com.pels.mobile.R
import com.pels.mobile.databinding.FragmentWorkInfoBinding
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.frame.screen.PelsScreenOrientation
import com.pels.mobile.frame.screen.PelsScreenOrientationController
import com.pels.mobile.viewmodel.PelsWorkInfoViewModel

/**
 * 현재 작업 정보 화면
 *
 * 이 Fragment 가 표시될 때는 화면을 세로(PORTRAIT)로 고정하고,
 * 벗어날 때는 Activity 기본 방향으로 복원한다.
 */
class PelsWorkInfoFragment : Fragment(), PelsFragmentStaticRefReleasable {
    private lateinit var binding: FragmentWorkInfoBinding
    private val viewModel: PelsWorkInfoViewModel by viewModels()

    companion object {
        @Volatile
        private var instance: PelsWorkInfoFragment? = null
        fun getInstance(): PelsWorkInfoFragment =
            instance ?: synchronized(this) {
                instance ?: PelsWorkInfoFragment().also {
                    instance = it
                }
            }

        /** @deprecated Use getInstance() for singleton. Kept for API compatibility. */
        @JvmStatic
        fun newInstance(): PelsWorkInfoFragment = getInstance()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(
            inflater,
            R.layout.fragment_work_info,
            container,
            false
        )
        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel
        bindListSections()
        return binding.root
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshFromSession()
        (activity as? PelsScreenOrientationController)
            ?.lockOrientation(PelsScreenOrientation.PORTRAIT)
    }

    override fun onPause() {
        super.onPause()
        (activity as? PelsScreenOrientationController)
            ?.restoreDefaultOrientation()
    }

    override fun releaseStaticRefOnDestroy() {
        if (instance === this) instance = null
    }

    override fun releaseStaticRefOnDetach(isRemoving: Boolean) {
        if (isRemoving) instance = null
    }

    override fun onDetach() {
        super.onDetach()
        PelsFragmentCleanup.onDetach(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        PelsFragmentCleanup.onDestroy(this)
    }

    private fun bindListSections() {
        observeAndRenderList(viewModel.scheduledWorkItems) { items ->
            renderSimpleList(binding.layoutScheduledItems, items)
        }
        observeAndRenderList(viewModel.inProgressDocumentItems) { items ->
            renderSimpleList(binding.layoutInProgressItems, items)
        }
    }

    private fun observeAndRenderList(
        source: LiveData<List<String>>,
        render: (List<String>) -> Unit
    ) {
        source.observe(viewLifecycleOwner) { items ->
            render(items ?: emptyList())
        }
    }

    /**
     * API 연동 전까지는 문자열 리스트를 단순 텍스트 행으로 렌더링한다.
     * 추후 DTO 확정 시 item view 구성만 교체하면 된다.
     */
    private fun renderSimpleList(container: ViewGroup, items: List<String>) {
        container.removeAllViews()
        if (items.isEmpty()) {
            container.addView(createRowText("-", isPlaceholder = true))
            return
        }
        items.forEach { item ->
            container.addView(createRowText(item, isPlaceholder = false))
        }
    }

    private fun createRowText(text: String, isPlaceholder: Boolean): TextView {
        return TextView(requireContext()).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(2, 2, 2, 2)
            this.text = text
            textSize = 12f
            setTextColor(
                if (isPlaceholder) 0xFF888888.toInt() else 0xFF444444.toInt()
            )
        }
    }
}
