package com.pels.mobile.fragments.menu

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.pels.mobile.PelsMainActivity
import com.pels.mobile.R
import com.pels.mobile.adapters.PelsOperatingDocListAdapter
import com.pels.mobile.databinding.FragmentOperatingProcedureListBinding
import com.pels.mobile.dialogs.fragments.PelsOperatingSearchDialogFragment
import com.pels.mobile.manager.PelsMainFragmentRegistry
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.manager.task.PelsFragmentTaskStrategy
import com.pels.mobile.frame.utils.FilterSortNoticeHelper
import com.pels.mobile.viewmodel.OperatingDocSortBy
import com.pels.mobile.viewmodel.PelsOperatingViewModel

class PelsOperatingFragment : Fragment(), PelsFragmentTaskStrategy,
    PelsFragmentStaticRefReleasable {

    companion object {
        @Volatile
        private var instance: PelsOperatingFragment? = null

        fun getInstance(): PelsOperatingFragment =
            instance ?: synchronized(this) {
                instance ?: PelsOperatingFragment().also {
                    instance = it
                }
            }
    }

    private lateinit var binding: FragmentOperatingProcedureListBinding
    private val viewModel: PelsOperatingViewModel by viewModels()
    private val adapter = PelsOperatingDocListAdapter(
        onItemClick = { identified ->
            (activity as? PelsMainActivity)?.showOperatingDocDetail(identified.item)
        }
    )

    private var filterSortNoticeHelper: FilterSortNoticeHelper? = null
    private var pendingDismissDialog = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(
            inflater,
            R.layout.fragment_operating_procedure_list,
            container,
            false
        )
        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerView.adapter = adapter

        val includeBinding = binding.includeFilterSortNotice
        val etFilterName = includeBinding.etFilterName
        val spinnerSort = includeBinding.spinnerSort
        val btnAction = includeBinding.btnAction

        btnAction.text = getString(R.string.operating_search)
        btnAction.setOnClickListener { showSearchDialog() }

        filterSortNoticeHelper = FilterSortNoticeHelper.attach(
            includeRoot = includeBinding.root,
            noticeText = getString(R.string.operating_list_notice_search_first),
            filterHintDisabled = getString(R.string.operating_list_filter_hint_disabled),
            filterHintEnabled = getString(R.string.operating_list_filter_hint),
            toastOnDisabledTap = getString(R.string.operating_list_notice_search_first),
            hintTextSizeSp = resources.getDimension(R.dimen.filter_sort_edit_hint_text_size) /
                    resources.displayMetrics.scaledDensity
        )

        viewModel.displayedList.observe(viewLifecycleOwner) { list ->
            val items = list.orEmpty()
            adapter.submitList(items)
            binding.listNoResultsMessage.visibility =
                if (items.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.hasListFromApi.observe(viewLifecycleOwner) { hasListFromApi ->
            binding.listEmptyMessage.visibility =
                if (hasListFromApi) View.GONE else View.VISIBLE
            binding.listContentBlock.visibility =
                if (hasListFromApi) View.VISIBLE else View.GONE
            filterSortNoticeHelper?.updateState(hasListFromApi)
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            if (!loading && pendingDismissDialog) {
                (childFragmentManager.findFragmentByTag(PelsMainFragmentRegistry.Tags.Dialog.OPERATING_SEARCH) as? androidx.fragment.app.DialogFragment)?.dismiss()
                pendingDismissDialog = false
                // 재검색 완료 시 필터·정렬 UI를 ViewModel 상태와 맞춰 초기화
                etFilterName.setText("")
                spinnerSort.setSelection(0)
            }
        }

        // DialogFragment → FragmentResult 콜백 처리: 다이얼로그에서 검색 파라미터 전달 시 항상 여기로 들어옴.
        // 다이얼로그와 동일하게 Activity 의 supportFragmentManager 기준으로 결과를 수신한다.
        requireActivity().supportFragmentManager.setFragmentResultListener(
            PelsOperatingSearchDialogFragment.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            val docType = bundle.getString(PelsOperatingSearchDialogFragment.ARG_DOC_TYPE).orEmpty()
            val docNo = bundle.getString(PelsOperatingSearchDialogFragment.ARG_DOC_NO).orEmpty()
            val docPart = bundle.getString(PelsOperatingSearchDialogFragment.ARG_DOC_PART).orEmpty()
            val docStatus =
                bundle.getString(PelsOperatingSearchDialogFragment.ARG_DOC_STATUS).orEmpty()
            viewModel.searchOperatingDocs(docType, docNo, docPart, docStatus)
            pendingDismissDialog = true
        }

        setupSortSpinner(spinnerSort)
        setupFilterEditText(etFilterName)
    }

    private fun setupSortSpinner(spinnerSort: android.widget.Spinner) {
        val labels = listOf(
            getString(R.string.operating_list_sort_none),
            getString(R.string.operating_list_sort_doc_no),
            getString(R.string.operating_list_sort_part),
            getString(R.string.operating_list_sort_version),
            getString(R.string.operating_list_sort_long_name)
        )
        val values: List<OperatingDocSortBy?> = listOf(
            null,
            OperatingDocSortBy.DOC_NO,
            OperatingDocSortBy.PART,
            OperatingDocSortBy.VERSION,
            OperatingDocSortBy.LONG_NAME
        )
        val arrayAdapter =
            ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, labels).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
        spinnerSort.adapter = arrayAdapter
        spinnerSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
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

    private fun setupFilterEditText(etFilterName: android.widget.EditText) {
        etFilterName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.filterByName(s?.toString().orEmpty())
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun showSearchDialog() {
        // 이미 떠 있는 검색 다이얼로그가 있으면 제거 후 새로 띄워 항상 최신 FragmentResult 리스너와 연결
        (childFragmentManager.findFragmentByTag(PelsMainFragmentRegistry.Tags.Dialog.OPERATING_SEARCH) as? androidx.fragment.app.DialogFragment)?.dismiss()
        val dialog = PelsOperatingSearchDialogFragment()
        dialog.show(
            childFragmentManager,
            PelsMainFragmentRegistry.Tags.Dialog.OPERATING_SEARCH
        )
    }

    override fun onAppExitConfirmed() {
        viewModel.clearToInitialState()
        view?.let {
            if (::binding.isInitialized) {
                binding.includeFilterSortNotice.etFilterName.setText("")
                binding.includeFilterSortNotice.spinnerSort.setSelection(0)
            }
        }
    }

    override fun onInAppExitOrReset() {
        viewModel.clearToInitialState()
        view?.let {
            if (::binding.isInitialized) {
                binding.includeFilterSortNotice.etFilterName.setText("")
                binding.includeFilterSortNotice.spinnerSort.setSelection(0)
            }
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
