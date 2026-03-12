package com.procedure.mobile.fragment.tab_list_form

import android.content.Context
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.transition.TransitionManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.MutableLiveData
import com.google.android.material.chip.Chip
import com.procedure.mobile.R
import com.procedure.mobile.adapter.CheckFormTypeListItemAdapter
import com.procedure.mobile.data.CheckFormTypeItem
import com.procedure.mobile.databinding.FragmentListCheckFormTypeBinding
import com.procedure.mobile.dialog.ColorPickerDialogFragment
import com.procedure.mobile.interface_class.OnReloadInterface
import com.procedure.mobile.interface_class.SizableGridView
import com.procedure.mobile.network.repository.CheckFormTypeRepository
import com.procedure.mobile.showMessageDialog


class ListCheckFormTypeFragment : Fragment(), OnReloadInterface, SizableGridView {
    override var pendingColumns: Int? = null
    override var eventOpenDocument:MutableLiveData<Unit>? = null

    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var selectedType: SharedPreferences

    private var parentTag: String? = null
    private var isExpanded = true

    private lateinit var binding: FragmentListCheckFormTypeBinding
    var eventSelectedCheckFormType : MutableLiveData<CheckFormTypeItem>? = null

    // ViewModel
    private val viewModel: ListCheckFormTypeViewModel by viewModels {
        ListCheckFormTypeViewModelFactory(requireActivity().application, CheckFormTypeRepository())
    }

    companion object {
        fun newInstance(tag: String): ListCheckFormTypeFragment {
            val fragment = ListCheckFormTypeFragment()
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        parentTag = arguments?.getString("tag")

        sharedPreferences = requireContext().getSharedPreferences("ChipPreferences", Context.MODE_PRIVATE)
        selectedType = requireContext().getSharedPreferences("SelectedType", Context.MODE_PRIVATE)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        binding = FragmentListCheckFormTypeBinding.inflate(layoutInflater, container, false)
        binding.vm = viewModel
        binding.lifecycleOwner = viewLifecycleOwner

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        pendingColumns?.let {
            applyGridColumns(it)
        }

        binding.toggleButton.setOnClickListener {
            TransitionManager.beginDelayedTransition(binding.formTypeChipGroup.parent as ViewGroup)
            if (isExpanded) {
                binding.formTypeChipGroup.visibility = View.GONE
                binding.toggleButton.setImageResource(R.drawable.baseline_keyboard_arrow_down_24)
            } else {
                binding.formTypeChipGroup.visibility = View.VISIBLE
                binding.toggleButton.setImageResource(R.drawable.baseline_keyboard_arrow_up_24)
            }
            isExpanded = !isExpanded
        }

        // ViewModel 관찰
        observeViewModel()

        //TabStatusManager.printAllElements()
        viewModel.loadItems()
    }

    override fun reload() {
        viewModel.loadItems()
    }

    private fun observeViewModel() {
        viewModel.docNoList.observe(viewLifecycleOwner) { docNos ->
            // ChipGroup 초기화 후 동적 생성
            setupChips(docNos)
        }

        // 기본 items -> 필터링된 리스트는 filterByChips() 에서 처리
        viewModel.items.observe(viewLifecycleOwner) {
            applyAdapterWithCurrentChips()
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                // 간단 알림
                showMessageDialog(requireActivity(), "오류", msg)
            }
        }
    }

    private fun setupChips(docNoList: List<String>) {
        binding.formTypeChipGroup.removeAllViews()
        binding.formTypeChipGroup.visibility = View.VISIBLE

        for (docNo in docNoList) {
            val chip = Chip(requireContext())
            chip.text = docNo
            chip.isCheckable = true
            chip.isCloseIconVisible = true
            chip.closeIcon = requireContext().getDrawable(R.drawable.baseline_color_lens_24)
            chip.setEnsureMinTouchTargetSize(false)

            val defaultColor = ContextCompat.getColor(requireContext(), R.color.item_background)
            val storedColor = sharedPreferences.getInt(docNo, defaultColor)
            chip.chipBackgroundColor = ColorStateList.valueOf(storedColor)

            chip.chipStrokeColor = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.item_border))
            chip.chipStrokeWidth = 1f

            if (isColorDark(storedColor)) chip.setTextColor(Color.WHITE) else chip.setTextColor(Color.BLACK)

            val savedChips = sharedPreferences.getString("Chips", "")?.split(",")?.toMutableList()
            if (!savedChips.isNullOrEmpty() && savedChips.contains(docNo)) {
                chip.isChecked = true
            }

            binding.formTypeChipGroup.addView(chip)

            chip.setOnCloseIconClickListener {
                showColorPickerDialog(chip, docNo)
            }

            chip.setOnClickListener {
                val editor = sharedPreferences.edit()
                val chips = sharedPreferences.getString("Chips", "")?.split(",")?.toMutableList() ?: mutableListOf()

                if (chip.isChecked) {
                    if (!chips.contains(docNo)) chips.add(docNo)
                } else {
                    chips.remove(docNo)
                }
                editor.putString("Chips", chips.joinToString(","))
                editor.apply()

                applyAdapterWithCurrentChips()
            }
        }
        applyAdapterWithCurrentChips()
    }

    private fun applyAdapterWithCurrentChips() {
        val checkedDocNos = binding.formTypeChipGroup.checkedChipIds.map { id -> binding.formTypeChipGroup.findViewById<Chip>(id).text.toString() }
        // viewModel.getFilteredItems -> LiveData; 여기선 간단하게 필터링해서 어댑터로 전달
        val baseItems = viewModel.items.value ?: emptyList()
        val filtered = if (checkedDocNos.isEmpty()) baseItems else baseItems.filter { checkedDocNos.contains(it.PRCDOC_NO) }

        val adapter = CheckFormTypeListItemAdapter(requireContext(), filtered, sharedPreferences)
        binding.gridView.adapter = adapter
        binding.gridView.setOnItemClickListener { _, _, position, _ ->
            val item = filtered[position]
            eventSelectedCheckFormType?.postValue(item)
            //val fragment = ListCheckFragment.newInstance(isLeft!!, parentTag ?: "", item.FRM_UNQ_KY_VAL.toString(), item)

            //eventChangeSubFragment.postValue(fragment)
        }

        binding.noData.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun isColorDark(color: Int): Boolean {
        val darkness = 1 - (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255
        return darkness >= 0.5
    }

    private fun showColorPickerDialog(chip: Chip, docNo: String) {
        val dialog = ColorPickerDialogFragment { selectedColor ->
            val editor = sharedPreferences.edit()

            if (selectedColor == null) {
                editor.remove(docNo)
                editor.apply()

                val defaultColor = ContextCompat.getColor(requireContext(), R.color.item_background)
                chip.chipBackgroundColor = ColorStateList.valueOf(defaultColor)
                chip.setTextColor(Color.BLACK)
                applyAdapterWithCurrentChips()
                return@ColorPickerDialogFragment
            }

            editor.putInt(docNo, selectedColor)
            editor.apply()

            chip.chipBackgroundColor = ColorStateList.valueOf(selectedColor)
            if (isColorDark(selectedColor)) chip.setTextColor(Color.WHITE) else chip.setTextColor(Color.BLACK)
            applyAdapterWithCurrentChips()
        }
        dialog.show(childFragmentManager, "colorPicker")
    }
}