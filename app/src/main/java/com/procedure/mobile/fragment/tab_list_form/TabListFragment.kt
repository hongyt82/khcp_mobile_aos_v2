package com.procedure.mobile.fragment.tab_list_form

import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.doOnLayout
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.tabs.TabLayout
import com.procedure.mobile.R
import com.procedure.mobile.databinding.FragmentTabListBinding
import com.procedure.mobile.onlyCheckMode

class TabListFragment : Fragment() {
    private var eventOpenDocument:MutableLiveData<Unit>? = null
    private lateinit var binding: FragmentTabListBinding
    private lateinit var viewModel: TabListViewModel
    private var parentTag: String? = null

    companion object {
        fun newInstance(tag: String): TabListFragment {
            val fragment = TabListFragment()
            fragment.arguments = Bundle().apply { putString("tag", tag) }
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        parentTag = arguments?.getString("tag")
        viewModel = ViewModelProvider(this)[TabListViewModel::class.java]
        viewModel.loadTabs(onlyCheckMode)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_tab_list, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel
        viewModel.lifecycleOwner = viewLifecycleOwner
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        if (eventOpenDocument != null) {
            viewModel.eventOpenDocument = eventOpenDocument
        }

        // 1) Tab 목록 적용
        viewModel.tabNames.observe(viewLifecycleOwner) { list ->
            binding.tabs.removeAllTabs()
            list.forEach { name ->
                binding.tabs.addTab(binding.tabs.newTab().setText(name))
            }
        }

        // 2) 탭 선택 → ViewModel에 전달
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                tab?.let { viewModel.onTabSelected(it.position, parentTag) }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        // 3) ViewModel이 내보낸 화면 전환 이벤트 처리
        viewModel.changeFragmentEvent.observe(viewLifecycleOwner) { fragment ->
            replaceChildFragment(fragment)
        }

        viewModel.columnsWithSubFragment.observe(viewLifecycleOwner) { columns ->
            viewModel.updateGridColumns(columns)
        }

        viewModel.eventSelectedCheckFormType.observe(viewLifecycleOwner) { item ->
            viewModel.listCheckFrame = ListCheckFragment.newInstance(false, parentTag ?: "", item.FRM_UNQ_KY_VAL.toString(), item)
            viewModel.listCheckFrame?.let { fragment ->
                val columns = viewModel.columnsWithSubFragment.value ?: 1
                fragment.setGridViewColumns(columns)
                fragment.eventBack = viewModel.eventBackFromListCheckFragment
                fragment.eventOpenDocument = viewModel.eventOpenDocument
                fragment.eventOpenOutcomListFragment = viewModel.eventOpenOutcomListFragment
                viewModel.changeFragmentEvent.value = fragment
            }
        }

        viewModel.eventBackFromListCheckFragment.observe(viewLifecycleOwner) {
            viewModel.gotoListCheckFormTypeFragment(parentTag)
        }

        viewModel.eventOpenOutcomListFragment.observe(viewLifecycleOwner) { item ->
            viewModel.listOutComFrame = ListOutcomeFragment.newInstance(
                parentTag ?: "",
                item.FRM_UNQ_KY_VAL,
                item.TST_UNQ_KY_VAL,
                "${item.PRCDOC_NO}, ${item.PRCDOC_NM}",
                item.TITL_NM)

            viewModel.listOutComFrame?.let { fragment ->
                val columns = viewModel.columnsWithSubFragment.value ?: 1
                fragment.setGridViewColumns(columns)
                fragment.eventBack = viewModel.eventBackFromListOutcomeFragment
                fragment.eventBackToFormType = viewModel.eventBackFromListCheckFragment
                fragment.eventOpenDocument = viewModel.eventOpenDocument
                viewModel.changeFragmentEvent.value = fragment
            }
        }

        viewModel.eventBackFromListOutcomeFragment.observe(viewLifecycleOwner) {
            viewModel.gotoListCheckFragment()
        }
    }

    private fun replaceChildFragment(fragment: Fragment) {
        childFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commitAllowingStateLoss()
    }

    fun updateGridColumns(screenWidth: Int) {
        val columns = when {
            com.procedure.mobile.isPhone -> 1
            screenWidth > 1800 -> 3
            screenWidth > 1200 -> 2
            else -> 1
        }

        viewModel.columnsWithSubFragment.value = columns
    }

    fun setEventOpenDocument(eventOpenDocument: MutableLiveData<Unit>){
        this.eventOpenDocument = eventOpenDocument
        if (::viewModel.isInitialized) viewModel.eventOpenDocument = eventOpenDocument
    }

    //backPressed 작업을 했나?
    fun handleBackPressed(): Boolean{
        return if (viewModel.listOutComFrame != null) {
            viewModel.eventBackFromListOutcomeFragment.postValue(Unit)
            true
        } else if (viewModel.listCheckFrame != null) {
            viewModel.eventBackFromListCheckFragment.postValue(Unit)
            true
        } else
            false
    }
}