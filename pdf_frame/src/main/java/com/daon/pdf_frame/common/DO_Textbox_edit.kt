package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import androidx.appcompat.widget.AppCompatEditText
import com.daon.pdf_frame.interface_class.ChangeTextSizeFromPageSize
import com.daon.pdf_frame.interface_class.OverlayControl
import kotlin.math.max

class DO_Textbox_edit @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatEditText(context, attrs), ChangeTextSizeFromPageSize, OverlayControl{

    override val basePageHeight: Float = 690f
    override val baseTextSize: Float = 11f
    var minTexSize: Float = 8f

    override lateinit var controlId: String
    override var isReadOnly: Boolean = false

    fun bind(controlId: String) {
        this.controlId = controlId
        includeFontPadding = false
        setLineSpacing(0f, 1.0f)
    }

    override fun changeTextSize(pageHeightPx: Double) {
        val scale = pageHeightPx / basePageHeight
        val textSize = max(minTexSize, (baseTextSize * scale).toFloat())
        setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
    }

    override fun getValue(): String = text.toString()

    override fun setValue(value: String) {
        setText(value)
    }

    override fun reset() {
        setText("")
    }
}