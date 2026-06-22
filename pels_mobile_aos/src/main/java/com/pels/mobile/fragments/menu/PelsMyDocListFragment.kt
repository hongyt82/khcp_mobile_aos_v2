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
import androidx.lifecycle.lifecycleScope
import com.pels.mobile.R
import com.pels.mobile.adapters.MyDocListAdapter
import com.pels.mobile.databinding.FragmentMydocListBinding
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.ExamItem
import com.pels.mobile.dialogs.PelsAlertDialog
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.manager.task.PelsFragmentTaskStrategy
import com.pels.mobile.viewmodel.PelsMyDocListViewModel
import com.pels.mobile.viewmodel.PelsOperatingViewModel
import kotlinx.coroutines.launch
import okhttp3.internal.notifyAll
import kotlin.getValue

class PelsMyDocListFragment : Fragment(), PelsFragmentTaskStrategy, PelsFragmentStaticRefReleasable {

    companion object {
        @Volatile
        private var instance: PelsMyDocListFragment? = null
        var listenerDownloadedDocument:((DownloadedDocumentInfo)->Unit)? = null

        fun getInstance(): PelsMyDocListFragment =
            instance ?: synchronized(this) {
                instance ?: PelsMyDocListFragment().also { instance = it }
            }
    }

    private lateinit var binding: FragmentMydocListBinding
    private val operatingViewModel: PelsOperatingViewModel by viewModels()
    private val viewModel: PelsMyDocListViewModel by viewModels()

    private var downloadDialog: AlertDialog? = null
    private var selPdfInfo: ExamItem? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(
            inflater,
            R.layout.fragment_mydoc_list,
            container,
            false
        )
        binding.lifecycleOwner = viewLifecycleOwner
        binding.operatingViewModel = operatingViewModel
        binding.viewModel = viewModel

        viewModel.application = requireActivity().application

        binding.gridView.post {
            updateGridColumns(binding.gridView.width)
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        //binding.recyclerView.adapter = adapter

        val screenWidth = resources.displayMetrics.widthPixels
        updateGridColumns(screenWidth)

        setupObservers()
    }

    override fun onResume() {
        super.onResume()
        val screenWidth = resources.displayMetrics.widthPixels
        updateGridColumns(screenWidth)
        viewModel.refresh()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            binding.gridView.post {
                updateGridColumns(binding.gridView.width)
            }
            viewModel.refresh()
        }
    }

    override fun releaseStaticRefOnDestroy() {
        if (instance === this) instance = null
    }

    override fun releaseStaticRefOnDetach(isRemoving: Boolean) {
        if (isRemoving && instance === this) instance = null
    }

    override fun onDetach() {
        super.onDetach()
        PelsFragmentCleanup.onDetach(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        PelsFragmentCleanup.onDestroy(this)
    }

    private fun setupObservers(){
        viewModel.items.observe(viewLifecycleOwner){ items ->
            binding.listview.adapter = MyDocListAdapter(requireContext(), items)
            //binding.gridView.adapter = MyDocGridAdapter(requireContext(), items)
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            if (errorMessage == null) return@observe
            viewModel.showLoading.value = false
            errorMessage?.let {
                //Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
//                android.app.AlertDialog.Builder(requireContext())
//                    .setTitle("에러")
//                    .setMessage(it)
//                    .setPositiveButton("확인", null)
//                    .show()
                PelsAlertDialog(requireContext(),
                    "에러가 발생했습니다.",
                    it){

                }.show()
            }
            viewModel.clearErrorMessage()
        }

        binding.gridView.setOnItemClickListener { parent, view, position, id ->
            // 다운로드/로딩 진행 중 연타로 인한 중복 요청 방지 (추가 UI 없고, 클릭만 무시)
            if (viewModel.isDownloading.value == true || viewModel.showLoading.value == true) {
                return@setOnItemClickListener
            }

            selPdfInfo = viewModel.items.value?.get(position)

            if (selPdfInfo?.isDownloadCompleted == true) {
                PelsAlertDialog(requireContext(),
                    "이미 다운로드 된 문서입니다.",
                    "작업문서에서 볼 수 있습니다."){

                }.show()
                return@setOnItemClickListener
            }

            selPdfInfo?.let { pdfInfo ->
                viewModel.showLoading.value = true
                viewModel.getItemInfo(pdfInfo)
            }
        }

        binding.listview.setOnItemClickListener { parent, view, position, id ->
            // 다운로드/로딩 진행 중 연타로 인한 중복 요청 방지 (기존 동작 영향 최소: 추가 UI 없음, 클릭만 무시)
            if (viewModel.isDownloading.value == true || viewModel.showLoading.value == true) {
                return@setOnItemClickListener
            }

            selPdfInfo = viewModel.items.value?.get(position)

            if (selPdfInfo?.isDownloadCompleted == true) {
                PelsAlertDialog(requireContext(),
                    "이미 다운로드 된 문서입니다.",
                    "작업문서에서 볼 수 있습니다."){

                }.show()
                return@setOnItemClickListener
            }

            selPdfInfo?.let { pdfInfo ->
                viewModel.showLoading.value = true
                viewModel.getItemInfo(pdfInfo)
            }
        }


        viewModel.downloadedPdfFile.observe(viewLifecycleOwner) { downloadInfo ->
            if (downloadInfo == null) return@observe
            viewModel.showLoading.value = false
            viewLifecycleOwner.lifecycleScope.launch {
                DOFileManager.getInstance().insertDocument(downloadInfo)
                listenerDownloadedDocument?.invoke(downloadInfo)
            }

            val listDoc = viewModel.items.value
            for (item in listDoc!!){
                if (item.CHCK_SNO == downloadInfo.docInfo.CHCK_SNO) {
                    item.isDownloadCompleted = true
                    //val adapter = binding.gridView.adapter as MyDocListAdapter
                    //adapter.updateDownloadStatus(item.CHCK_SNO!!, "D", binding.gridView, true)
                    val adapter = binding.listview.adapter as MyDocListAdapter
                    adapter.updateDownloadStatus(item.CHCK_SNO, "D", binding.listview, true)
                    PelsAlertDialog(requireContext(),
                        "작업문서에 다운로드 완료되었습니다.",
                        "작업문서에서 볼 수 있습니다."){

                    }.show()
                    break
                }
            }

            viewModel.clearDownloadedPdfFileEvent()
        }

        viewModel.startDownloadImageList.observe(viewLifecycleOwner) { downDocInfo ->
            if (downDocInfo==null) return@observe
            viewModel.downloadImages(downDocInfo)
        }

        viewModel.isDownloading.observe(viewLifecycleOwner) { downloading ->
            if (downloading) showDownloadDialog()
            else hideDownloadDialog()
        }
    }

    private fun showDownloadDialog() {
        if (downloadDialog == null) {
            val view = layoutInflater.inflate(R.layout.dialog_download, null)
            val progressBar = view.findViewById<ProgressBar>(R.id.progressBar)
            val tvPercent = view.findViewById<TextView>(R.id.tvPercent)
            val tvCompletedCount = view.findViewById<TextView>(R.id.tvCompletedCount)

            downloadDialog = AlertDialog.Builder(requireContext())
                .setView(view)
                .setCancelable(false) // ❗ 다운로드 중 터치 방지
                .create()

            viewModel.downloadProgress.observe(viewLifecycleOwner) { progress ->
                progressBar.progress = progress
                tvPercent.text = "$progress%"
            }

            viewModel.downloadComplatedCount.observe(viewLifecycleOwner) { szCount ->
                tvCompletedCount.visibility = view.visibility
                tvCompletedCount.text = szCount
            }

            downloadDialog?.show()
        }
    }

    private fun hideDownloadDialog() {
        downloadDialog?.dismiss()
        downloadDialog = null
        viewModel.downloadProgress.removeObservers(viewLifecycleOwner)
        viewModel.downloadComplatedCount.removeObservers(viewLifecycleOwner)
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