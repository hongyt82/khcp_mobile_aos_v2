package com.procedure.mobile.apiTest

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
import com.procedure.mobile.R
import com.procedure.mobile.apiTest.adapter.DOPdfListAdapter
import com.procedure.mobile.apiTest.api.DOApiClient
import com.procedure.mobile.apiTest.api.data.DOPdfInfo
import com.procedure.mobile.apiTest.api.data.saveFile
import com.procedure.mobile.apiTest.api.data.toOverlayInfo
import com.procedure.mobile.apiTest.api.repository.DOApiPdfListViewModelFactory
import com.procedure.mobile.apiTest.api.repository.DOApiRepository
import com.procedure.mobile.data.TokenManager
import com.procedure.mobile.databinding.FragmentDoPdflistBinding
import java.io.File
import kotlin.getValue

data class DOOpenDocumentInfo(
    val File: File,
    val pdfInfo: DOPdfInfo
)

class DOPdfListFragment : Fragment(){
    private var eventOpenDocument:MutableLiveData<DOOpenDocumentInfo>? = null

    private lateinit var binding: FragmentDoPdflistBinding
    private val viewModel: DOPdfListViewModel by viewModels {
        DOApiPdfListViewModelFactory()
    }

    private var parentTag: String? = null
    private var downloadDialog: AlertDialog? = null
    private var downloadPdfFile: File? = null
    private var selPdfInfo: DOPdfInfo? = null

    companion object {
        fun newInstance(tag: String): DOPdfListFragment {
            val fragment = DOPdfListFragment()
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
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_do_pdflist, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        setupObservers()

        viewModel.refresh()
    }

    fun setEventOpenDocument(eventOpenDocument: MutableLiveData<DOOpenDocumentInfo>){
        this.eventOpenDocument = eventOpenDocument
    }

    private fun setupObservers(){
        viewModel.items.observe(viewLifecycleOwner){ items ->
            binding.listview.adapter = DOPdfListAdapter(requireContext(), items)
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            errorMessage?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
        }

        binding.listview.setOnItemClickListener { parent, view, position, id ->
            selPdfInfo = viewModel.items.value?.get(position)
            selPdfInfo?.let { pdfInfo ->
                viewModel.showLoading.value = true
                viewModel.downloadPdf(requireActivity().application, pdfInfo)
            }
        }

        viewModel.downloadedPdfFile.observe(viewLifecycleOwner) { file ->
            selPdfInfo?.let { pdfInfo ->
                viewModel.showLoading.value = false
                eventOpenDocument?.value = DOOpenDocumentInfo(
                    file,
                    pdfInfo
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