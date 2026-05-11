package com.daon.pdf_frame.common

import com.daon.pdf_frame.data.OverlayManager
import com.daon.pdf_frame.interface_class.OverlayControl

class RadioGroup(
    override var controlId: String,
    override var isReadOnly: Boolean,
    val pageNo:Int,
    val overlayManager: OverlayManager
): OverlayControl {
    private val listCheckboxes: MutableList<DO_Checkbox> = mutableListOf()
    private var value = -1

    fun addCheckbox(checkbox: DO_Checkbox) {
        checkbox.radioButtonId = controlId
        listCheckboxes.add(checkbox)
    }

    fun clearCheckboxes() {
        listCheckboxes.clear()
    }

    override fun getValue(): String {
        return value.toString()
    }

    override fun setValue(value: String) {
        this.value = value.toInt()

        for ((index, checkbox) in listCheckboxes.withIndex()) {
            checkbox.isChecked = (index == this.value)
        }
    }

    override fun reset() {
        value = -1
    }

    fun setValue(checkbox: DO_Checkbox){
        if (checkbox.isChecked) {
            value = listCheckboxes.indexOf(checkbox)
        }else{
            value = -1
        }
        for ((index, checkbox) in listCheckboxes.withIndex()) {
            checkbox.isChecked = (index == this.value)
            val result = if(checkbox.isChecked) "y" else "n"
            overlayManager.setValue(checkbox.controlId, pageNo, result)
        }
    }
}

data class RadioGroupInfo(
    val controlId: String,
    val value:Int,
    val listCheckboxes:List<String>
)