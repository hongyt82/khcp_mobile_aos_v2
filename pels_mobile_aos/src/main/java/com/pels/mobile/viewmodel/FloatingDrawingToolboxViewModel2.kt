package com.pels.mobile.viewmodel

import android.graphics.Color
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import com.daon.pdf_frame.data.DRAW_MODE

class FloatingDrawingToolboxViewModel2: ViewModel() {
    val drawMode = MutableLiveData(DRAW_MODE.pen)
    val penColor = MutableLiveData(Color.BLACK)
    val penThickness = MutableLiveData(2)

    val isPenMode: LiveData<Boolean> = drawMode.map { it == DRAW_MODE.pen }
    val isHighlighterMode: LiveData<Boolean> = drawMode.map { it == DRAW_MODE.highlighter }
    val isEraserMode: LiveData<Boolean> = drawMode.map { it == DRAW_MODE.eraser }
    val seekbarMin: LiveData<Int> = drawMode.map { if (it == DRAW_MODE.pen) 2 else 1 }
    val seekbarMax: LiveData<Int> = drawMode.map { if (it == DRAW_MODE.pen) 11 else 10 }

    val dismissDialog = MutableLiveData(false)

    private val _showSelectDrawmode = MutableLiveData<Boolean>(false)
    val showSelectDrawmode: LiveData<Boolean> = _showSelectDrawmode

    private val _showSelectThickness = MutableLiveData<Boolean>(false)
    val showSelectThickness: LiveData<Boolean> = _showSelectThickness

    private val _showSelectColor = MutableLiveData<Boolean>(false)
    val showSelectColor: LiveData<Boolean> = _showSelectColor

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

    fun onClickedSelectDrawMode(){
        val show = showSelectDrawmode.value ?: false
        _showSelectDrawmode.postValue(!show)
        _showSelectColor.postValue(false)
        _showSelectThickness.postValue(false)
    }

    fun onClickedSelectColor(){
        val show = _showSelectColor.value ?: false
        _showSelectDrawmode.postValue(false)
        _showSelectColor.postValue(!show)
        _showSelectThickness.postValue(false)
    }

    fun onClickedSelectThickness(){
        val show = _showSelectThickness.value ?: false
        _showSelectDrawmode.postValue(false)
        _showSelectColor.postValue(false)
        _showSelectThickness.postValue(!show)
    }

    fun closeAllSubLayout(){
        _showSelectDrawmode.postValue(false)
        _showSelectColor.postValue(false)
        _showSelectThickness.postValue(false)
    }
}