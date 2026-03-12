package com.procedure.mobile.fragment.tab_list_form

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.procedure.mobile.adapter.PeriodListItemAdapter
import com.procedure.mobile.data.DocItem
import com.procedure.mobile.data.DocItemData
import com.procedure.mobile.databinding.FragmentListPeriodBinding
import com.procedure.mobile.disconnectMode
import com.procedure.mobile.interface_class.PeriodListItemListener
import com.procedure.mobile.interface_class.SizableGridView
import com.procedure.mobile.interface_class.OnReloadInterface

class PeriodListFragment : Fragment(), OnReloadInterface, PeriodListItemListener, SizableGridView {
    override var eventOpenDocument:MutableLiveData<Unit>? = null
    override var pendingColumns: Int? = null

    private val viewModel: PeriodListViewModel by viewModels()
    private lateinit var binding: FragmentListPeriodBinding
    private var parentTag: String? = null

    companion object {
        fun newInstance(tag: String): PeriodListFragment {
            val fragment = PeriodListFragment()
            val args = Bundle()
            args.putString("tag", tag)
            fragment.arguments = args
            return fragment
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

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        parentTag = arguments?.getString("tag")

        binding = FragmentListPeriodBinding.inflate(inflater, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        binding.vm = viewModel

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        pendingColumns?.let {
            applyGridColumns(it)
        }

        // observe items
        viewModel.items.observe(viewLifecycleOwner, Observer { list ->
            // 어댑터 생성 — listener를 'this'로 넘기거나 null로 넘길 수 있음.
            // 기존 코드에서는 this를 넘겼으므로 this를 넘기면 클릭 콜백이 동작합니다.
            // 만약 클릭 처리를 ViewModel/Activity가 담당하면 그쪽을 넘기면 됩니다.
            val externalStorage = requireActivity().getExternalFilesDirs(null)[0]
            val adapter = PeriodListItemAdapter(requireActivity(), list, this, externalStorage)
            binding.gridView.adapter = adapter

            binding.noData.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        })

        viewModel.errorMessage.observe(viewLifecycleOwner, Observer { err ->
            err?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
        })

        // 초기 로드
        viewModel.refresh(disconnectMode)
    }

    // PeriodListItemListener 구현 — 어댑터에서 item click 호출시 이쪽으로 온다
    override fun onPJBButtonClick(item: DocItem, data: DocItemData) {
        // 기존의 fragment 생성 로직 유지
//        val fragment = com.procedure.mobile.fragment.PjbViewerFragment()
//        fragment.arguments = Bundle().apply {
//            putBoolean("isLeft", isLeft!!)
//            putBoolean("readOnly", false)
//            putInt("TST_UNQ_KY_VAL", data.TST_UNQ_KY_VAL)
//            putString("atctCtfy", data.atctCtfy)
//            putString("title", data.title)
//            putStringArrayList("procedureFileList", data.fileNames.toMutableList() as ArrayList<String>)
//            putInt("originFileSize", data.originFileSize)
//            putInt("FRM_UNQ_KY_VAL", item.FRM_UNQ_KY_VAL)
//            putInt("UNQ_KY_VAL", item.UNQ_KY_VAL)
//            putString("PRSTS_CFY", item.PRSTS_CFY)
//        }

        // 예: 프래그먼트 교체 시 사용하던 로직 호출
        // (activity as? MasterActivity)?.replaceFragment(isLeft!!, fragment, parentTag ?: "")
        eventOpenDocument?.postValue(Unit)
    }

    override fun onTestButtonClick(item: DocItem, data: DocItemData) {
        // 기존 로직 그대로
        eventOpenDocument?.postValue(Unit)
    }

    override fun reload() {
        viewModel.refresh(com.procedure.mobile.disconnectMode)
    }
}