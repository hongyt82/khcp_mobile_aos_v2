package com.procedure.mobile.psTest

import android.content.res.Configuration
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
import androidx.lifecycle.MutableLiveData
import com.daon.pdf_frame.data.ConstraintsForTemplate
import com.daon.pdf_frame.data.OverlayInfo
import com.procedure.mobile.R
import com.procedure.mobile.apiTest.adapter.DOPdfListAdapter
import com.procedure.mobile.apiTest.api.data.DOPdfInfo
import com.procedure.mobile.databinding.FragmentPsPdflistBinding
import com.procedure.mobile.psTest.adapter.PSPdfListAdapter
import com.procedure.mobile.psTest.api.ExamItem
import java.io.File


data class PSOpenDocumentInfo(
    val File: File,
    val pdfInfo: ExamItem,
    val overlayInfo: OverlayInfo? = null,
    val constraintsInfo: ConstraintsForTemplate? = null
)

class PSPdfListFragment : Fragment(){
    private var eventOpenDocument:MutableLiveData<PSOpenDocumentInfo>? = null

    private lateinit var binding: FragmentPsPdflistBinding
    private val viewModel = PSPdfListViewModel()

    private var parentTag: String? = null
    private var downloadDialog: AlertDialog? = null
    private var downloadPdfFile: File? = null
    private var selPdfInfo: ExamItem? = null

    companion object {
        fun newInstance(tag: String): PSPdfListFragment {
            val fragment = PSPdfListFragment()
            fragment.arguments = Bundle().apply { putString("tag", tag) }
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        parentTag = arguments?.getString("tag")
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_ps_pdflist, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel

        viewModel.application = requireActivity().application

        binding.gridView.post {
            updateGridColumns(binding.gridView.width)
        }

        return binding.root
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)

        val screenWidth = resources.displayMetrics.widthPixels
        updateGridColumns(screenWidth)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        setupObservers()

        viewModel.refresh()
    }

    fun setEventOpenDocument(eventOpenDocument: MutableLiveData<PSOpenDocumentInfo>){
        this.eventOpenDocument = eventOpenDocument
    }

    private fun setupObservers(){
        viewModel.items.observe(viewLifecycleOwner){ items ->
            //binding.listview.adapter =
            binding.gridView.adapter =
                PSPdfListAdapter(requireContext(), items)
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            viewModel.showLoading.value = false
            errorMessage?.let {
                //Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                android.app.AlertDialog.Builder(requireContext())
                    .setTitle("에러")
                    .setMessage(it)
                    .setPositiveButton("확인", null)
                    .show()
            }
        }

//        binding.listview.setOnItemClickListener { parent, view, position, id ->
//            selPdfInfo = viewModel.items.value?.get(position)
//            selPdfInfo?.let { pdfInfo ->
//                viewModel.showLoading.value = true
//                viewModel.getItemInfo(requireActivity().application, pdfInfo)
//            }
//        }

        binding.gridView.setOnItemClickListener { parent, view, position, id ->
            selPdfInfo = viewModel.items.value?.get(position)
            selPdfInfo?.let { pdfInfo ->
                viewModel.showLoading.value = true
                viewModel.getItemInfo(requireActivity().application, pdfInfo)
            }
        }


        viewModel.downloadedPdfFile.observe(viewLifecycleOwner) { file ->
            selPdfInfo?.let { pdfInfo ->
                viewModel.showLoading.value = false
                eventOpenDocument?.value = PSOpenDocumentInfo(
                    file,
                    pdfInfo,
                    viewModel.overlayInfo,
                    viewModel.constraintsInfo
                )
            }
        }

        viewModel.isDownloading.observe(viewLifecycleOwner) { downloading ->
            if (downloading) showDownloadDialog()
            else hideDownloadDialog()
        }
    }

    private fun showDownloadDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_download, null)
        val progressBar = view.findViewById<ProgressBar>(R.id.progressBar)
        val tvPercent = view.findViewById<TextView>(R.id.tvPercent)

        downloadDialog = AlertDialog.Builder(requireContext())
            .setView(view)
            .setCancelable(false) // ❗ 다운로드 중 터치 방지
            .create()

        viewModel.downloadProgress.observe(viewLifecycleOwner) { progress ->
            progressBar.progress = progress
            tvPercent.text = "$progress%"
        }

        downloadDialog?.show()
    }

    private fun hideDownloadDialog() {
        downloadDialog?.dismiss()
        downloadDialog = null
    }

    fun updateGridColumns(screenWidth: Int) {
        val columns = when {
            com.procedure.mobile.isPhone -> 1
            screenWidth >= 1500 -> 3
            screenWidth >= 1000 -> 2
            else -> 1
        }

        binding.gridView.numColumns = columns
    }

    //backPressed 작업을 했나?
//    fun handleBackPressed(): Boolean{
//        return if (viewModel.listOutComFrame != null) {
//            viewModel.eventBackFromListOutcomeFragment.postValue(Unit)
//            true
//        } else if (viewModel.listCheckFrame != null) {
//            viewModel.eventBackFromListCheckFragment.postValue(Unit)
//            true
//        } else
//            false
//    }
}