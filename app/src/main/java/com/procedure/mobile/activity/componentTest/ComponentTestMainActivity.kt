package com.procedure.mobile.activity.componentTest

import android.os.Bundle
import android.util.Log
import android.view.Gravity
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import com.daon.pdf_frame.common.OXButtonType
import com.daon.pdf_frame.common.OXUIType
import com.procedure.mobile.R
import com.procedure.mobile.databinding.ActivityComponentTestMainBinding

class ComponentTestMainActivity : AppCompatActivity() {
    private lateinit var binding : ActivityComponentTestMainBinding


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_component_test_main)

        initCtrl()
    }

    private fun initCtrl(){
        binding.DOCheckbox.bind("00001")
        binding.DOCheckbox.setCheckedDrawable(ContextCompat.getDrawable(this, com.daon.pdf_frame.R.drawable.checkbox_checked))
        binding.DOCheckbox.setUncheckedDrawable(ContextCompat.getDrawable(this, com.daon.pdf_frame.R.drawable.checkbox_unchecked))

        binding.DOOX.bind("0002", OXButtonType.OXTN, OXUIType.TEXT_CYCLE)

        binding.DOTextbox.bind("0003")
        binding.DOTextbox.background = AppCompatResources.getDrawable(
            this,
            com.daon.pdf_frame.R.drawable.border_textview
        )
        binding.DOTextbox.gravity = Gravity.CENTER

        binding.radioGroup.setOnCheckedChangeListener { group, checkedId ->
            when(checkedId) {
                R.id.rbNomal -> {setStateNomalAllControls()}
                R.id.rbDisable -> {setStateDisableAllControls()}
                R.id.rbReadonly -> {setStateReadonlyAllControls()}
            }
        }
    }

    private fun setStateNomalAllControls(){
        binding.DOCalendar.isEnabled = true
        binding.DOCheckbox.isEnabled = true
        binding.DOOX.isEnabled = true
        binding.DOSatisfactionbox.isEnabled = true
        binding.DOSignaturebox.isEnabled = true
        binding.DOCircleSlash.isEnabled = true
        binding.DOTextbox.isEnabled = true
        binding.DOTextboxEdit.isEnabled = true
        binding.DOEditableAuditorBox.isEnabled = true
        binding.DOEditableCameraBox.isEnabled = true
        binding.DOEditableTextBox.isEnabled = true

        binding.DOCalendar.isReadOnly = false
        binding.DOCheckbox.isReadOnly = false
        binding.DOOX.isReadOnly = false
        binding.DOSatisfactionbox.isReadOnly = false
        binding.DOSignaturebox.isReadOnly = false
        binding.DOCircleSlash.isReadOnly = false
        binding.DOTextbox.isReadOnly = false
        binding.DOTextboxEdit.isReadOnly = false
        binding.DOEditableAuditorBox.isReadOnly = false
        binding.DOEditableCameraBox.isReadOnly = false
        binding.DOEditableTextBox.isReadOnly = false
    }

    private fun setStateDisableAllControls(){
        binding.DOCalendar.isEnabled = false
        binding.DOCheckbox.isEnabled = false
        binding.DOOX.isEnabled = false
        binding.DOSatisfactionbox.isEnabled = false
        binding.DOSignaturebox.isEnabled = false
        binding.DOCircleSlash.isEnabled = false
        binding.DOTextbox.isEnabled = false
        binding.DOTextboxEdit.isEnabled = false
        binding.DOEditableAuditorBox.isEnabled = false
        binding.DOEditableCameraBox.isEnabled = false
        binding.DOEditableTextBox.isEnabled = false

        binding.DOCalendar.isReadOnly = false
        binding.DOCheckbox.isReadOnly = false
        binding.DOOX.isReadOnly = false
        binding.DOSatisfactionbox.isReadOnly = false
        binding.DOSignaturebox.isReadOnly = false
        binding.DOCircleSlash.isReadOnly = false
        binding.DOTextbox.isReadOnly = false
        binding.DOTextboxEdit.isReadOnly = false
        binding.DOEditableAuditorBox.isReadOnly = false
        binding.DOEditableCameraBox.isReadOnly = false
        binding.DOEditableTextBox.isReadOnly = false
    }

    private fun setStateReadonlyAllControls(){
        binding.DOCalendar.isReadOnly = true
        binding.DOCheckbox.isReadOnly = true
        binding.DOOX.isReadOnly = true
        binding.DOSatisfactionbox.isReadOnly = true
        binding.DOSignaturebox.isReadOnly = true
        binding.DOCircleSlash.isReadOnly = true
        binding.DOTextbox.isReadOnly = true
        binding.DOTextboxEdit.isReadOnly = true
        binding.DOEditableAuditorBox.isReadOnly = true
        binding.DOEditableCameraBox.isReadOnly = true
        binding.DOEditableTextBox.isReadOnly = true
    }

}