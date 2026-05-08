package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import com.daon.pdf_frame.R
import com.daon.pdf_frame.interface_class.OverlayControl

class DO_Textbox  @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : BaseTextView(context, attrs, defStyleAttr), OverlayControl{
    override lateinit var controlId: String
    override var isReadOnly: Boolean = false

    var ctrlType : DO_TEXTBOX_TYPE = DO_TEXTBOX_TYPE.nomal
        set(value) {
            field = value
            isSingleLine = value != DO_TEXTBOX_TYPE.multiline
            maxLines = if (value == DO_TEXTBOX_TYPE.multiline) Int.MAX_VALUE else 1

            inputType = if (value == DO_TEXTBOX_TYPE.number) {
                android.text.InputType.TYPE_CLASS_NUMBER
            } else {
                android.text.InputType.TYPE_CLASS_TEXT
            }
        }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    override fun getValue(): String = text.toString()

    override fun setValue(value: String) {
        text = value
    }

    override fun reset() {
        text = ""
    }


}

enum class DO_TEXTBOX_TYPE {
    nomal,
    number,
    unsing,
    multiline,
    username,
    verifier
}

