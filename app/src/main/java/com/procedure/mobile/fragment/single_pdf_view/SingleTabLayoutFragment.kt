package com.procedure.mobile.fragment.single_pdf_view

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.tabs.TabLayout
import com.procedure.mobile.R
import com.procedure.mobile.data.SingleTabItem
import com.procedure.mobile.databinding.FragmentSingleTabLayoutBinding
import com.procedure.mobile.fragment.PdfViewerFragment

class SingleTabLayoutFragment : Fragment() {

    private lateinit var binding: FragmentSingleTabLayoutBinding
    lateinit var viewModel: SingleTabLayoutViewModel
    private val fragmentCache = mutableMapOf<Int, PdfViewerFragment>() // Fragment 재사용

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel = ViewModelProvider(this).get(SingleTabLayoutViewModel::class.java)
        viewModel.lifecycleOwner = this
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentSingleTabLayoutBinding.inflate(inflater, container, false)
        binding.viewModel = viewModel
        binding.lifecycleOwner = viewLifecycleOwner

        setupObservers()
        setupAddTabButton()

        viewModel.addTab()

        return binding.root
    }

    private fun setupObservers() {
        viewModel.tabs.observe(viewLifecycleOwner) { tabs ->
            binding.tabLayout.removeAllTabs()
            tabs.forEachIndexed { index, tabItem ->
                val tab = binding.tabLayout.newTab()
                tab.customView = createTabView(tabItem, index)
                binding.tabLayout.addTab(tab)
            }
        }

        viewModel.selectedTabIndex.observe(viewLifecycleOwner) { index ->
            showSelectedTabFragment(index)
        }

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val tabView = tab.customView
                tabView?.findViewById<TextView>(R.id.tab_title)?.setTextColor(Color.BLACK)
                viewModel.selectedTabIndex.postValue(tab.position)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {
                val tabView = tab.customView
                tabView?.findViewById<TextView>(R.id.tab_title)?.setTextColor(Color.GRAY)
            }

            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun setupAddTabButton() {
        binding.btnAddTab.setOnClickListener {
            val newIndex = viewModel.addTab()
            binding.tabLayout.getTabAt(newIndex)?.select()
        }
    }

    private fun createTabView(tabItem: SingleTabItem, index: Int): View {
        val tabView = layoutInflater.inflate(R.layout.daon_tab, null)
        val titleView = tabView.findViewById<TextView>(R.id.tab_title)
        val btnClose = tabView.findViewById<ImageButton>(R.id.btn_close_tab)

        if  (index == 0){
            btnClose.visibility = View.GONE
        }

        titleView.text = tabItem.title

        btnClose.setOnClickListener {
            viewModel.removeTab(index)
        }

        return tabView
    }

    fun showSelectedTabFragment(tabIndex: Int) {
        val tab = viewModel.tabs.value!![tabIndex]
        val fragment = viewModel.getFragment(tab.id) ?: tab.fragment

        // replace 대신 show/hide 방식으로 기존 Fragment 재사용
        val transaction = childFragmentManager.beginTransaction()

        // 이미 추가된 Fragment는 hide
        viewModel.tabs.value!!.forEach {
            val frag = viewModel.getFragment(it.id)
            if (frag != null && frag.isAdded) transaction.hide(frag)
        }

        if (fragment.isAdded) {
            transaction.show(fragment)
        } else {
            transaction.add(R.id.fragmentContainer, fragment, tab.id)
        }

        transaction.commitAllowingStateLoss()
    }
}