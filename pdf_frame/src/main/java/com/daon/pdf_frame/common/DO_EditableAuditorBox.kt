package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ShapeDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.daon.pdf_frame.R
import com.daon.pdf_frame.data.AUDITOR_INFO
import com.daon.pdf_frame.data.SATISFACTION_TYPE
import com.daon.pdf_frame.data.WPHP_TYPE
import com.daon.pdf_frame.data.nowKorea
import com.daon.pdf_frame.databinding.ViewAuditorBoxBinding
import com.daon.pdf_frame.dialog.AuditorBoxDialog
import com.daon.pdf_frame.interface_class.ChangeTextSizeFromPageSize
import com.daon.pdf_frame.interface_class.OverlayControl
import com.google.gson.Gson

class DO_EditableAuditorBox  @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : EditableContainerView(context, attrs), OverlayControl, ChangeTextSizeFromPageSize {
    override lateinit var controlId: String
    override var isReadOnly: Boolean = false
    override val basePageHeight = 690f
    override val baseTextSize = 8f

    private lateinit var binding:ViewAuditorBoxBinding

    private var valueInfo: AUDITOR_INFO = AUDITOR_INFO()

    var listenerChangeValues:((AUDITOR_INFO)-> Unit)? = null

    override var editMode: Boolean
        get() = super.editMode
        set(value) {
            super.editMode = value
        }

    init {
        binding = ViewAuditorBoxBinding.inflate(
            LayoutInflater.from(context),
            this,
            true   // ⭐ 중요: attachToParent = true
        )

        initControllers()

        setOnClickListener {
            showInpuDialog()
        }
    }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    override fun getValue(): String{
        return Gson().toJson(valueInfo)
    }

    override fun setValue(value: String) {
        try {
            val ai = Gson().fromJson(value, AUDITOR_INFO::class.java)
            valueInfo.set(ai)
            setCtrlWithValue()
        }catch (e: Exception){
            Log.e("test", "[error] DO_EditableAuditorBox -> ${e.message}")
        }

    }

    override fun reset() {
        //value = ""
    }

    private fun initControllers(){
        editableChangeSize = false

        binding.tvName.baseTextSize = baseTextSize
        binding.tvWPHP.baseTextSize = baseTextSize
        binding.tvConformance.baseTextSize = baseTextSize
        binding.tvDateTime.baseTextSize = baseTextSize
        binding.titleName.baseTextSize = baseTextSize
        binding.titleConformance.baseTextSize = baseTextSize
        binding.titleDateTime.baseTextSize = baseTextSize

        binding.tvDateTime.text = nowKorea(" yyyy.MM.dd ")
    }

    override fun changeTextSize(pageHeightPx: Double) {
        binding.tvName.changeTextSize(pageHeightPx)
        binding.tvWPHP.changeTextSize(pageHeightPx)
        binding.tvConformance.changeTextSize(pageHeightPx)
        binding.tvDateTime.changeTextSize(pageHeightPx)
        binding.titleName.changeTextSize(pageHeightPx)
        binding.titleConformance.changeTextSize(pageHeightPx)
        binding.titleDateTime.changeTextSize(pageHeightPx)

        setTableLayoutDividerSize(pageHeightPx)

        requestLayout()
    }

    private fun setTableLayoutDividerSize(pageHeightPx: Double){
        val basePageHeight = 690f
        val baseDividerSize = 1f

        val dividerSize = baseDividerSize * pageHeightPx / basePageHeight

        val shape = ShapeDrawable()
        shape.paint.color = ContextCompat.getColor(context, R.color.daon_red)
        shape.intrinsicWidth = dividerSize.toInt()
        shape.intrinsicHeight = dividerSize.toInt()

        binding.tableLayout.dividerDrawable = shape
        binding.tableRow1.dividerDrawable = shape
        binding.tableRow2.dividerDrawable = shape
        binding.tableRow3.dividerDrawable = shape
    }

    private fun showInpuDialog(){
        if (isReadOnly) return
        val dialog = AuditorBoxDialog(context, valueInfo) { auditorInfo ->
            valueInfo.set(auditorInfo)
            setCtrlWithValue()
            listenerChangeValues?.invoke(valueInfo)
        }
        dialog.show((context as AppCompatActivity).supportFragmentManager, "AuditorBoxDialog")
    }

    private fun setCtrlWithValue(){
        binding.tvWPHP.text = setWPHPtext()
        binding.tvName.text = valueInfo.name
        binding.tvDateTime.text = valueInfo.date
        binding.tvConformance.text = when (valueInfo.satisfaction) {
            SATISFACTION_TYPE.Satisfaction.value -> "만족"
            SATISFACTION_TYPE.Dissatisfaction.value -> "불만족"
            else -> ""
        }
    }

    private fun setWPHPtext(): SpannableString {
        val text = " WP/HP "
        val spannable = SpannableString(text)
        when(valueInfo.wphp){
            WPHP_TYPE.WP.value -> {
                spannable.setSpan(ForegroundColorSpan(Color.RED), 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                spannable.setSpan(ForegroundColorSpan(Color.LTGRAY), 3, text.length-1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            WPHP_TYPE.HP.value -> {
                spannable.setSpan(ForegroundColorSpan(Color.LTGRAY), 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                spannable.setSpan(ForegroundColorSpan(Color.RED), 5, text.length-1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
                else -> spannable.setSpan(ForegroundColorSpan(Color.RED), 0, text.length-1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return spannable
    }
}