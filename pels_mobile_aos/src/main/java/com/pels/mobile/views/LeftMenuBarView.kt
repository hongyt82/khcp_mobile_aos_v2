package com.pels.mobile.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.daon.pdf_frame.data.USER_PERMISSION
import com.pels.mobile.databinding.ViewMenubarLeftBinding

class LeftMenuBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs){
    private val binding = ViewMenubarLeftBinding.inflate(LayoutInflater.from(context), this, true)

    var listenerCloseDocument: (() -> Unit)? = null
    var listenerSave: (() -> Unit)? = null
    var listenerCamplain: (() -> Unit)? = null
    var listenerComplete: (() -> Unit)? = null

    var listenerMangExecutor: (() -> Unit)? = null

    var listenerCloseMenu: (() -> Unit)? = null

    private var enableMenuToolTop: ENABLE_MENU_TOOL_TOP? = null


    init {
        initCtrl()
    }

    private fun initCtrl(){
        binding.btnClosePage.setOnClickListener { listenerCloseDocument?.invoke() }
        binding.btnSave.setOnClickListener { listenerSave?.invoke() }
        binding.btnCamplain.setOnClickListener { listenerCamplain?.invoke() }
        binding.btnComplete.setOnClickListener { listenerComplete?.invoke() }
        binding.btnMageExecutor.setOnClickListener { listenerMangExecutor?.invoke() }
        binding.layoutAllBackground.setOnClickListener { listenerCloseMenu?.invoke() }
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
    fun settingUserPermission(userPermission: USER_PERMISSION, isReadOnly: Boolean){
        val emtt = this.enableMenuToolTop
        if (emtt == null) return
        binding.btnEcap.visibility = if (!isReadOnly && emtt.MENU_E_CAP && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.btnAddIssue.visibility = if (!isReadOnly &&emtt.MENU_ADD_ISUE && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.btnAddBest.visibility = if (!isReadOnly &&emtt.MENU_ADD_BEST && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.btnCamplain.visibility = if (!isReadOnly &&emtt.MENU_CAMPLAIN && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.btnComplete.visibility = if (!isReadOnly &&emtt.MENU_COMPLETE && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.btnSave.visibility = if (!isReadOnly && emtt.MENU_SAVE && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.btnClosePage.visibility = if (emtt.MENU_CLOSE_PAGE) VISIBLE else GONE
        binding.layoutEtcDocList.visibility = if (emtt.MENU_ETC_DOC_LIST) VISIBLE else GONE
        binding.btnMageExecutor.visibility = if(!isReadOnly && emtt.MENU_MAGE_EXECUTOR && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
    }

    fun setUserId(userNum:String){
        binding.tvUserNumber.text = userNum
    }

    fun setUserName(userName:String){
        binding.tvUserName.text = userName
    }
}