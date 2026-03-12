package com.procedure.mobile.fragment.tab_list_form

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.GridView
import android.widget.ListAdapter
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.procedure.mobile.interface_class.OnReloadInterface
import com.procedure.mobile.R
import com.procedure.mobile.adapter.BoardListItemAdapter
import com.procedure.mobile.data.BoardListItem
import com.procedure.mobile.data.DocItem
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.databinding.FragmentDashboardBinding
import com.procedure.mobile.interface_class.SizableGridView
import com.procedure.mobile.showMessageDialog

class DashboardFragment : Fragment(), OnReloadInterface, SizableGridView {
    override var pendingColumns: Int? = null
    override var eventOpenDocument:MutableLiveData<Unit>? = null

    private lateinit var binding : FragmentDashboardBinding
    private lateinit var viewModel: DashboardViewModel

    private var items = listOf<DocItem>()
    private var boardItems = listOf<BoardListItem>()
    private var parentTag: String? = null

    companion object {
        fun newInstance(tag: String): DashboardFragment {
            val fragment = DashboardFragment()
            val args = Bundle()
            args.putString("tag", tag)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        parentTag = arguments?.getString("tag")

        viewModel = ViewModelProvider(this).get(DashboardViewModel::class.java)

        binding = FragmentDashboardBinding.inflate(inflater, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        observeViewModel()

        viewModel.loadNotices()
        viewModel.loadImprovements()
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }

    private fun observeViewModel() {

        viewModel.noticeList.observe(viewLifecycleOwner) {
            binding.listNotice.apply {
                layoutManager = LinearLayoutManager(context)
                adapter = BoardListItemAdapter(it) { item ->
                    showBoardDetailDialog("공지사항", item)
                }
            }
            binding.noNotice.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.improvementList.observe(viewLifecycleOwner) {
            binding.listImprovement.apply {
                layoutManager = LinearLayoutManager(context)
                adapter = BoardListItemAdapter(it) { item ->
                    showImprovementDetail(item)
                }
            }
            binding.noImprovement.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
        }

        // 추가 버튼 클릭
        viewModel.eventAddImprovement.observe(viewLifecycleOwner) {
            showAddImprovementDialog()
        }

        // 오류 메시지
        viewModel.errorMessage.observe(viewLifecycleOwner) {
            showMessageDialog(requireActivity(), "오류", it)
        }

        viewModel.eventSignManager.observe(viewLifecycleOwner) {
//            val fragment = SignViewerFragment.newInstance(isLeft!!, parentTag ?: "")

//            (activity as? MasterActivity)?.replaceFragment(
//                isLeft!!,
//                fragment,
//                parentTag ?: ""
//            )
        }
    }

    override fun setGridViewColumns(columns: Int) {}

    fun updateGridViewHeight(gridView: GridView, columns: Int) {
        val listAdapter: ListAdapter = gridView.adapter ?: return
        var totalHeight = 0
        val items = listAdapter.count
        val rows = (items + columns - 1) / columns

        for (i in 0 until rows) {
            val listItem: View = listAdapter.getView(i * columns, null, gridView)
            listItem.measure(
                View.MeasureSpec.makeMeasureSpec(gridView.width, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.UNSPECIFIED
            )
            totalHeight += listItem.measuredHeight
        }

        val verticalSpacing = gridView.verticalSpacing
        totalHeight += verticalSpacing * (rows - 1)

        totalHeight += gridView.paddingTop + gridView.paddingBottom

        val params: ViewGroup.LayoutParams = gridView.layoutParams
        params.height = totalHeight
        gridView.layoutParams = params
        gridView.requestLayout()
    }

    override fun reload() {
        viewModel.loadNotices()
        viewModel.loadImprovements()
    }

    fun showBoardDetailDialog(title:String, item: BoardListItem){
        val dialogView =
            LayoutInflater.from(context).inflate(R.layout.dialog_improvement_view, null)

        val tvTitle = dialogView.findViewById<TextView>(R.id.tvTitle)
        val tvContent = dialogView.findViewById<TextView>(R.id.tvContent)

        tvTitle.text = item.BLBR_TITL_NM
        tvContent.text = item.BLBR_CTT

        val builder = AlertDialog.Builder(context)
        builder.setView(dialogView)
            .setTitle(title)
            .setPositiveButton("닫기") { dialog, _ ->
                dialog.dismiss()
            }

        val alertDialog = builder.create()
        alertDialog.show()
    }

    private fun showImprovementDetail(item: BoardListItem){
        val dialogView =
            LayoutInflater.from(context).inflate(R.layout.dialog_improvement_view, null)

        val tvTitle = dialogView.findViewById<TextView>(R.id.tvTitle)
        val tvContent = dialogView.findViewById<TextView>(R.id.tvContent)

        tvTitle.text = item.BLBR_TITL_NM
        tvContent.text = item.BLBR_CTT

        val builder = AlertDialog.Builder(context)
        builder.setView(dialogView)
            .setTitle("고장신고 및 개선의견")
            .setPositiveButton("닫기") { dialog, _ ->
                dialog.dismiss()
            }

        if (item.FIRST_INPPR_ID == UserInfo.USER_ID) {
            builder.setNeutralButton("편집") { dialog, _ ->
                dialog.dismiss()
                modifyBoard(item)
            }
        }

        val alertDialog = builder.create()
        alertDialog.show()
    }

    private fun showAddImprovementDialog(){
        val dialogView =
            LayoutInflater.from(context).inflate(R.layout.dialog_improvement_add, null)

        val builder = AlertDialog.Builder(context)
        builder.setView(dialogView)
            .setTitle("고장신고 및 개선의견")
            .setPositiveButton("등록") { dialog, _ ->
                val etTitle = dialogView.findViewById<EditText>(R.id.etTitle)
                val etContent = dialogView.findViewById<EditText>(R.id.etContent)

                val title = etTitle.text.toString()
                val content = etContent.text.toString()

                viewModel.addImprovement(title, content)
            }
            .setNegativeButton("취소") { dialog, _ ->
                dialog.cancel()
            }

        val alertDialog = builder.create()
        alertDialog.show()
    }

    private fun modifyBoard(item: BoardListItem) {
        val dialogView =
            LayoutInflater.from(context).inflate(R.layout.dialog_improvement_add, null)

        val etTitle = dialogView.findViewById<TextView>(R.id.etTitle)
        val etContent = dialogView.findViewById<TextView>(R.id.etContent)

        etTitle.text = item.BLBR_TITL_NM
        etContent.text = item.BLBR_CTT

        val builder = AlertDialog.Builder(context)
        builder.setView(dialogView)
            .setTitle("고장신고 및 개선의견 (편집)")
            .setPositiveButton("저장") { dialog, _ ->
                dialog.dismiss()

                val title = etTitle.text.toString()
                val content = etContent.text.toString()

                viewModel.updateImprovement(item.FIRST_INPPR_ID ,title, content)
            }
            .setNegativeButton("닫기") { dialog, _ ->
                dialog.cancel()
            }

        val alertDialog = builder.create()
        alertDialog.show()
    }
}