package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import com.daon.pdf_frame.R
import com.daon.pdf_frame.interface_class.OverlayControl


class ButtonInDialogGroup(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.checkboxStyle
) : AppCompatButton(context, attrs, defStyleAttr), OverlayControl {
    override lateinit var controlId: String
    override var isReadOnly: Boolean = false

    var ctrlValue:String = ""

    init {
        gravity = Gravity.CENTER
        setBackgroundResource(R.drawable.dialog_group_button_bg)
        setTextColor(
            ContextCompat.getColorStateList(
                context,
                R.color.dialog_group_button_textcolor
            )
        )
    }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    override fun performClick(): Boolean {
        isSelected = !isSelected
        refreshDrawableState()
        return super.performClick()
    }

    override fun getValue(): String = ctrlValue

    override fun setValue(value: String) {
        this.ctrlValue = value
    }

    override fun reset() {
        ctrlValue = ""
    }
}

