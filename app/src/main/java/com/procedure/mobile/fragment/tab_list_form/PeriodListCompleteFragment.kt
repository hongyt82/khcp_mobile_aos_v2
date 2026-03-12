package com.procedure.mobile.list

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.procedure.mobile.interface_class.PeriodListItemListener
import com.procedure.mobile.interface_class.OnReloadInterface
import com.procedure.mobile.adapter.PeriodListItemAdapter
import com.procedure.mobile.data.DocItem
import com.procedure.mobile.data.DocItemData
import com.procedure.mobile.databinding.FragmentListPeriodCompleteBinding
import com.procedure.mobile.fragment.tab_list_form.PeriodListCompleteViewModel
import com.procedure.mobile.fragment.PeriodViewerFragment
import com.procedure.mobile.fragment.PjbViewerFragment
import com.procedure.mobile.interface_class.SizableGridView

class PeriodListCompleteFragment :
    Fragment(), OnReloadInterface, PeriodListItemListener, SizableGridView {
    override var eventOpenDocument:MutableLiveData<Unit>? = null
    override var pendingColumns: Int? = null

    private lateinit var binding: FragmentListPeriodCompleteBinding

    private val viewModel: PeriodListCompleteViewModel by viewModels()

    private var parentTag: String? = null

    companion object {
        fun newInstance(tag: String): PeriodListCompleteFragment {
            val fragment = PeriodListCompleteFragment()
            val args = Bundle()
            args.putString("tag", tag)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentListPeriodCompleteBinding.inflate(inflater, container, false)
        binding.vm = viewModel
        binding.lifecycleOwner = viewLifecycleOwner

        parentTag = arguments?.getString("tag")

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        pendingColumns?.let {
            applyGridColumns(it)
        }

        observeViewModel()
        viewModel.refresh(com.procedure.mobile.disconnectMode)
    }

    private fun observeViewModel() {

        // observe items
        viewModel.items.observe(viewLifecycleOwner, Observer { list ->
            // 어댑터 생성 — listener를 'this'로 넘기거나 null로 넘길 수 있음.
            // 기존 코드에서는 this를 넘겼으므로 this를 넘기면 클릭 콜백이 동작합니다.
            // 만약 클릭 처리를 ViewModel/Activity가 담당하면 그쪽을 넘기면 됩니다.
            renderList(list)
        })

        viewModel.errorMessage.observe(viewLifecycleOwner, Observer { err ->
            err?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun renderList(items: List<DocItem>) {

        val external = requireActivity().getExternalFilesDirs(null).first()

        val adapter = PeriodListItemAdapter(
            requireActivity(),
            items,
            this, // ❗ null 들어가면 에러 → Fragment 자체가 listener
            external,
            "시험결과"
        )

        binding.gridView.adapter = adapter

        if (items.isEmpty()) {
            binding.noData.visibility = View.VISIBLE
            binding.gridView.visibility = View.GONE
        } else {
            binding.noData.visibility = View.GONE
            binding.gridView.visibility = View.VISIBLE
        }
    }

    override fun setGridViewColumns(columns: Int) {
        // binding 초기화 전이라면 적용하지 말고 저장만
        if (!this::binding.isInitialized) {
            pendingColumns = columns
            return
        }
        applyGridColumns(columns)
    }

    private fun applyGridColumns(columns: Int) {
        binding.gridView.numColumns = columns
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }

    override fun reload() {
        viewModel.refresh(com.procedure.mobile.disconnectMode)
    }

    // ========================
    //   Listener 구현부
    // ========================
    override fun onPJBButtonClick(item: DocItem, data: DocItemData) {
        val fragment = PjbViewerFragment().apply {
            arguments = Bundle().apply {
                putBoolean("readOnly", false)
                putInt("TST_UNQ_KY_VAL", data.TST_UNQ_KY_VAL)
                putString("atctCtfy", data.atctCtfy)
                putString("title", data.title)
                putStringArrayList("procedureFileList", ArrayList(data.fileNames))
                putInt("originFileSize", data.originFileSize)
                putInt("FRM_UNQ_KY_VAL", item.FRM_UNQ_KY_VAL)
                putInt("UNQ_KY_VAL", item.UNQ_KY_VAL)
                putString("PRSTS_CFY", item.PRSTS_CFY)
            }
        }
        // 필요 시 Fragment 전환 코드 추가
        eventOpenDocument?.postValue(Unit)
    }

    override fun onTestButtonClick(item: DocItem, data: DocItemData) {
        val fragment = PeriodViewerFragment().apply {
            arguments = Bundle().apply {
                putInt("TST_UNQ_KY_VAL", data.TST_UNQ_KY_VAL)
                putString("atctCtfy", data.atctCtfy)
                putString("title", data.title)
                putStringArrayList("procedureFileList", ArrayList(data.fileNames))
                putInt("originFileSize", data.originFileSize)
                putInt("FRM_UNQ_KY_VAL", item.FRM_UNQ_KY_VAL)
                putString("PRSTS_CFY", item.PRSTS_CFY)
                putString("PRCDOC_NO", item.PRCDOC_NO)
                putString("DOC_TYP", item.DOC_TYP)
                putString("DOC_PART_NO", item.DOC_PART_NO)
            }
        }
        // Fragment 부착 로직 필요 시 넣기
        eventOpenDocument?.postValue(Unit)
    }
}
