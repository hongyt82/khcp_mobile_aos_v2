package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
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

    private var enableMenuToolTop: ENABLE_MENU_TOOL_TOP? = null


    init {
        initCtrl()
    }

    private fun initCtrl(){
        binding.btnClosePage.setOnClickListener { listenerClosePage?.invoke() }
        binding.btnSave.setOnClickListener { listenerSave?.invoke() }
        binding.btnCamplain.setOnClickListener { listenerCamplain?.invoke() }
        binding.btnComplete.setOnClickListener { listenerComplete?.invoke() }
    }

    fun setEnableMenuToolTop(emtt: ENABLE_MENU_TOOL_TOP){
        this.enableMenuToolTop = emtt
        binding.btnEcap.visibility = if (emtt.MENU_E_CAP) VISIBLE else GONE
        binding.btnAddIssue.visibility = if (emtt.MENU_ADD_ISUE) VISIBLE else GONE
        binding.btnAddBest.visibility = if (emtt.MENU_ADD_BEST) VISIBLE else GONE
        binding.btnCamplain.visibility = if (emtt.MENU_CAMPLAIN) VISIBLE else GONE
        binding.btnComplete.visibility = if (emtt.MENU_COMPLETE) VISIBLE else GONE
        binding.btnSave.visibility = if (emtt.MENU_SAVE) VISIBLE else GONE
        binding.btnClosePage.visibility = if (emtt.MENU_CLOSE_PAGE) VISIBLE else GONE
        binding.layoutEtcDocList.visibility = if (emtt.MENU_ETC_DOC_LIST) VISIBLE else GONE
    }

    fun setUserNum(userNum:String){
        binding.tvUserNumber.text = userNum
    }

    fun setUserName(userName:String){
        binding.tvUserName.text = userName
    }
}