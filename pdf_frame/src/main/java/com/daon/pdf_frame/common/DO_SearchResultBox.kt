package com.daon.pdf_frame.common

import android.content.Context;
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet;
import android.view.View
import com.daon.pdf_frame.interface_class.OverlayControl

import kotlin.jvm.JvmOverloads;

class DO_SearchResultBox @JvmOverloads constructor(
        context:Context,
        attrs:AttributeSet? = null,
        defStyle: Int = 0
) : View(context, attrs, defStyle) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#80FF0000")  // 투명 빨간 (50% 투명)
        style = Paint.Style.STROKE
        strokeWidth = 4f //* resources.displayMetrics.density   // 2dp~4dp 선
    }

    init {
        //setBackgroundResource(R.drawable.pdf_search_highlight_bg)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val y = height - paint.strokeWidth / 2f - 10f*height/30   // 가장 아래선에 맞춰 그리기
        canvas.drawLine(
            0f,
            y,
            width.toFloat(),
            y,
            paint
        )
    }
}
