package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import com.daon.pdf_frame.R
import com.daon.pdf_frame.dialog.DateTimePickerDialog
import com.daon.pdf_frame.interface_class.ChangeTextSizeFromPageSize
import com.daon.pdf_frame.interface_class.OverlayControl
import java.text.SimpleDateFormat
import java.util.Locale

class DO_Calendar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), OverlayControl, ChangeTextSizeFromPageSize {
    override val basePageHeight: Float = 690f
    override var baseTextSize: Float = 10f

    override lateinit var controlId: String
    private var _isReadOnly: Boolean = false
    override var isReadOnly: Boolean
        set(value) {
            _isReadOnly = value
            if (_isReadOnly){
                textView.isEnabled = true
                setBackgroundResource(R.drawable.boder_component_readonly)
            }else{
                textView.isEnabled = isEnabled
                if (isEnabled) setBackgroundResource(R.drawable.boder_component_nomal)
                else setBackgroundResource(R.drawable.boder_component_disable)
            }
        }
        get() {
            return _isReadOnly
        }

    private val textView = BaseTextView(context)

    var format: String = "yyyy.MM.dd HH:mm"
        set(value) {
            field = value
            textView.hint = formatToHint(value)
        }
    private val hasDate: Boolean
        get() = format.contains("y") || format.contains("M") || format.contains("d")

    private val hasTime: Boolean
        get() = format.contains("H") || format.contains("h") || format.contains("m")

    var listenerChangeCalendarValue: ((String) -> Unit)? = null

    init {
        textView.layoutParams = LayoutParams (
            LayoutParams.MATCH_PARENT, // width(px)
            LayoutParams.MATCH_PARENT  // height(px)
        )
        addView(textView)

        textView.setHintTextColor(Color.LTGRAY)

        isClickable = true

        setBackgroundResource(R.drawable.boder_component_nomal)
        textView.gravity = Gravity.CENTER

        textView.hint = formatToHint(format)

        setOnClickListener {
            if (isReadOnly) return@setOnClickListener
            showPicker()
        }
    }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    private fun showPicker() {
        val mode = when {
            hasDate && hasTime -> DateTimePickerDialog.Mode.DATE_TIME
            hasDate -> DateTimePickerDialog.Mode.DATE
            hasTime -> DateTimePickerDialog.Mode.TIME
            else -> return
        }

        DateTimePickerDialog(
            context,
            mode = mode
        ) { calendar ->
            val sdf = SimpleDateFormat(format, Locale.getDefault())
            textView.text = sdf.format(calendar.time)
            listenerChangeCalendarValue?.invoke(textView.text.toString())
        }.show()
    }

    private fun formatToHint(format: String): String =
        format.map {
            when (it) {
                'y', 'M', 'd', 'H', 'h', 'm', 's' , 'S' -> '0'
                else -> it
            }
        }.joinToString("")

    override fun getValue(): String = textView.text.toString()

    override fun setValue(value: String) {
        textView.text = value
    }

    override fun reset() {
        textView.text = ""
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        textView.isEnabled = enabled
        if (!isReadOnly) {
            if (enabled){
                setBackgroundResource(R.drawable.boder_component_nomal)
            }else{
                setBackgroundResource(R.drawable.boder_component_disable)
            }
        }
    }

    override fun changeTextSize(pageHeightPx: Double){
        textView.changeTextSize(pageHeightPx)
    }
}