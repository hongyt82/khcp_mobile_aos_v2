package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestIdentifiedListBinding
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.test.adapter.TestIdentifiedListAdapter
import com.pels.mobile.test.viewmodel.TestIdentifiedListViewModel
import com.pels.mobile.test.viewmodel.TestListEntry
import com.pels.mobile.test.viewmodel.TestSortBy

/**
 * Identified List (PelsIdentifiedListViewModel / PelsIdentifiedListAdapterBase) 테스트 전용 Activity.
 * 목록 로드 → 정렬·필터·선택·삭제 전반 동작을 확인할 수 있다.
 */
class PelsTestIdentifiedListActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestIdentifiedListBinding
    private val viewModel: TestIdentifiedListViewModel by viewModels()
    private lateinit var adapter: TestIdentifiedListAdapter

    /** 테스트용 더미 데이터 */
    private fun createDummyList(): List<TestListEntry> = listOf(
        TestListEntry("A01", "알파 문서"),
        TestListEntry("B02", "베타 항목"),
        TestListEntry("A03", "알파 서브"),
        TestListEntry("C04", "찰리 리스트"),
        TestListEntry("B05", "베타 추가"),
        TestListEntry("D06", "델타 테스트"),
        TestListEntry("A07", "알파 세번째"),
        TestListEntry("C08", "찰리 두번째"),
        TestListEntry("E09", "에코 샘플"),
        TestListEntry("B10", "베타 마지막")
    )

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestIdentifiedListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_identified_list))

        adapter = TestIdentifiedListAdapter(
            onItemClick = { identified ->
                Toast.makeText(
                    this,
                    "listAdapterId=${identified.listAdapterId} ${identified.item.code}",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onSelectionChanged = { id, selected -> viewModel.setSelection(id, selected) }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        viewModel.displayedList.observe(this) { list ->
            adapter.submitList(list.orEmpty())
            updateDebugText()
        }
        viewModel.selectedIds.observe(this) {
            adapter.setSelectedIds(it.orEmpty())
            binding.btnDeleteSelected.isEnabled = !it.isNullOrEmpty()
            updateDebugText()
        }

        binding.btnLoad.setOnClickListener {
            viewModel.setFullListFromRaw(createDummyList())
            Toast.makeText(this, "목록 로드됨 (${createDummyList().size}개)", Toast.LENGTH_SHORT).show()
        }
        binding.btnDeleteSelected.setOnClickListener {
            viewModel.deleteSelected()
            Toast.makeText(this, "선택 항목 삭제됨", Toast.LENGTH_SHORT).show()
        }
        binding.btnDeleteSelected.isEnabled = false

        setupSortSpinner()
        setupFilterEditText()
    }

    private fun updateDebugText() {
        val count = viewModel.selectedIds.value?.size ?: 0
        val ids = viewModel.selectedIds.value?.joinToString(", ") ?: "[]"
        binding.tvDebug.text = getString(R.string.test_identified_list_debug, count, ids)
    }

    private fun setupSortSpinner() {
        val labels = listOf(
            getString(R.string.test_identified_list_sort_none),
            getString(R.string.test_identified_list_sort_code),
            getString(R.string.test_identified_list_sort_name)
        )
        val values = listOf(null, TestSortBy.CODE, TestSortBy.NAME)
        val arrayAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, labels).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerSort.adapter = arrayAdapter
        binding.spinnerSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: android.view.View?,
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

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

