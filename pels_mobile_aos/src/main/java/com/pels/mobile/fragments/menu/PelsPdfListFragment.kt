package com.pels.mobile.fragments.menu

import android.app.Application
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.MutableLiveData
import com.pels.mobile.R
import com.pels.mobile.adapters.PelsPdfListAdapter
import com.pels.mobile.api.data.OpenDocumentInfo
import com.pels.mobile.api.data.PdfItemInfo
import com.pels.mobile.manager.PelsMainFragmentRegistry
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.viewmodel.PelsPdfListViewModel
import com.pels.mobile.viewmodel.factory.PelsPdfListViewModelFactory
import com.pels.mobile.databinding.FragmentPdfListBinding
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.viewmodel.PelsSharedViewModel

class PelsPdfListFragment : Fragment(), PelsFragmentStaticRefReleasable {
    private var eventOpenDocument: MutableLiveData<DownloadedDocumentInfo>? = null

    private lateinit var binding: FragmentPdfListBinding

    private val viewModel: PelsPdfListViewModel by lazy {
        PelsPdfListViewModel(
            requireContext().applicationContext as Application
        )
    }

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

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupObservers()
        viewModel.refresh()

        val screenWidth = resources.displayMetrics.widthPixels
        updateGridColumns(screenWidth)

        when(parentTag){
            PelsMainFragmentRegistry.PdfListMode.PENDING -> {
                sharedViewModel.pendingList.observe(viewLifecycleOwner){
                    viewModel.setDocList(it)
                }
            }
            PelsMainFragmentRegistry.PdfListMode.PROGRESS -> {
                sharedViewModel.progressList.observe(viewLifecycleOwner){
                    viewModel.setDocList(it)
                }
            }
            PelsMainFragmentRegistry.PdfListMode.COMPLETE -> {
                sharedViewModel.completeList.observe(viewLifecycleOwner){
                    viewModel.setDocList(it)
                }
            }
        }
    }

    fun setDocList(docList: List<DownloadedDocumentInfo>){
        viewModel.setDocList(docList)
    }

    fun setEventOpenDocument(eventOpenDocument: MutableLiveData<DownloadedDocumentInfo>) {
        this.eventOpenDocument = eventOpenDocument
    }

    private fun setupObservers() {
        viewModel.items.observe(viewLifecycleOwner) { items ->
            binding.gridView.adapter = PelsPdfListAdapter(requireContext(), items, viewModel.eventSelectedItem)
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            errorMessage?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
        }

        binding.gridView.setOnItemClickListener { _, _, position, _ ->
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
            viewModel.refresh()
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
}
