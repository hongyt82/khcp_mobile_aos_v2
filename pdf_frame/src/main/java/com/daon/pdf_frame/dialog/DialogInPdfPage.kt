package com.daon.pdf_frame.dialog

import android.content.Context
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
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
import com.daon.pdf_frame.data.ConstraintsInPage
import com.daon.pdf_frame.data.ControllInfo
import com.daon.pdf_frame.data.DOControlType
import com.daon.pdf_frame.data.DialogInComponent
import com.daon.pdf_frame.data.PageTpl
import com.daon.pdf_frame.interface_class.DialogDataProvider
import kotlin.math.min

class DialogInPdfPage(
    private val context: Context,
    private val pageTemplate: PageTpl,
    private val pageConstraints: ConstraintsInPage,
    private val provider: DialogDataProvider,
    private val closeListener: () -> Unit
) : DialogFragment() {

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

        tvSpinnerTitle = view.findViewById(R.id.tvSpinnerTitle)
        spinner = view.findViewById(R.id.spinner)
        spinnerView = view.findViewById(R.id.spinnerView)
        scrollView = view.findViewById(R.id.scrollView)
        containerView = view.findViewById(R.id.containerView)

        parserSpinner()

        view.findViewById<ImageButton>(R.id.btnClose).setOnClickListener {
            dismiss()
            closeListener.invoke()
        }

        val dialogs = provider.getDialogs()

        if (provider.showSpinner() && dialogs.size > 1) {
            setupSpinner(dialogs)
        } else {
            spinnerView.visibility = View.GONE
            parserDialogInfo(dialogs.first())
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

    private fun setupSpinner(dialogs: List<DialogInComponent>) {
        val titles = dialogs.mapNotNull { it.title }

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
                    parserDialogInfo(dialogs[position])
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }


    private fun parserSpinner():Boolean{
        val dialogs = pageConstraints.dialoges ?: return false
        if (dialogs.isEmpty()) return false

        spinnerItems.clear()
        for (dialogInfo in dialogs) {
            if (dialogInfo.title.isNullOrEmpty()) continue
            spinnerItems.add(dialogInfo.title)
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
                for (dialogInfo in dialogs) {
                    if (dialogInfo.title.isNullOrEmpty()) continue
                    if(dialogInfo.title == item) {
                        parserDialogInfo(dialogInfo)
                        break
                    }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        return true
    }

    private fun parserDialogInfo(dialogInfo: DialogInComponent) {
        val isColumnOver = isAnyColumnOverTwoThird(dialogInfo)
        containerView.removeAllViews()

        Log.d("GROUP", "isColumnOver = ${isColumnOver}")

        for (columnInfo in dialogInfo.columnes) {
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




    private fun addComponentInColumnView(controlInfo: ControllInfo, parentsView: ViewGroup) {
            when (DOControlType.from(controlInfo.type)) {
                DOControlType.BUTTON_OX -> addButtonOXTNInControlView(controlInfo, parentsView,
                    OXButtonType.OX)
                DOControlType.BUTTON_OXN -> addButtonOXTNInControlView(controlInfo, parentsView, OXButtonType.OXN)
                DOControlType.BUTTON_OXT -> addButtonOXTNInControlView(controlInfo, parentsView, OXButtonType.OXT)
                DOControlType.BUTTON_OXTN -> addButtonOXTNInControlView(controlInfo, parentsView, OXButtonType.OXTN)
                DOControlType.RADIO -> addRadioInControlView(controlInfo, parentsView)
                DOControlType.TEXTBOX -> addTextBoxInControlView(controlInfo, parentsView, DO_TEXTBOX_TYPE.nomal)
                DOControlType.TEXTBOX_NUM -> addTextBoxInControlView(controlInfo, parentsView, DO_TEXTBOX_TYPE.number)
                DOControlType.TEXTBOX_UNUSING -> addTextBoxInControlView(controlInfo, parentsView, DO_TEXTBOX_TYPE.unsing)
                DOControlType.TEXTBOX_NAME -> addTextBoxInControlView(controlInfo, parentsView, DO_TEXTBOX_TYPE.username)
                DOControlType.TEXTBOX_VERIFIER -> addTextBoxInControlView(controlInfo, parentsView, DO_TEXTBOX_TYPE.verifier)
                DOControlType.CHECKBOX -> addCheckBoxInControlView(controlInfo, parentsView)
                DOControlType.CIRCLESLASH -> addCircleslashInControlView(controlInfo, parentsView)
                else -> {}
            }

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
    }

    private fun addTextBoxInControlView(controlInfo: ControllInfo, parentsView: ViewGroup, textboxType:DO_TEXTBOX_TYPE) {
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
            if (textboxType == DO_TEXTBOX_TYPE.number) {
                inputType = EditorInfo.TYPE_CLASS_NUMBER
            }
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
    }

    private fun addCheckBoxInControlView(controlInfo: ControllInfo, parentsView: ViewGroup) {
        val checkbox = DO_Checkbox(context).apply{
            tag = controlInfo
            setCheckedDrawable(ContextCompat.getDrawable(context, R.drawable.checkbox_checked))
            setUncheckedDrawable(ContextCompat.getDrawable(context, R.drawable.checkbox_unchecked))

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

            width = 30
            height = 30
        }
        parentsView.addView(checkbox)

        checkbox.setOnClickListener {
            if (checkbox.isChecked) {
                controlInfo.value = "y"
                //val listComponent = findRadio(ControllInfo(controlInfo.id, null, controlInfo.value, null, null, null))
//                            listComponent.forEach { subcp ->
//                                if (subcp.id != controlInfo.id){
//                                    subcp.value = "n"
//
//                                    parentsView.children.forEach { view ->
//                                        if (view is DO_Checkbox) {
//                                            val cp = view.tag as Component
//                                            if (cp.id == subcp.id) {
//                                                view.isChecked = false
//                                            }
//                                        }
//                                    }
//                                }
//                            }

            } else {
                controlInfo.value = "n"
            }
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

                val params = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    weight = 1f
                }
                params.marginStart = 10.dp.value.toInt()
                layoutParams = params

                setOnClickListener {
                    layout.children.forEach { view ->
                        if (view is ButtonInDialogGroup) {
                            if (view != this) view.isSelected = false
                        }
                    }
                }
            }
            layout.addView(btn)
        }

        parentsView.addView(layout)
    }

//    private fun findRadio(controlInfo: ControllInfo):List<Component> {
//        val ctrlInfos: MutableList<ControllInfo> = mutableListOf()
//        ctrlInfos.add(controlInfo)
//
//        //라디오 버튼인지 판단
//        pageConstraints.components.forEach { component ->
//            if (component.id == controlInfo.id) {
//                component.groupby?.forEach { group ->
//                    ctrlInfos.add(group)
//                }
//            }else{
//                var isGroup = false
//                component.groupby?.forEach { group ->
//                    if (controlInfo.id == group.id) isGroup =true
//                }
//                if (isGroup) {
//                    if (component.id!=null)
//                        ctrlInfos.add(ControllInfo(component.id))
//                    component.groupby?.forEach { group ->
//                        ctrlInfos.add(group)
//                    }
//                }
//            }
//        }
//
//        // 컨트롤러 추가
//        val listComponent: MutableList<Component> = mutableListOf()
//        pageTemplate.components.forEach { component ->
//            ctrlInfos.forEach { ci ->
//                if (component.id == ci.id) {
//                    listComponent.add(component)
//                }
//            }
//        }
//
//        return listComponent
//    }


    private fun isAnyColumnOverTwoThird(dialogInfo: DialogInComponent): Boolean {

        val screenWidth = Resources.getSystem().displayMetrics.widthPixels
        val threshold = (screenWidth * 2) / 3   // 화면의 2/3

        // TextView 기본 텍스트 크기 = 16sp 기준
        val paint = TextPaint().apply {
            textSize = 16f * Resources.getSystem().displayMetrics.scaledDensity
        }

        for (columnInfo in dialogInfo.columnes) {

            val title = columnInfo.title ?: ""
            val textWidth = paint.measureText(title)

            if (textWidth >= threshold) {
                return true    // 조건 충족 즉시 true
            }
        }

        return false // 전체 검색 후 조건 만족 없음
    }
}