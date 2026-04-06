package com.pels.mobile.viewmodel

import android.graphics.Color
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import com.daon.pdf_frame.data.DRAW_MODE


class FloatingDrawingToolboxViewModel : ViewModel() {
    val isExpanded = MutableLiveData(true)
    val drawMode = MutableLiveData(DRAW_MODE.pen)
    val penColor = MutableLiveData(Color.BLACK)
    val penThickness = MutableLiveData(3)

    val showColorThicknessPanel: LiveData<Boolean> = drawMode.map {
        it == DRAW_MODE.pen || it == DRAW_MODE.highlighter
    }

    val isPenMode: LiveData<Boolean> = drawMode.map { it == DRAW_MODE.pen }
    val isHighlighterMode: LiveData<Boolean> = drawMode.map { it == DRAW_MODE.highlighter }
    val isEraserMode: LiveData<Boolean> = drawMode.map { it == DRAW_MODE.eraser }
    val seekbarMin: LiveData<Int> = drawMode.map { 3 }
    val seekbarMax: LiveData<Int> = drawMode.map { if (it == DRAW_MODE.pen) 60 else 30 }

    val dismissDialog = MutableLiveData(false)


    fun toggleExpand() {
        isExpanded.value = !(isExpanded.value ?: false)
    }

    fun selectMode(smode: String) {
        when{
            smode.equals("pen",true) -> drawMode.value = DRAW_MODE.pen
            smode.equals("highlighter",true) -> drawMode.value = DRAW_MODE.highlighter
            smode.equals("eraser",true) -> drawMode.value = DRAW_MODE.eraser
        }
    }

    fun onColorSelected(color: Int) {
        penColor.value = color
    }

    fun onClickedCose(){
        dismissDialog.postValue(true)
    }
}