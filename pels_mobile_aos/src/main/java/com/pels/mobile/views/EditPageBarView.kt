package com.pels.mobile.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.pels.mobile.databinding.ViewEditPageBarBinding
import com.pels.mobile.viewmodel.EditPageBarViewModel

class EditPageBarView   @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    private val binding = ViewEditPageBarBinding.inflate(LayoutInflater.from(context), this, true)
    lateinit var viewModel: EditPageBarViewModel

    fun bindViewModel(owner: ViewModelStoreOwner, lifecycleOwner: LifecycleOwner) {
        viewModel = ViewModelProvider(owner)[EditPageBarViewModel::class.java]
        binding.viewModel = viewModel
        binding.lifecycleOwner = lifecycleOwner
        //initControllers(lifecycleOwner)
    }

    fun showAuditorBox(inShow: Boolean) {
        binding.layoutAddAuditorbox.visibility = if (inShow) VISIBLE else GONE
    }

    fun setEnableMenuToolTop(emtt: ENABLE_MENU_TOOL_TOP){
        viewModel.enableMenuToolTop = emtt

        binding.layoutAddAuditorbox.visibility = if (emtt.TOOL_EDIT_PAGE_ADD_AUIDTOR_BOX) VISIBLE else GONE
        binding.layoutAddComponents.visibility = if (emtt.TOOL_EDIT_PAGE_ADD_TEXT_BOX || emtt.TOOL_EDIT_PAGE_ADD_CAMERA_BOX) VISIBLE else GONE
        binding.btnAddTextbox.visibility = if (emtt.TOOL_EDIT_PAGE_ADD_TEXT_BOX) VISIBLE else GONE
        binding.btnAddCamerabox.visibility = if (emtt.TOOL_EDIT_PAGE_ADD_CAMERA_BOX) VISIBLE else GONE
    }

    fun enableBtnDeletePage(enable: Boolean) {
        binding.btnSubPage.isEnabled = enable
    }
}