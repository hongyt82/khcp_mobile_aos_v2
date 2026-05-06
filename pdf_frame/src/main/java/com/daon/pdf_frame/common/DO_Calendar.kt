package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import com.daon.pdf_frame.R
import com.daon.pdf_frame.dialog.DateTimePickerDialog
import com.daon.pdf_frame.interface_class.OverlayControl
import java.text.SimpleDateFormat
import java.util.Locale

class DO_Calendar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : BaseTextView(context, attrs, defStyleAttr), OverlayControl {
    override lateinit var controlId: String
    override var isReadOnly: Boolean = false

    var format: String = "yyyy.MM.dd HH:mm"
        set(value) {
            field = value
            hint = formatToHint(value)
        }

    private val hasDate: Boolean
        get() = format.contains("y") || format.contains("M") || format.contains("d")

    private val hasTime: Boolean
        get() = format.contains("H") || format.contains("h") || format.contains("m")

    var listenerChangeCalendarValue: ((String) -> Unit)? = null

    init {
        isClickable = true

        setBackgroundResource(R.drawable.border_textview)
        gravity = Gravity.CENTER

        hint = formatToHint(format)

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
            text = sdf.format(calendar.time)
            listenerChangeCalendarValue?.invoke(text.toString())
        }.show()
    }

    private fun formatToHint(format: String): String =
        format.map {
            when (it) {
                'y', 'M', 'd', 'H', 'h', 'm', 's' , 'S' -> '0'
                else -> it
            }
        }.joinToString("")

    override fun getValue(): String = text.toString()

    override fun setValue(value: String) {
        text = value
    }

    override fun reset() {
        text = ""
    }
}