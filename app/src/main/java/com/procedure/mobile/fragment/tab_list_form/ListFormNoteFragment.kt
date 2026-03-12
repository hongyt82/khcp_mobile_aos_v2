package com.procedure.mobile.fragment.tab_list_form

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridView
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.MutableLiveData
import com.procedure.mobile.data.FormNoteItem
import com.procedure.mobile.adapter.FormNoteListItemAdapter
import com.procedure.mobile.interface_class.OnReloadInterface
import com.procedure.mobile.activity.ListFormNoteNewActivity
import com.procedure.mobile.databinding.FragmentListFormNoteBinding
import com.procedure.mobile.fragment.NoteViewerFragment
import com.procedure.mobile.interface_class.MasterButtonListener
import com.procedure.mobile.interface_class.SizableGridView
import com.procedure.mobile.network.baseUrl
import com.procedure.mobile.network.repository.FormNoteRepository
import com.procedure.mobile.showMessageDialog

class ListFormNoteFragment : Fragment(),
    OnReloadInterface, SizableGridView, MasterButtonListener {
    override var eventOpenDocument:MutableLiveData<Unit>? = null
    override var pendingColumns: Int? = null

    private lateinit var binding: FragmentListFormNoteBinding
    private val viewModel: ListFormNoteViewModel by viewModels {
        ListFormNoteViewModelFactory(FormNoteRepository())
    }

    private var items: List<FormNoteItem> = emptyList()

    lateinit var parentTag: String

    private lateinit var activityResultLauncher: ActivityResultLauncher<Intent>

    companion object {
        fun newInstance(tag: String): ListFormNoteFragment {
            val fragment = ListFormNoteFragment()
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

    override fun reload() {
        viewModel.loadItems()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        activityResultLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result: ActivityResult ->
            if (result.resultCode == Activity.RESULT_OK) {
                // 기존 코드 그대로 유지
                val data = result.data ?: return@registerForActivityResult

                val fragment = NoteViewerFragment()
                fragment.arguments = Bundle().apply {
                    putInt("TST_UNQ_KY_VAL", data.getIntExtra("TST_UNQ_KY_VAL", -1))
                    putString("title", "")
                    putStringArrayList("fileNames", data.getStringArrayListExtra("fileNames"))
                    putInt("originFileSize", data.getIntExtra("originFileSize", -1))
                    putInt("UNQ_KY_VAL", -99)
                    putString("PDF", data.getStringExtra("PDF"))
                }
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        binding = FragmentListFormNoteBinding.inflate(inflater, container, false)
        binding.vm = viewModel
        binding.lifecycleOwner = viewLifecycleOwner

        parentTag = arguments?.getString("tag") ?: ""

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        pendingColumns?.let {
            applyGridColumns(it)
        }

        setupObservers()

        viewModel.loadItems()
    }

    private fun setupObservers() {
        viewModel.items.observe(viewLifecycleOwner) { list ->
            items = list

            if (items.isEmpty()) {
                binding.noData.visibility = View.VISIBLE
                binding.gridView.visibility = View.GONE
            } else {
                binding.noData.visibility = View.GONE
                binding.gridView.visibility = View.VISIBLE

                val adapter = FormNoteListItemAdapter(requireContext(), items)
                binding.gridView.adapter = adapter

                setupGridItemClick(binding.gridView)
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { msg ->
            msg?.let {
                showMessageDialog(requireActivity(), "오류", it)
            }
        }
    }

    private fun setupGridItemClick(gridView: GridView) {
        gridView.setOnItemClickListener { _, _, position, _ ->
            val item = items[position]

            var fileNames = listOfNotNull(
                item.OZD_FNAME1,
                item.PDF_FNAME1
            ).filter { it.isNotEmpty() }
                .map { it.replace(".ozr", ".ozd") }
                .map { baseUrl + "upload/" + it }

            val fragment = NoteViewerFragment()
            fragment.arguments = Bundle().apply {
                putInt("TST_UNQ_KY_VAL", item.FRM_UNQ_KY_VAL)
                putString("title", item.TITL_NM)
                putStringArrayList("fileNames", ArrayList(fileNames))
                putInt("originFileSize", -1)
                putInt("UNQ_KY_VAL", item.UNQ_KY_VAL)
                putString("PDF", item.PDF_FNAME1)
            }

            eventOpenDocument?.postValue(Unit)
        }
    }

    override fun onNewNoteHandler(isLeft: Boolean) {
        //if (isLeft != this.isLeft) return
        val intent = Intent(requireContext(), ListFormNoteNewActivity::class.java)
        activityResultLauncher.launch(intent)
    }
}