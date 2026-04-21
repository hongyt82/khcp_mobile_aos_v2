package com.pels.mobile.fragments.menu

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.pels.mobile.R
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.frame.model.PelsMenuType
import com.pels.mobile.viewmodel.PelsDocListViewModel
import com.pels.mobile.databinding.FragmentPartnerBinding

class PelsPartnerFragment : Fragment(), PelsFragmentStaticRefReleasable {

    companion object {
        @Volatile
        private var instance: PelsPartnerFragment? = null
        fun getInstance(): PelsPartnerFragment =
            instance ?: synchronized(this) { instance ?: PelsPartnerFragment().also { instance = it } }
    }

    private lateinit var binding: FragmentPartnerBinding
    private val viewModel: PelsDocListViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_partner, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        refreshData()
    }

    fun refreshData() {
        viewModel.loadData(PelsMenuType.DOC_PARTNER)
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            refreshData()
        }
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
}
