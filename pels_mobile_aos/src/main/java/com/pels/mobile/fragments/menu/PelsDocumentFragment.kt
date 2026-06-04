package com.pels.mobile.fragments.menu

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.pels.mobile.R
import com.pels.mobile.manager.PelsMainFragmentRegistry
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.frame.model.PelsMenuType
import com.pels.mobile.viewmodel.PelsDocumentViewModel
import com.pels.mobile.databinding.FragmentDocumentListBinding

class PelsDocumentFragment : Fragment(), PelsFragmentStaticRefReleasable {

    companion object {
        private val instanceMap = mutableMapOf<String, PelsDocumentFragment>()
        private val lock = Any()

        /** PelsMenuType별 싱글톤 (ORDER_INPUT / MY_ORDER / CUSTOM1~3 각 1개씩) */
        fun getInstance(type: PelsMenuType): PelsDocumentFragment = synchronized(lock) {
            instanceMap.getOrPut(type.name) {
                PelsDocumentFragment().apply {
                    arguments = Bundle().apply {
                        putString(
                            PelsMainFragmentRegistry.Args.ARG_TYPE,
                            type.name
                        )
                    }
                }
            }
        }

        /** @deprecated Use getInstance(type) for singleton. Kept for API compatibility. */
        private fun newInstance(type: PelsMenuType): PelsDocumentFragment = getInstance(type)

        internal fun removeFromCache(menuTypeName: String?) {
            if (menuTypeName != null) synchronized(lock) { instanceMap.remove(menuTypeName) }
        }
    }

    private lateinit var binding: FragmentDocumentListBinding
    private val viewModel: PelsDocumentViewModel by viewModels()
    private var menuType: PelsMenuType = PelsMenuType.DOC_OPERATING

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.getString(PelsMainFragmentRegistry.Args.ARG_TYPE)?.let {
            menuType = PelsMenuType.valueOf(it)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding =
            DataBindingUtil.inflate(inflater, R.layout.fragment_document_list, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        refreshData()
    }

    fun refreshData() {
        viewModel.loadData(menuType)
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            refreshData()
        }
    }

    override fun releaseStaticRefOnDestroy() {
        removeFromCache(arguments?.getString(PelsMainFragmentRegistry.Args.ARG_TYPE))
    }

    override fun releaseStaticRefOnDetach(isRemoving: Boolean) {
        if (isRemoving) removeFromCache(arguments?.getString(PelsMainFragmentRegistry.Args.ARG_TYPE))
    }

    override fun onDetach() {
        super.onDetach()
        PelsFragmentCleanup.onDetach(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        PelsFragmentCleanup.onDestroy(this)
    }
}
