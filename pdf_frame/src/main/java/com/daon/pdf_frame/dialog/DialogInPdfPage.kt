package com.daon.pdf_frame.dialog

import android.content.Context
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextPaint
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.fragment.app.DialogFragment
import com.daon.pdf_frame.R
import com.daon.pdf_frame.common.ButtonInDialogGroup
import com.daon.pdf_frame.common.DO_Checkbox
import com.daon.pdf_frame.common.DO_CircleSlash
import com.daon.pdf_frame.common.DO_OXUnifiedControl
import com.daon.pdf_frame.common.DO_TEXTBOX_TYPE
import com.daon.pdf_frame.common.OXButtonType
import com.daon.pdf_frame.common.OXUIType
import com.daon.pdf_frame.common.RadioGroup
import com.daon.pdf_frame.common.RadioGroupInfo
import com.daon.pdf_frame.data.Component
import com.daon.pdf_frame.data.ConstraintsInPage
import com.daon.pdf_frame.data.ControllInfo
import com.daon.pdf_frame.data.DOControlType
import com.daon.pdf_frame.data.DialogInComponent
import com.daon.pdf_frame.data.DialogTab
import com.daon.pdf_frame.data.PageTpl
import com.daon.pdf_frame.data.nowKorea
import com.daon.pdf_frame.interface_class.DialogDataProvider
import kotlin.math.min

class DialogInPdfPage(
    private val context: Context,
    private val pageTemplate: PageTpl,
    private val listRadioGroup: List<RadioGroupInfo>,
    private val dialogInfo: DialogInComponent,
    private val closeListener: () -> Unit
) : DialogFragment() {

    private lateinit var tvDialogTitle: TextView
    private lateinit var tvSpinnerTitle: TextView
    private lateinit var spinner: Spinner
    private lateinit var scrollView: ScrollView
    private lateinit var containerView: LinearLayout
    private lateinit var spinnerView: LinearLayout

    private val spinnerItems = mutableListOf<String>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.dialog_group_pdf_page, container, false)

        tvDialogTitle = view.findViewById(R.id.tvDialogTitle)
        tvSpinnerTitle = view.findViewById(R.id.tvSpinnerTitle)
        spinner = view.findViewById(R.id.spinner)
        spinnerView = view.findViewById(R.id.spinnerView)
        scrollView = view.findViewById(R.id.scrollView)
        containerView = view.findViewById(R.id.containerView)

        tvDialogTitle.setText(dialogInfo.title ?: "")

        parserSpinner()

        view.findViewById<ImageButton>(R.id.btnClose).setOnClickListener {
            dismiss()
            closeListener.invoke()
        }

        if (dialogInfo.tabs.size > 1) {
            setupSpinner(dialogInfo.tabs)
        } else {
            spinnerView.visibility = View.GONE
            parserTabInfo(dialogInfo.tabs.first())
        }

        return view
    }

    override fun onStart() {
        super.onStart()

        dialog?.window?.setLayout(
            (min(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels) * 0.9).toInt(), // width
            ViewGroup.LayoutParams.WRAP_CONTENT                  // height
        )
    }

    private fun setupSpinner(tabs: List<DialogTab>) {
        val titles = tabs.mapNotNull { it.title }

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            titles
        )

        spinner.adapter = adapter
        spinnerView.visibility = View.VISIBLE

        spinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    parserTabInfo(tabs[position])
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }


    private fun parserSpinner():Boolean{
        val tabs = dialogInfo.tabs
        if (tabs.isEmpty()) return false

        spinnerItems.clear()
        for (tab in tabs) {
            if (tab.title.isNullOrEmpty()) continue
            spinnerItems.add(tab.title)
        }
        if (spinnerItems.isEmpty()) return false
        val adapter = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_item,
            spinnerItems
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinnerView.visibility = View.VISIBLE

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val item = spinnerItems[position]
                for (tab in tabs) {
                    if (tab.title.isNullOrEmpty()) continue
                    if(tab.title == item) {
                        parserTabInfo(tab)
                        break
                    }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        return true
    }

    private fun parserTabInfo(tab: DialogTab) {
        val isColumnOver = isAnyColumnOverTwoThird(tab)
        containerView.removeAllViews()

        Log.d("GROUP", "isColumnOver = ${isColumnOver}")

        for (columnInfo in tab.columnes) {
            Log.d("GROUP", "columnInfo.title ${columnInfo.title}")

            val columnView = LinearLayout(context)
            columnView.orientation = LinearLayout.HORIZONTAL
            if(isColumnOver) columnView.orientation = LinearLayout.VERTICAL
            var params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            columnView.setPadding(20, 20, 20, 20)
            columnView.layoutParams = params

            val titleView = TextView(context).apply{
                text = columnInfo.title
                includeFontPadding = false
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                setLineSpacing(0f, 1.0f)
                if (!isColumnOver) {
                    val params = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    params.gravity = Gravity.CENTER_VERTICAL
                    layoutParams = params
                }
            }

            columnView.addView(titleView)

            val controlsView = LinearLayout(context)
            controlsView.orientation = LinearLayout.HORIZONTAL
            params = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
            }
            controlsView.layoutParams = params

            columnView.addView(controlsView)

            for (controlInfo in columnInfo.controls) {
                //val listComponent = findRadio(controlInfo)
                //Log.d("GROUP", "listComponent size= ${listComponent.size}")
                val divider = View(context).apply {
                    layoutParams =  LinearLayout.LayoutParams(
                        20,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(Color.TRANSPARENT)
                }
                controlsView.addView(divider)
                addComponentInColumnView(controlInfo, controlsView)
            }

            containerView.addView(columnView)
        }
    }

    private fun setValueInfCtrolInfo(controlInfo: ControllInfo){
        if (DOControlType.from(controlInfo.type) == DOControlType.RADIO){
            controlInfo.value = "-1"
            for(rg in listRadioGroup){
                if (rg.controlId == controlInfo.id){
                    for((index, rcsId) in  rg.listCheckboxes.withIndex()){
                        for (rci in pageTemplate.components) {
                            if (rci.id == rcsId) {
                                if (rci.value == "y") {
                                    controlInfo.value = index.toString()
                                }
                                break
                            }
                        }
                    }
                }
            }
        }else {
            for (rci in pageTemplate.components) {
                if (rci.id == controlInfo.id) {
                    controlInfo.value = rci.value
                    break
                }
            }
        }
    }


    private fun addComponentInColumnView(controlInfo: ControllInfo, parentsView: ViewGroup) {
            setValueInfCtrolInfo(controlInfo)
            when (DOControlType.from(controlInfo.type)) {
                DOControlType.BUTTON_OX -> addButtonOXTNInControlView(controlInfo, parentsView,
                    OXButtonType.OX)
                DOControlType.BUTTON_OXN -> addButtonOXTNInControlView(controlInfo, parentsView, OXButtonType.OXN)
                DOControlType.BUTTON_OXT -> addButtonOXTNInControlView(controlInfo, parentsView, OXButtonType.OXT)
                DOControlType.BUTTON_OXTN -> addButtonOXTNInControlView(controlInfo, parentsView, OXButtonType.OXTN)
                DOControlType.RADIO -> addRadioInControlView(controlInfo, parentsView)
                DOControlType.TEXTBOX -> addTextBoxInControlView(controlInfo, parentsView)
                DOControlType.TEXTBOX_NUM -> addTextBoxInControlView(controlInfo, parentsView, InputType.TYPE_CLASS_NUMBER or
                        InputType.TYPE_NUMBER_FLAG_DECIMAL or
                        InputType.TYPE_NUMBER_FLAG_SIGNED)
                DOControlType.TEXTBOX_ML,
                DOControlType.TEXTBOX_MULTILINE -> addTextBoxInControlView(controlInfo, parentsView, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
                DOControlType.TEXTBOX_UNUSING -> addTextBoxInControlView(controlInfo, parentsView, InputType.TYPE_CLASS_TEXT, DO_TEXTBOX_TYPE.unusing)
                DOControlType.TEXTBOX_NAME -> addTextBoxInControlView(controlInfo, parentsView, InputType.TYPE_CLASS_TEXT,DO_TEXTBOX_TYPE.username)
                DOControlType.TEXTBOX_VERIFIER -> addTextBoxInControlView(controlInfo, parentsView, InputType.TYPE_CLASS_TEXT,DO_TEXTBOX_TYPE.verifier)
                DOControlType.CHECKBOX -> addCheckBoxInControlView(controlInfo, parentsView)
                DOControlType.CIRCLESLASH -> addCircleslashInControlView(controlInfo, parentsView)
                else -> {}
            }

    }

    private fun findComponet(controlId: String): Component?{
        for(component in pageTemplate.components) {
            if (component.id == controlId) {
                return component
            }
        }

        return null
    }

    private fun addButtonOXTNInControlView(controlInfo: ControllInfo, parentsView: ViewGroup, ctrlType: OXButtonType) {
        val ctrl = DO_OXUnifiedControl(context).apply{
            bind(controlInfo.id, ctrlType, OXUIType.BUTTON_GROUP)
            val params = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
            }
            layoutParams = params
        }

        parentsView.addView(ctrl)

        ctrl.setOnValueChangeListener { id, value ->
            val component = findComponet(id) ?: return@setOnValueChangeListener
            component.value = value
            component.input_time = nowKorea()
        }
    }

    private fun addTextBoxInControlView(controlInfo: ControllInfo, parentsView: ViewGroup, inputType:Int = InputType.TYPE_CLASS_TEXT, textboxType:DO_TEXTBOX_TYPE = DO_TEXTBOX_TYPE.nomal) {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            val params = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
            }
            layoutParams = params
        }

        val textView = EditText(context).apply{
            tag = controlInfo
            setText(controlInfo.value)
            includeFontPadding = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setLineSpacing(0f, 1.0f)
            //width = (component.width * height/component.height).toInt()
            val params = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
            }
            layoutParams = params
        }
        textView.inputType = inputType
        layout.addView(textView)

        controlInfo.unit?.let {
            val tvUnit = TextView(context).apply {
                text = it
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                setLineSpacing(0f, 1.0f)
            }
            layout.addView(tvUnit)
        }

        parentsView.addView(layout)

        textView.addTextChangedListener(object : android.text.TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {
            }

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                // 입력 중 실시간
            }

            override fun afterTextChanged(s: Editable?) {
                // 입력 완료 후
                controlInfo.value = s.toString()
                val component = findComponet(controlInfo.id) ?: return
                component.value = controlInfo.value
                component.input_time = nowKorea()
            }
        })
    }

    private fun addCheckBoxInControlView(controlInfo: ControllInfo, parentsView: ViewGroup) {
        val checkbox = DO_Checkbox(context).apply{
            tag = controlInfo
            //setCheckedDrawable(ContextCompat.getDrawable(context, R.drawable.checkbox_checked))
            //setUncheckedDrawable(ContextCompat.getDrawable(context, R.drawable.checkbox_unchecked))

            when(controlInfo.value )
            {
                "y" -> isChecked = true
                else -> isChecked = false
            }

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(10, 0, 0, 0)
            layoutParams = params

            //width = 30
            //height = 30
        }
        parentsView.addView(checkbox)

        checkbox.setOnClickListener {
            if (checkbox.isChecked) {
                controlInfo.value = "y"
            } else {
                controlInfo.value = "n"
            }

            val component = findComponet(controlInfo.id) ?: return@setOnClickListener
            component.value = controlInfo.value
            component.input_time = nowKorea()
        }
    }

    private fun addCircleslashInControlView(controlInfo: ControllInfo, parentsView: ViewGroup) {
        val circleslash = DO_CircleSlash(context).apply {
            tag = controlInfo
            when(controlInfo.value) {
                "c" -> state = DO_CircleSlash.State.Cirecle
                "cs" -> state = DO_CircleSlash.State.CircleSliash
                "na" -> state = DO_CircleSlash.State.NA
                else -> state = DO_CircleSlash.State.None
            }
        }
        parentsView.addView(circleslash)
        circleslash.stateChangeListener = { state ->
            val component = findComponet(controlInfo.id)
            controlInfo.value = when(state) {
                DO_CircleSlash.State.Cirecle -> "c"
                DO_CircleSlash.State.CircleSliash -> "cs"
                DO_CircleSlash.State.NA -> "na"
                else -> ""
            }
            component?.value = controlInfo.value
            component?.input_time = nowKorea()
        }
    }

    private fun addRadioInControlView(controlInfo: ControllInfo, parentsView: ViewGroup) {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            val params = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
            }
            layoutParams = params
        }

        controlInfo.options?.forEach { option ->
            val btn = ButtonInDialogGroup(context).apply {
                bind(controlInfo.id)
                ctrlValue = option.value
                text = option.label

                isSelected = (option.value == controlInfo.value)

                val params = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    weight = 1f
                }
                params.marginStart = 10.dp.value.toInt()
                layoutParams = params

                setOnClickListener {
                    if (isSelected) {
                        controlInfo.value = ctrlValue
                    } else {
                        controlInfo.value = "-1"
                    }

                    layout.children.forEach { view ->
                        if (view is ButtonInDialogGroup) {
                            if (view != this) {
                                view.isSelected = false
                            }
                        }
                    }

                    for(rg in listRadioGroup){
                        if(rg.controlId == controlInfo.id){
                            for ((index, id) in rg.listCheckboxes.withIndex()) {
                                val component = findComponet(id)
                                component?.value = if(controlInfo.value == index.toString()) "y" else "n"
                                component?.input_time = nowKorea()
                            }
                            break
                        }
                    }
                }
            }
            layout.addView(btn)
        }

        parentsView.addView(layout)
    }

    private fun isAnyColumnOverTwoThird(tab: DialogTab): Boolean {

        val screenWidth = Resources.getSystem().displayMetrics.widthPixels
        val threshold = (screenWidth * 2) / 3   // 화면의 2/3

        // TextView 기본 텍스트 크기 = 16sp 기준
        val paint = TextPaint().apply {
            textSize = 16f * Resources.getSystem().displayMetrics.scaledDensity
        }

        for (columnInfo in tab.columnes) {

            val title = columnInfo.title ?: ""
            val textWidth = paint.measureText(title)

            if (textWidth >= threshold) {
                return true    // 조건 충족 즉시 true
            }
        }

        return false // 전체 검색 후 조건 만족 없음
    }
}