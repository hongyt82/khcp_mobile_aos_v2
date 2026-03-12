package com.procedure.mobile.fragment.tab_list_form

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.material3.TimeInput
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.MutableLiveData
import com.google.zxing.integration.android.IntentIntegrator
import com.google.zxing.integration.android.IntentResult
import com.procedure.mobile.adapter.OutcomeListItemAdapter
import com.procedure.mobile.data.OutcomeItem
import com.procedure.mobile.databinding.FragmentListOutcomeBinding
import com.procedure.mobile.interface_class.SizableGridView
import com.procedure.mobile.network.repository.OutcomeRepository

class ListOutcomeFragment : Fragment(), SizableGridView {
    var eventBack: MutableLiveData<Unit>? = null
    var eventBackToFormType: MutableLiveData<Unit>? = null

    override var pendingColumns: Int? = null
    override var eventOpenDocument: MutableLiveData<Unit>? = null

    private lateinit var binding: FragmentListOutcomeBinding
    private lateinit var adapter: OutcomeListItemAdapter

    private var TST_UNQ_KY_VAL: Int? = null
    private var FRM_UNQ_KY_VAL: Int? = null
    private var PRC_NM:String? = null
    private var TITL_NM:String? = null
    private var parentTag: String? = null

    private val viewModel: ListOutcomeViewModel by viewModels {
        ListOutcomeVMFactory(OutcomeRepository())
    }

    companion object {
        fun newInstance(
            tag: String,
            FRM_UNQ_KY_VAL: Int,
            TST_UNQ_KY_VAL: Int,
            PRC_NM:String,
            TITL_NM:String
        ): ListOutcomeFragment {
            val fragment = ListOutcomeFragment()
            val args = Bundle()
            args.putString("tag", tag)
            args.putInt("FRM_UNQ_KY_VAL", FRM_UNQ_KY_VAL)
            args.putInt("TST_UNQ_KY_VAL", TST_UNQ_KY_VAL)
            args.putString("PRC_NM",PRC_NM)
            args.putString("TITL_NM",TITL_NM)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentListOutcomeBinding.inflate(inflater, container, false)
        binding.vm = viewModel
        binding.lifecycleOwner = viewLifecycleOwner

        return binding.root
    }



    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        parentTag = arguments?.getString("tag")
        TST_UNQ_KY_VAL = arguments?.getInt("TST_UNQ_KY_VAL")
        FRM_UNQ_KY_VAL = arguments?.getInt("FRM_UNQ_KY_VAL")
        PRC_NM = arguments?.getString("PRC_NM")
        TITL_NM = arguments?.getString("TITL_NM")

        PRC_NM?.let {viewModel.textCheckType.value=it}
        TITL_NM?.let {viewModel.textCheckTypeSub.value=it}

        adapter = OutcomeListItemAdapter(requireContext(), listOf())
        binding.gridView.adapter = adapter

        pendingColumns?.let {
            applyGridColumns(it)
        }

        eventBack?.let {
            viewModel.eventBack = it
        }

        eventBackToFormType?.let {
            viewModel.eventBackToFormType = it
        }

        observeViewModel()
        setListeners()

        loadData()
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

    private fun observeViewModel() {
        viewModel.items.observe(viewLifecycleOwner) { list ->
            adapter = OutcomeListItemAdapter(requireContext(), list)
            binding.gridView.adapter = adapter

            binding.noData.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            binding.gridView.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE

            binding.gridView.setOnItemClickListener { _, _, pos, _ ->
                openViewer(list[pos])
            }
        }


    }

    private fun loadData() {
        viewModel.load(TST_UNQ_KY_VAL!!, FRM_UNQ_KY_VAL!!)
    }

    private val qrScanLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { result ->

            val data = result.data
            val intentResult: IntentResult? =
                IntentIntegrator.parseActivityResult(result.resultCode, data)

            if (intentResult?.contents != null) {
                viewModel.filterByQr(intentResult.contents!!)
                binding.btnQrScan.visibility = View.GONE
                binding.btnQrScanX.visibility = View.VISIBLE
            } else {
                Toast.makeText(requireContext(), "QR 인식 실패", Toast.LENGTH_SHORT).show()
            }
        }

    private fun setListeners() {
        binding.btnQrScan.setOnClickListener {
            val integrator = IntentIntegrator(requireActivity())
            integrator.setPrompt("QR 자동 인식 중...")
            integrator.setOrientationLocked(false)
            integrator.setBeepEnabled(true)
            integrator.setTimeout(10000)

            qrScanLauncher.launch(integrator.createScanIntent())
        }

        binding.btnQrScanX.setOnClickListener {
            loadData()

            binding.btnQrScan.visibility = View.VISIBLE
            binding.btnQrScanX.visibility = View.GONE
        }
    }

    private fun openViewer(item: OutcomeItem) {
        eventOpenDocument?.value = Unit
        // TODO: 기존 showViewer()의 문서 다운로드 + Fragment 이동 처리 연결
    }
}