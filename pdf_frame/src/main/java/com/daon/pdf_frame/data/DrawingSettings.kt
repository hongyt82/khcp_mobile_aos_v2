package com.daon.pdf_frame.data

import android.graphics.Color
import androidx.lifecycle.MutableLiveData

class DrawingSettings {
    val enableDrawing = MutableLiveData<Boolean>(false)
    val drawingMode = MutableLiveData<DRAW_MODE>(DRAW_MODE.pen)
    val color = MutableLiveData<Int>(Color.BLACK)
    val thickness = MutableLiveData<Float>(5f)
}