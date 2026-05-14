package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.view.ViewCompat
import com.daon.pdf_frame.interface_class.ChangeTextSizeFromPageSize
import kotlin.math.max

open class BaseTextView  @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr), ChangeTextSizeFromPageSize {
    override val basePageHeight: Float = 690f
    override var baseTextSize: Float = 10f

    var minTextSize: Float = 5f

    init {
        includeFontPadding = false
        setLineSpacing(0f, 1.0f)

        ViewCompat.setBackgroundTintList(this, null)
        ViewCompat.setBackgroundTintMode(this, null)
    }

    override fun changeTextSize(pageHeightPx: Double) {
        val scale = pageHeightPx / basePageHeight
        val textSize = max(minTextSize, (baseTextSize * scale).toFloat())
        setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
    }


}