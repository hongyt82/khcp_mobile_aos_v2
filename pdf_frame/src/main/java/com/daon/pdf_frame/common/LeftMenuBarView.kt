package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import com.daon.pdf_frame.databinding.ViewMenubarLeftBinding

class LeftMenuBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs){
    private val binding = ViewMenubarLeftBinding.inflate(LayoutInflater.from(context), this, true)

    var listenerClosePage: (() -> Unit)? = null
    var listenerSave: (() -> Unit)? = null
    var listenerCamplain: (() -> Unit)? = null
    var listenerComplete: (() -> Unit)? = null


    init {
        initCtrl()
    }

    private fun initCtrl(){
        binding.btnClosePage.setOnClickListener { listenerClosePage?.invoke() }
        binding.btnSave.setOnClickListener { listenerSave?.invoke() }
        binding.btnCamplain.setOnClickListener { listenerCamplain?.invoke() }
        binding.btnComplete.setOnClickListener { listenerComplete?.invoke() }
    }
}