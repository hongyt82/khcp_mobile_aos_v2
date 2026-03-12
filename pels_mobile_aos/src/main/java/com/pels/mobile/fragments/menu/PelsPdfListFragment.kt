package com.pels.mobile.fragments.menu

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

class PelsPdfListFragment : Fragment(), PelsFragmentStaticRefReleasable {
    private var eventOpenDocument: MutableLiveData<OpenDocumentInfo>? = null

    private lateinit var binding: FragmentPdfListBinding

    private val viewModel: PelsPdfListViewModel by viewModels {
        PelsPdfListViewModelFactory(requireActivity().application)
    }

    private var parentTag: String? = null
    private var downloadDialog: AlertDialog? = null
    private var selPdfInfo: PdfItemInfo? = null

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
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupObservers()
        viewModel.refresh()
    }

    fun setEventOpenDocument(eventOpenDocument: MutableLiveData<OpenDocumentInfo>) {
        this.eventOpenDocument = eventOpenDocument
    }

    private fun setupObservers() {
        viewModel.items.observe(viewLifecycleOwner) { items ->
            binding.listview.adapter = PelsPdfListAdapter(requireContext(), items, viewModel.eventSelectedItem)
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            errorMessage?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
        }

        binding.listview.setOnItemClickListener { _, _, position, _ ->
            selPdfInfo = viewModel.items.value?.get(position)
            selPdfInfo?.let { pdfInfo ->
                viewModel.showLoading.value = true
                viewModel.downloadPdf(requireActivity().application, pdfInfo)
            }
        }

        viewModel.downloadedPdfFile.observe(viewLifecycleOwner) { file ->
            file?.let { f ->
                selPdfInfo?.let { pdfInfo ->
                    viewModel.showLoading.value = false
                    eventOpenDocument?.value = OpenDocumentInfo(f, pdfInfo)
                }
            }
        }

        viewModel.isDownloading.observe(viewLifecycleOwner) { downloading ->
            if (downloading) showDownloadDialog()
            else hideDownloadDialog()
        }
    }

    private fun showDownloadDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_pdf_download_progress, null)
        val progressBar = view.findViewById<ProgressBar>(R.id.progressBar)
        val tvPercent = view.findViewById<TextView>(R.id.tvPercent)

        downloadDialog = AlertDialog.Builder(requireContext())
            .setView(view)
            .setCancelable(false)
            .create()

        viewModel.downloadProgress.observe(viewLifecycleOwner) { progress ->
            progressBar.progress = progress
            tvPercent.text = getString(R.string.percent_format, progress)
        }
        downloadDialog?.show()
    }

    private fun hideDownloadDialog() {
        downloadDialog?.dismiss()
        downloadDialog = null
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
}
