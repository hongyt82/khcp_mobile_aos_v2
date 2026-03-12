package com.procedure.mobile.fragment.tab_list_form

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import com.procedure.mobile.adapter.DocListItemAdapter
import com.procedure.mobile.data.CheckFormTypeItem
import com.procedure.mobile.data.DocItem
import com.procedure.mobile.databinding.FragmentListCheckBinding
import com.procedure.mobile.interface_class.MasterButtonListener
import com.procedure.mobile.interface_class.OnReloadInterface
import com.procedure.mobile.interface_class.SizableGridView
import com.procedure.mobile.network.baseUrl
import com.procedure.mobile.showMessageDialog

class ListCheckFragment : Fragment(), OnReloadInterface, SizableGridView, MasterButtonListener {
    var activeCheckForm: CheckFormTypeItem? = null
    var eventBack: MutableLiveData<Unit>? = null
    var eventOpenOutcomListFragment: MutableLiveData<DocItem>? = null

    override var eventOpenDocument:MutableLiveData<Unit>? = null
    override var pendingColumns: Int? = null

    private lateinit var binding : FragmentListCheckBinding
    private lateinit var vm: ListCheckViewModel

    private var frmUnqKyVal: String? = null
    private var parentTag: String? = null

    companion object {
        fun newInstance(
            isLeft: Boolean,
            tag: String,
            FRM_UNQ_KY_VAL: String,
            checkForm: CheckFormTypeItem
        ): ListCheckFragment {
            val fragment = ListCheckFragment()
            val args = Bundle()
            args.putString("tag", tag)
            args.putString("FRM_UNQ_KY_VAL", FRM_UNQ_KY_VAL)
            fragment.arguments = args
            fragment.activeCheckForm = checkForm
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        vm = ViewModelProvider(this)[ListCheckViewModel::class.java]

        binding = FragmentListCheckBinding.inflate(inflater, container, false)
        binding.vm = vm
        binding.lifecycleOwner = viewLifecycleOwner
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        frmUnqKyVal = arguments?.getString("FRM_UNQ_KY_VAL")
        parentTag  = arguments?.getString("tag")

        binding.txtCheckType.text = "${activeCheckForm?.PRCDOC_NO}, ${activeCheckForm?.PRCDOC_NM}"
        binding.txtCheckType.setOnClickListener {
            eventBack?.postValue(Unit)
        }

        pendingColumns?.let {
            applyGridColumns(it)
        }

        initObserve()
        vm.loadList(frmUnqKyVal!!)
    }

    private fun initObserve() {

        vm.items.observe(viewLifecycleOwner) { list ->
            binding.gridView.adapter = DocListItemAdapter(requireContext(), list)

            binding.gridView.setOnItemClickListener { _, _, position, _ ->
                vm.onItemClick(list[position])
            }
        }

        vm.error.observe(viewLifecycleOwner) {
            it?.let { msg -> showMessageDialog(requireActivity(), "오류", msg) }
        }

        vm.openOutcome.observe(viewLifecycleOwner) { doc ->
            openOutcomeScreen(doc)
        }

        vm.openViewer.observe(viewLifecycleOwner) { doc ->
            openViewerScreen(doc)
        }
    }


    private fun openOutcomeScreen(doc: DocItem) {
        eventOpenOutcomListFragment?.postValue(doc)
    }


    private fun openViewerScreen(docItem: DocItem) {
        eventOpenDocument?.postValue(Unit)
        if (docItem.ATCT_CFY == "FME") {
            if (!docItem.OZD_FNAME1.isEmpty()) {
                var fileNames = listOfNotNull(
                    docItem.OZD_FNAME1
                )

                fileNames = fileNames.filter { it.isNotEmpty() }
                fileNames = fileNames.map { it.replace(".ozr", ".ozd") }
                fileNames = fileNames.map { baseUrl + "upload/" + it }

                val externalStorageVolumes =
                    requireActivity().getExternalFilesDirs(null)
                val primaryExternalStorage = externalStorageVolumes[0]

                var originFileNames = listOfNotNull(
                    docItem.FNAME1,
                    docItem.FNAME2,
                    docItem.FNAME3
                )

                originFileNames = originFileNames.filter { it.isNotEmpty() }
                originFileNames = originFileNames.map { it.replace(".ozr", ".ozd") }
                originFileNames = originFileNames.map { baseUrl + "ozd/" + it }

//                downloadFiles2(
//                    fileNames + originFileNames,
//                    (fileNames + originFileNames).map {
//                        "$primaryExternalStorage/${
//                            it.substringAfterLast(
//                                "/"
//                            )
//                        }"
//                    },
//                    (activity as? MasterActivity)
//                ) {
//                    val fragment = FmeViewerFragment()
//                    fragment.arguments = Bundle().apply {
//                        putBoolean("isLeft", isLeft!!)
//                        putInt("TST_UNQ_KY_VAL", docItem.TST_UNQ_KY_VAL)
//                        putString("atctCtfy", docItem.ATCT_CFY)
//                        putString("title", docItem.TITL_NM)
//                        putStringArrayList(
//                            "fileNames",
//                            fileNames.map { it.substringAfterLast("/") }
//                                .toMutableList() as ArrayList<String>
//                        )
//                        putStringArrayList(
//                            "fmeFileNames",
//                            originFileNames.map { it.substringAfterLast("/") }
//                                .toMutableList() as ArrayList<String>
//                        )
//                        putInt("originFileSize", -1)
//                        putInt("UNQ_KY_VAL", docItem.UNQ_KY_VAL)
//                        putString("PRSTS_CFY", docItem.PRSTS_CFY)
//                        putString("PRCDOC_NO", docItem.PRCDOC_NO)
//                        putString("DOC_TYP", docItem.DOC_TYP)
//                        putString("DOC_PART_NO", docItem.DOC_PART_NO)
//                    }
//
//                    (activity as? MasterActivity)?.replaceFragment(
//                        isLeft!!,
//                        fragment,
//                        parentTag ?: ""
//                    )
//                }
            } else {
                var fileNames = listOfNotNull(
                    docItem.FNAME1,
                    docItem.FNAME2,
                    docItem.FNAME3
                )

                fileNames = fileNames.filter { it.isNotEmpty() }
                fileNames = fileNames.map { it.replace(".ozr", ".ozd") }
                fileNames = fileNames.map { baseUrl + "ozd/" + it }

                val externalStorageVolumes =
                    requireActivity().getExternalFilesDirs(null)
                val primaryExternalStorage = externalStorageVolumes[0]

//                downloadFiles2(
//                    fileNames,
//                    fileNames.map {
//                        "$primaryExternalStorage/${
//                            it.substringAfterLast(
//                                "/"
//                            )
//                        }"
//                    },
//                    (activity as? MasterActivity)
//                ) {
//
//                    val fragment = FmeViewerFragment()
//                    fragment.arguments = Bundle().apply {
//                        putBoolean("isLeft", isLeft!!)
//                        putInt("TST_UNQ_KY_VAL", docItem.TST_UNQ_KY_VAL)
//                        putString("atctCtfy", docItem.ATCT_CFY)
//                        putString("title", docItem.TITL_NM)
//                        putStringArrayList(
//                            "fileNames",
//                            fileNames.map { it.substringAfterLast("/") }
//                                .toMutableList() as ArrayList<String>
//                        )
//                        putStringArrayList(
//                            "fmeFileNames",
//                            fileNames.map { it.substringAfterLast("/") }
//                                .toMutableList() as ArrayList<String>
//                        )
//                        putInt("originFileSize", fileNames.size)
//                        putInt("UNQ_KY_VAL", docItem.UNQ_KY_VAL)
//                        putString("PRSTS_CFY", docItem.PRSTS_CFY)
//                        putString("PRCDOC_NO", docItem.PRCDOC_NO)
//                        putString("DOC_TYP", docItem.DOC_TYP)
//                        putString("DOC_PART_NO", docItem.DOC_PART_NO)
//                    }
//
//                    (activity as? MasterActivity)?.replaceFragment(
//                        isLeft!!,
//                        fragment,
//                        parentTag ?: ""
//                    )
//
//                }
            }
        } else {
            var isFirst = true

            var fileNames = listOfNotNull(
                docItem.FNAME1,
                docItem.FNAME2,
                docItem.FNAME3,
                docItem.FNAME4,
                docItem.FNAME5
            )

            if (!docItem.OZD_FNAME1.isEmpty()) {
                isFirst = false

                fileNames = listOfNotNull(
                    docItem.OZD_FNAME1
                )

                fileNames = fileNames.filter { it.isNotEmpty() }
                fileNames = fileNames.map { it.replace(".ozr", ".ozd") }
                fileNames = fileNames.map { baseUrl + "upload/" + it }
            } else {
                fileNames = fileNames.filter { it.isNotEmpty() }
                fileNames = fileNames.map { it.replace(".ozr", ".ozd") }
                fileNames = fileNames.map { baseUrl + "ozd/" + it }

                if (docItem.PRCDOC_NO == "표준운영-9039") {
                    fileNames = fileNames.dropLast(1)
                }
            }

            var formFiles = listOfNotNull(
                docItem.FNAME1,
                docItem.FNAME2,
                docItem.FNAME3,
                docItem.FNAME4,
                docItem.FNAME5,
            )

            formFiles = formFiles.filter { it.isNotEmpty() }
            formFiles = formFiles.map { it.replace(".ozr", ".ozd") }
            formFiles = formFiles.map { baseUrl + "ozd/" + it }

            val externalStorageVolumes =
                requireActivity().getExternalFilesDirs(null)
            val primaryExternalStorage = externalStorageVolumes[0]

//            downloadFiles2(
//                fileNames + formFiles,
//                (fileNames + formFiles).map { "$primaryExternalStorage/${it.substringAfterLast("/")}" },
//                (activity as? MasterActivity)
//            ) {
//                var procedureFileList = fileNames.map { it.substringAfterLast("/") }
//                    .toMutableList() as ArrayList<String>
//
//                if (
//                    docItem.PRCDOC_NO == "안전보건-1313" || docItem.PRCDOC_NO == "안전보건-1315" || docItem.PRCDOC_NO == "안전보건-1304" || docItem.PRCDOC_NO == "안전보건-1102"
//                ) {
//                    if (procedureFileList.size > 1) {
//                        procedureFileList.subList(1, procedureFileList.size).clear()
//                    }
//                }
//
//                val fragment = CheckViewerFragment()
//
//                fragment.arguments = Bundle().apply {
//                    putString("tag", parentTag)
//                    putBoolean("isLeft", isLeft!!)
//                    putBoolean("isFirst", isFirst)
//                    putInt("TST_UNQ_KY_VAL", docItem.TST_UNQ_KY_VAL)
//                    putString("atctCtfy", docItem.ATCT_CFY)
//                    putString("title", docItem.PRCDOC_NM)
//                    putStringArrayList(
//                        "fileNames",
//                        procedureFileList
//                    )
//                    putStringArrayList(
//                        "formFiles",
//                        formFiles.map { it.substringAfterLast("/") }
//                            .toMutableList() as ArrayList<String>
//                    )
//                    putString("PRSTS_CFY", docItem.PRSTS_CFY)
//                    putString("PRCDOC_NO", docItem.PRCDOC_NO)
//                    putString("DOC_TYP", docItem.DOC_TYP)
//                    putString("DOC_PART_NO", docItem.DOC_PART_NO)
//                    putString("ATCT_NM", docItem.ATCT_NM)
//                }
//
//                (activity as? MasterActivity)?.replaceFragment(
//                    isLeft!!,
//                    fragment,
//                    parentTag ?: ""
//                )
//            }
        }
    }

    override fun reload() {
        vm.loadList(frmUnqKyVal!!)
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
}