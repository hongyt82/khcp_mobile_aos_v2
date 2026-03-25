package com.pels.mobile.fragments.menu

import android.app.Application
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.pels.mobile.R
import com.pels.mobile.adapters.PelsPdfListAdapter
import com.pels.mobile.manager.PelsMainFragmentRegistry
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.viewmodel.PelsPdfListViewModel
import com.pels.mobile.databinding.FragmentPdfListBinding
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.manager.DocUploadQueueManager
import com.pels.mobile.manager.UPDATE_DOC_QUEUE_STATUS
import com.pels.mobile.viewmodel.PelsSharedViewModel
import kotlin.getValue

class PelsPdfListFragment : Fragment(), PelsFragmentStaticRefReleasable {
    private var eventOpenDocument: MutableLiveData<DownloadedDocumentInfo>? = null
    private var eventDeleteDocument: MutableLiveData<List<DownloadedDocumentInfo>>? = null
    private var eventRequestUpdatedDocument: MutableLiveData<List<DownloadedDocumentInfo>>? = null

    private lateinit var binding: FragmentPdfListBinding

    private val viewModel: PelsPdfListViewModel by viewModels()

    private val sharedViewModel: PelsSharedViewModel by activityViewModels()
    private var parentTag: String? = null
    private var selPdfInfo: DownloadedDocumentInfo? = null


    companion object {
        private val instanceMap = mutableMapOf<String, PelsPdfListFragment>()
        private val lock = Any()

        /** 태그별 싱글톤 (PENDING / PROGRESS / COMPLETE 각 1개씩) */
        fun getInstance(tag: String): PelsPdfListFragment = synchronized(lock) {
            instanceMap.getOrPut(tag) {
                PelsPdfListFragment().apply { arguments = Bundle().apply { putString(PelsMainFragmentRegistry.Args.ARG_LIST_MODE, tag) } }
            }
        }

        /** @deprecated Use getInstance(tag) for singleton. Kept for API compatibility. */
        fun newInstance(tag: String): PelsPdfListFragment = getInstance(tag)

        internal fun removeFromCache(tag: String?) {
            if (tag != null) synchronized(lock) { instanceMap.remove(tag) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        parentTag = arguments?.getString(PelsMainFragmentRegistry.Args.ARG_LIST_MODE)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_pdf_list, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel

        binding.gridView.post {
            updateGridColumns(binding.gridView.width)
        }

        binding.btnUpdate.isEnabled = parentTag != PelsMainFragmentRegistry.PdfListMode.COMPLETE

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupObservers()
        viewModel.refresh()

        val screenWidth = resources.displayMetrics.widthPixels

        sharedViewModel.updateQueueStatusEvent.observe(viewLifecycleOwner) { udqs ->
            setUpdateDocumentStatus(udqs)
        }

        updateGridColumns(screenWidth)
    }

    override fun onResume() {
        super.onResume()
        binding.gridView.post {
            updateGridColumns(binding.gridView.width)
        }
        reloadList()
    }

    fun reloadList(){
        when(parentTag){
            PelsMainFragmentRegistry.PdfListMode.PENDING -> {
                viewModel.setDocList(sharedViewModel.pendingList)
            }
            PelsMainFragmentRegistry.PdfListMode.PROGRESS -> {
                viewModel.setDocList(sharedViewModel.progressList)
            }
            PelsMainFragmentRegistry.PdfListMode.COMPLETE -> {
                viewModel.setDocList(sharedViewModel.completeList)
            }
        }
    }

    fun setEventOpenDocument(eventOpenDocument: MutableLiveData<DownloadedDocumentInfo>) {
        this.eventOpenDocument = eventOpenDocument
    }

    fun setEventDeleteDocument(eventDeleteDocument: MutableLiveData<List<DownloadedDocumentInfo>>) {
        this.eventDeleteDocument = eventDeleteDocument
    }

    fun setEventRequestUpdatedDocument(eventRequestUpdatedDocument: MutableLiveData<List<DownloadedDocumentInfo>>) {
        this.eventRequestUpdatedDocument = eventRequestUpdatedDocument
    }

    private fun setupObservers() {
        sharedViewModel.eventChangeLists.observe(viewLifecycleOwner) {
            reloadList()
        }

        viewModel.items.observe(viewLifecycleOwner) { items ->
            //binding.gridView.adapter = PelsPdfListAdapter(requireContext(), items, binding.gridView)
            binding.listview.adapter = PelsPdfListAdapter(requireContext(), items)
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            errorMessage?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.eventDeleteDocument.observe(viewLifecycleOwner) {
            val adapter = binding.gridView.adapter as PelsPdfListAdapter
            adapter.apply {
                val selectedItems = getSelectedItems()
                //1. 문서뷰어에서 열린 문서 닫음
                eventDeleteDocument?.postValue(selectedItems)
                //2. db와 파일 삭제
                viewModel.deleteDocument(selectedItems)
                //3. 리스트 뷰어 업데이트
                sharedViewModel.loadDownloadList()
                reloadList()
            }
        }

        viewModel.eventRequestUpdateDocument.observe(viewLifecycleOwner) { updateList ->
            eventRequestUpdatedDocument?.postValue(updateList)
        }

        binding.gridView.setOnItemClickListener { _, _, position, _ ->
            selPdfInfo = viewModel.items.value?.get(position)
            selPdfInfo?.let { pdfInfo ->
                //viewModel.showLoading.value = true
                this.eventOpenDocument?.postValue(pdfInfo)
            }
        }

        binding.listview.setOnItemClickListener { _, _, position, _ ->
            selPdfInfo = viewModel.items.value?.get(position)
            selPdfInfo?.let { pdfInfo ->
                //viewModel.showLoading.value = true
                this.eventOpenDocument?.postValue(pdfInfo)
            }
        }
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            binding.gridView.post {
                updateGridColumns(binding.gridView.width)
            }
            reloadList()
        }
    }

    override fun releaseStaticRefOnDestroy() {
        removeFromCache(parentTag)
    }

    override fun releaseStaticRefOnDetach(isRemoving: Boolean) {
        if (isRemoving) removeFromCache(parentTag)
    }

    override fun onDetach() {
        super.onDetach()
        PelsFragmentCleanup.onDetach(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        PelsFragmentCleanup.onDestroy(this)
    }

    fun updateGridColumns(screenWidth: Int) {
        val columns = when {
            //com.procedure.mobile.isPhone -> 1
            screenWidth >= 1500 -> 3
            screenWidth >= 1000 -> 2
            else -> 1
        }

        binding.gridView.numColumns = columns
    }

    fun setUpdateDocumentStatus(udqs: UPDATE_DOC_QUEUE_STATUS){
        //1. 해당 업데이트 상태 변경된 문서가 해당 리스트에 있는지 검사
        val ddinfo = viewModel.items.value?.find { it.docInfo.TST_UNQ_KY_VAL == udqs.TST_UNQ_KY_VAL }
        if(ddinfo == null) return
        //2. 리스트에 있는 아이템이면 상태 업데이트
        ddinfo.updateStatus = when(udqs.status){
            DocUploadQueueManager.SEND_QUEUE_STATUS.done -> "E"
            DocUploadQueueManager.SEND_QUEUE_STATUS.sending -> "S"
            else -> ""
        }
        reloadList()
    }
}
