package com.pels.mobile.views

import android.content.Context
import android.graphics.Paint
import android.util.AttributeSet
import android.util.TypedValue
import androidx.appcompat.widget.AppCompatTextView
import com.pels.mobile.utils.config.PelsAppLog
import com.pels.mobile.utils.config.PelsLogTags

/**
 * 부모 레이아웃이 할당한 영역(boundary) 안에서 텍스트가 잘리지 않고 전부 보이도록
 * 글자 크기를 한 번 조정하는 TextView.
 *
 * - 레이아웃이 배치될 때 할당된 너비·높이 기준으로 한 번만 글자 크기를 계산하고,
 *   이후 화면이 다시 그려지거나 라이프사이클로 인해 수치가 바뀌지 않음.
 * - 폰/태블릿 등 가용 너비에 맞춰 단말별로 쾌적하게 표시.
 */
class PelsBoundaryFitTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typeface
    }

    /** 마지막으로 적용한 너비. 이 값이 바뀔 때만 글자 크기 재계산 */
    private var lastFittedWidth: Int = -1

    private val minTextSizeSp: Float = 10f

    /** XML에서 지정한 초기 글자 크기(sp). 이 값을 넘지 않음 */
    private var maxTextSizeSp: Float = 24f

    init {
        maxLines = 1
        maxTextSizeSp = textSize / resources.displayMetrics.scaledDensity
    }

    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) {
        super.onSizeChanged(w, h, oldW, oldH)
        if (w <= 0) {
            PelsAppLog.d(PelsLogTags.BOUNDARY_FIT_TEXT_VIEW, "onSizeChanged: skip (w=$w)")
            return
        }
        if (w == lastFittedWidth) {
            PelsAppLog.d(PelsLogTags.BOUNDARY_FIT_TEXT_VIEW, "onSizeChanged: skip (unchanged w=$w)")
            return
        }
        PelsAppLog.d(PelsLogTags.BOUNDARY_FIT_TEXT_VIEW, "onSizeChanged: fit w=$w h=$h (oldW=$oldW oldH=$oldH)")
        lastFittedWidth = w
        fitTextInBoundary(w, h)
    }

    override fun onTextChanged(
        text: CharSequence?,
        start: Int,
        lengthBefore: Int,
        lengthAfter: Int
    ) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter)
        lastFittedWidth = -1
        if (width > 0) {
            PelsAppLog.d(PelsLogTags.BOUNDARY_FIT_TEXT_VIEW, "onTextChanged: refit width=$width height=$height len=$lengthAfter")
            lastFittedWidth = width
            fitTextInBoundary(width, height)
        } else {
            PelsAppLog.d(PelsLogTags.BOUNDARY_FIT_TEXT_VIEW, "onTextChanged: defer (width=$width)")
        }
    }

    /**
     * 할당된 [availableWidth], [availableHeight] 안에 현재 텍스트가 들어가도록
     * 글자 크기를 한 번만 계산해 적용한다.
     */
    private fun fitTextInBoundary(availableWidth: Int, availableHeight: Int) {
        val text = text?.toString() ?: run {
            PelsAppLog.d(PelsLogTags.BOUNDARY_FIT_TEXT_VIEW, "fitTextInBoundary: skip (text=null)")
            return
        }
        if (text.isEmpty()) {
            PelsAppLog.d(PelsLogTags.BOUNDARY_FIT_TEXT_VIEW, "fitTextInBoundary: skip (text empty)")
            return
        }

        val paddedWidth = availableWidth - paddingLeft - paddingRight
        val paddedHeight = availableHeight - paddingTop - paddingBottom
        if (paddedWidth <= 0 || paddedHeight <= 0) {
            PelsAppLog.d(PelsLogTags.BOUNDARY_FIT_TEXT_VIEW, "fitTextInBoundary: skip (paddedWidth=$paddedWidth paddedHeight=$paddedHeight)")
            return
        }

        var lowSp = minTextSizeSp
        var highSp = maxTextSizeSp

        paint.typeface = typeface
        var bestSp = lowSp

        while (lowSp <= highSp) {
            val midSp = (lowSp + highSp) / 2f
            val px = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, midSp, resources.displayMetrics)
            paint.textSize = px
            val w = paint.measureText(text)
            val fm = paint.fontMetrics
            val textHeight = fm.descent - fm.ascent
            if (w <= paddedWidth && textHeight <= paddedHeight) {
                bestSp = midSp
                lowSp = midSp + 0.5f
            } else {
                highSp = midSp - 0.5f
            }
        }

        setTextSize(TypedValue.COMPLEX_UNIT_SP, bestSp)
        val snippet = if (text.length > 20) "${text.take(20)}…" else text
        PelsAppLog.d(PelsLogTags.BOUNDARY_FIT_TEXT_VIEW, "fitTextInBoundary: applied textSizeSp=${"%.1f".format(bestSp)} paddedW=$paddedWidth text=\"$snippet\"")
    }
}
