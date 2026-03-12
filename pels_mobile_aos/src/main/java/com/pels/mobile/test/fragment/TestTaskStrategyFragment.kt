package com.pels.mobile.test.fragment

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.pels.mobile.R
import com.pels.mobile.databinding.FragmentTestTaskStrategyBinding
import com.pels.mobile.manager.task.PelsFragmentTaskStrategy
import com.pels.mobile.test.adapter.TestIdentifiedListAdapter
import com.pels.mobile.test.viewmodel.TestIdentifiedListViewModel
import com.pels.mobile.test.viewmodel.TestListEntry
import com.pels.mobile.test.viewmodel.TestSortBy

/**
 * PelsFragmentTaskStrategy 적용 예시 Fragment.
 */
class TestTaskStrategyFragment : Fragment(), PelsFragmentTaskStrategy {

    private var _binding: FragmentTestTaskStrategyBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TestIdentifiedListViewModel by viewModels()
    private lateinit var adapter: TestIdentifiedListAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTestTaskStrategyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = TestIdentifiedListAdapter(
            onItemClick = { /* 테스트용: 클릭 무시 */ },
            onSelectionChanged = { id, selected -> viewModel.setSelection(id, selected) }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        binding.btnLoad.setOnClickListener {
            viewModel.setFullListFromRaw(createDummyList())
        }

        viewModel.displayedList.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list.orEmpty())
            binding.tvState.text = getString(R.string.test_task_strategy_state_format, list.size)
        }
        viewModel.hasListFromApi.observe(viewLifecycleOwner) { hasList ->
            binding.tvState.text = if (hasList) {
                getString(
                    R.string.test_task_strategy_state_format,
                    viewModel.displayedList.value?.size ?: 0
                )
            } else {
                getString(R.string.test_task_strategy_state_initial)
            }
        }

        setupSortSpinner()
        setupFilterEditText()
    }

    private fun createDummyList(): List<TestListEntry> = listOf(
        TestListEntry("S01", "전략 테스트 A"),
        TestListEntry("S02", "전략 테스트 B"),
        TestListEntry("S03", "전략 테스트 C"),
        TestListEntry("S04", "전략 테스트 D"),
        TestListEntry("S05", "전략 테스트 E")
    )

    private fun setupSortSpinner() {
        val labels = listOf(
            getString(R.string.test_identified_list_sort_none),
            getString(R.string.test_identified_list_sort_code),
            getString(R.string.test_identified_list_sort_name)
        )
        val values = listOf(null, TestSortBy.CODE, TestSortBy.NAME)
        val arrayAdapter =
            ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, labels).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
        binding.spinnerSort.adapter = arrayAdapter
        binding.spinnerSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                viewModel.setSortBy(values.getOrNull(position))
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                viewModel.setSortBy(null)
            }
        }
    }

    private fun setupFilterEditText() {
        binding.etFilter.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setFilterQuery(s?.toString().orEmpty())
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    // ----- PelsFragmentTaskStrategy 구현 -----

    override fun onAppExitConfirmed() {
        viewModel.clearToInitialState()
        resetUiIfInitialized()
    }

    override fun onInAppExitOrReset() {
        viewModel.clearToInitialState()
        resetUiIfInitialized()
    }

    override fun onEnterBackground() {
        // 선택 구현: 여기서는 로그만 남긴다고 가정
    }

    override fun onProcessNewStart() {
        // 선택 구현: 여기서는 로그만 남긴다고 가정
    }

    private fun resetUiIfInitialized() {
        if (_binding == null) return
        binding.spinnerSort.setSelection(0)
        binding.etFilter.text = null
        binding.tvState.text = getString(R.string.test_task_strategy_state_initial)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

