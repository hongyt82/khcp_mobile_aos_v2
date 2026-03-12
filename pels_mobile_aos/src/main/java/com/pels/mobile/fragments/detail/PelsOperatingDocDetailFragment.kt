package com.pels.mobile.fragments.detail

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.pels.mobile.R
import com.pels.mobile.adapters.PelsOperatingDocPdfListAdapter
import com.pels.mobile.api.dummy.PelsDummyRepository
import com.pels.mobile.datas.IdentifiedItem
import com.pels.mobile.datas.OperatingDocItem
import com.pels.mobile.datas.OperatingDocPdfItem
import com.pels.mobile.datas.assignListAdapterIds
import com.pels.mobile.databinding.FragmentOperatingDocDetailBinding
import com.pels.mobile.manager.PelsMainFragmentRegistry
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import kotlinx.coroutines.launch

/**
 * 운영절차서 검색 결과 리스트에서 항목 클릭 시 표시되는 상세 화면.
 * 선택한 문서에 대한 제목/문서상태/사용자 정보와 첨부 PDF 목록을 보여준다.
 * 반드시 싱글턴 하나의 인스턴스만 유지한다.
 */
class PelsOperatingDocDetailFragment : Fragment(), PelsFragmentStaticRefReleasable {

    companion object {
        @Volatile
        private var instance: PelsOperatingDocDetailFragment? = null

        fun getInstance(): PelsOperatingDocDetailFragment =
            instance ?: synchronized(this) {
                instance ?: PelsOperatingDocDetailFragment().also { instance = it }
            }
    }

    private var _binding: FragmentOperatingDocDetailBinding? = null
    private val binding get() = _binding!!

    private val repository = PelsDummyRepository()
    private val doc: OperatingDocItem
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requireArguments().getParcelable(
                PelsMainFragmentRegistry.Args.ARG_DOC,
                OperatingDocItem::class.java
            )
        } else {
            @Suppress("DEPRECATION")
            requireArguments().getParcelable(PelsMainFragmentRegistry.Args.ARG_DOC)
        }
            ?: throw IllegalStateException("PelsOperatingDocDetailFragment requires ${PelsMainFragmentRegistry.Args.ARG_DOC}")
    private var currentPdfList: List<IdentifiedItem<OperatingDocPdfItem>> = emptyList()
    private lateinit var pdfAdapter: PelsOperatingDocPdfListAdapter

    private fun onPdfSelectionChanged(id: Long, selected: Boolean) {
        currentPdfList = currentPdfList.map { identified ->
            if (identified.listAdapterId == id) identified.copy(item = identified.item.copy(selected = selected))
            else identified
        }
        pdfAdapter.submitList(currentPdfList)
        if (_binding != null) {
            binding.btnSelectCount.text = getString(
                R.string.operating_doc_detail_select_count,
                currentPdfList.count { it.item.selected })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOperatingDocDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val currentDoc = doc
        binding.etTitle.setText(currentDoc.longName.ifEmpty { currentDoc.docNo })
        binding.etStatus.setText("P3")
        binding.etUser.setText("19190757")

        if (!::pdfAdapter.isInitialized) {
            pdfAdapter = PelsOperatingDocPdfListAdapter(::onPdfSelectionChanged)
        }
        binding.recyclerViewPdf.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewPdf.adapter = pdfAdapter

        viewLifecycleOwner.lifecycleScope.launch {
            val rawList = repository.getOperatingDocPdfs(currentDoc)
            currentPdfList = rawList.assignListAdapterIds()
            pdfAdapter.submitList(currentPdfList)
            binding.btnSelectCount.text = getString(R.string.operating_doc_detail_select_count, 0)
        }

        binding.btnDownload.setOnClickListener { /* TODO: 다운로드 처리 */ }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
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
