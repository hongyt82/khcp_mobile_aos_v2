package com.pels.mobile.views

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.daon.pdf_frame.data.LOG_NETWORK_STATUS
import com.daon.pdf_frame.data.NETWORK_STATUS
import com.daon.pdf_frame.data.USER_PERMISSION
import com.pels.mobile.R
import com.pels.mobile.databinding.ViewMenubarBinding
import com.pels.mobile.viewmodel.MenuBarViewModel


class MenuBarView  @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    private val binding = ViewMenubarBinding.inflate(LayoutInflater.from(context), this, true)
    lateinit var viewModel: MenuBarViewModel

    private var popupWindow: PopupWindow? = null

    var listenerGotoPage:((Int)->Unit)? = null

    fun bindViewModel(owner: ViewModelStoreOwner, lifecycleOwner: LifecycleOwner) {
        viewModel = ViewModelProvider(owner)[MenuBarViewModel::class.java]
        viewModel.context = context
        binding.viewModel = viewModel
        binding.lifecycleOwner = lifecycleOwner
        initControllers(lifecycleOwner)
    }

    fun initControllers(lifecycleOwner: LifecycleOwner){
        binding.ivNetworkStatus.visibility = GONE
        binding.pageNaigate.listenerGotoPage = { pageNo ->
            listenerGotoPage?.invoke(pageNo)
        }

        viewModel.networkSyncMode.observe(lifecycleOwner){ show ->
            binding.layoutNetworkSyncMode.visibility = if (show) VISIBLE else GONE
        }

        viewModel.sendQueueStatusResId.observe(lifecycleOwner){ resId ->
            binding.ivSendQueueStatus.setImageResource(resId)
        }

        viewModel.eventDrawingMode.observe(lifecycleOwner) { drawingMode ->
            binding.btnDrawingMode.visibility = if (drawingMode) GONE else VISIBLE
            binding.btnNoDrawingMode.visibility = if (drawingMode) VISIBLE else GONE
        }
    }

    fun setDrawingModeBtn(drawingMode: Boolean){
        binding.btnDrawingMode.visibility = if (drawingMode) GONE else VISIBLE
        binding.btnNoDrawingMode.visibility = if (drawingMode) VISIBLE else GONE
    }


    fun setNetworkStatus(status: NETWORK_STATUS){
        when (status) {
            NETWORK_STATUS.connected -> {
                //viewModel.networkStatusResId.value = 0
                binding.ivNetworkStatus.visibility = GONE
                binding.ivSendQueueStatus.visibility = VISIBLE
            }
            NETWORK_STATUS.disconnected -> {
                binding.ivNetworkStatus.visibility = VISIBLE
                binding.ivSendQueueStatus.visibility = GONE
                //viewModel.networkStatusResId.value = R.drawable.ic_disconnect
            }
        }
    }

    fun setLogNetWorkStatus(status: LOG_NETWORK_STATUS){
        when (status) {
            LOG_NETWORK_STATUS.complated -> {
                viewModel.sendQueueStatusResId.value = R.drawable.ic_send_complated
            }
            LOG_NETWORK_STATUS.sending -> {
                viewModel.sendQueueStatusResId.value = R.drawable.ic_sending
            }
            LOG_NETWORK_STATUS.faileSend -> {
                viewModel.sendQueueStatusResId.value = R.drawable.ic_notsend
            }
        }
    }

    fun setPageTotalCount(totalCount:Int){
        binding.pageNaigate.setPageTotalCount(totalCount)
    }

    fun setCurrentPageNumber(pageNum: Int){
        binding.pageNaigate.setCurrentPageNumber(pageNum)
    }

    fun showPageNaigateButton(visiable: Boolean) {
        if (visiable) {
            binding.pageNaigate.visibility = VISIBLE
        } else {
            binding.pageNaigate.visibility = GONE
        }
    }

    fun setBadgeSyncMamber(count:Int){
        binding.tvMemberBadge.visibility = if (count>0) VISIBLE else GONE
        binding.tvMemberBadge.text = "${count}"
    }

    fun showNetworkSyncMode(show:Boolean){
        viewModel.networkSyncMode.postValue(show)
    }

    fun getNetworkSyncMode(): Boolean{
        return viewModel.networkSyncMode.value == true
    }

    fun showMemberPopup(userList: List<String>) {
        val anchor = binding.btnSyncMember

        // 이미 열려있으면 닫기
        if (popupWindow?.isShowing == true) {
            popupWindow?.dismiss()
            return
        }

        val view = LayoutInflater.from(context)
            .inflate(R.layout.view_sync_member_popup, null)

        val layoutUserList = view.findViewById<LinearLayout>(R.id.layoutUserList)

        userList.forEach { name ->
            val tv = TextView(context).apply {
                text = name
                textSize = 13f
                setPadding(0, 6, 0, 6)
            }
            layoutUserList.addView(tv)
        }

        popupWindow = PopupWindow(
            view,
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT,
            true // focusable
        ).apply {
            isOutsideTouchable = true
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

        popupWindow?.showAsDropDown(anchor, -150, 10)
    }

    fun isSyncScroll(): Boolean {
        return binding.cbSyncScroll.isChecked
    }

    fun setEnableMenuToolTop(emtt: ENABLE_MENU_TOOL_TOP){
        viewModel.enableMenuToolTop = emtt

        binding.ivSendQueueStatus.visibility = if (emtt.STATUS_STROKE_UPLOAD) VISIBLE else GONE
        binding.layoutNetworkSyncMode.visibility = if (emtt.NETWORK_SYNC_MODE) VISIBLE else GONE
    }

    fun settingUserPermission(userPermission: USER_PERMISSION, isReadOnly: Boolean){
        val emtt = viewModel.enableMenuToolTop ?: return

        binding.ivSendQueueStatus.visibility = if (emtt.STATUS_STROKE_UPLOAD && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.layoutNetworkSyncMode.visibility = if (!isReadOnly && emtt.NETWORK_SYNC_MODE) VISIBLE else GONE
        binding.btnEditPage.visibility = if(!isReadOnly && emtt.TOOL_EDIT_PAGE && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.layoutDrawMode.visibility = if(!isReadOnly && emtt.TOOL_DRAWING && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
    }
}