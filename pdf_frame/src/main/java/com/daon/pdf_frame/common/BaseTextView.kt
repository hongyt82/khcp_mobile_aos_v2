package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import android.util.Size
import android.util.TypedValue
import androidx.appcompat.widget.AppCompatTextView
import com.daon.pdf_frame.interface_class.ChangeTextSizeFromPageSize
import kotlin.math.max

open class BaseTextView  @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr), ChangeTextSizeFromPageSize {
    override val basePageHeight: Float = 690f
    override var baseTextSize: Float = 11f

    var minTexSize: Float = 8f

    init {
        includeFontPadding = false
        setLineSpacing(0f, 1.0f)

        //isSingleLine = true // multiline 아닌 경우
        //maxLines = 1
    }

    override fun chageTextSize(pageHeightPx: Double) {
        val scale = pageHeightPx / basePageHeight
        val textSize = max(minTexSize, (baseTextSize * scale).toFloat())
        setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
    }
}