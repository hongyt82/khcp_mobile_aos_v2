package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.daon.pdf_frame.R
import com.daon.pdf_frame.interface_class.OverlayControl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DO_OXUnifiedControl @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs), OverlayControl {
    override lateinit var controlId: String
    private var _isReadOnly = false
    override var isReadOnly: Boolean
        set(value) {
            _isReadOnly = value
            if(_isReadOnly){
                super.setEnabled(true)
                setBackgroundResource(R.drawable.boder_component_readonly)
            }else{
                super.setEnabled(_isEnable)
                if (_isEnable) setBackgroundResource(R.drawable.boder_component_nomal)
                else setBackgroundResource(R.drawable.boder_component_disable)
            }
        }
        get() {
            return _isReadOnly
        }

    private var _isEnable = false
    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        _isEnable = enabled
        if (!isReadOnly){
            if (_isEnable) setBackgroundResource(R.drawable.boder_component_nomal)
            else setBackgroundResource(R.drawable.boder_component_disable)
        }
    }
    private lateinit var viewModel: DO_OXBoxViewModel

    private lateinit var uiType: OXUIType
    private lateinit var type: OXButtonType


    private var imageView: ImageView? = null
    private var layoutGroup: View? = null
    private var btnO: Button? = null
    private var btnX: Button? = null
    private var btnT: Button? = null
    private var btnNA: Button? = null

    private var valueChangeListener: OXValueChangeListener? = null

    init {
        inflate(context, R.layout.view_ox_button_group, this)
        imageView = findViewById(R.id.imageView)
        layoutGroup = findViewById(R.id.layoutGroup)
        btnO = findViewById(R.id.btnO)
        btnX = findViewById(R.id.btnX)
        btnT = findViewById(R.id.btnT)
        btnNA = findViewById(R.id.btnNA)

        setBackgroundResource(R.drawable.boder_component_nomal)
    }

    fun bind(controlId: String, type: OXButtonType, uiType: OXUIType = OXUIType.TEXT_CYCLE) {
        this.controlId = controlId
        this.uiType = uiType
        this.type = type
        viewModel = DO_OXBoxViewModel(controlId, type)
        viewModel.valueChangeListener = valueChangeListener

        when (uiType) {
            OXUIType.TEXT_CYCLE -> initTextCycle()
            OXUIType.BUTTON_GROUP -> initButtonGroup()
        }

        observe()
    }

    // ================= UI TYPE 1 =================
    private fun initTextCycle() {
        imageView?.visibility = VISIBLE
        layoutGroup?.visibility = GONE
        btnO?.visibility = GONE
        btnX?.visibility = GONE
        btnT?.visibility = GONE
        btnNA?.visibility = GONE

        imageView?.setOnClickListener {
            if (isReadOnly || !isEnabled) return@setOnClickListener
            viewModel.cycle()
        }
    }

    // ================= UI TYPE 2 =================
    private fun initButtonGroup() {
        imageView?.visibility = GONE
        layoutGroup?.visibility = VISIBLE
        btnO?.visibility = VISIBLE
        btnX?.visibility = VISIBLE
        btnT?.visibility = if(type==OXButtonType.OXT || type==OXButtonType.OXTN) VISIBLE else GONE
        btnNA?.visibility = if(type==OXButtonType.OXN || type==OXButtonType.OXTN) VISIBLE else GONE

        btnO?.setOnClickListener {  if (isReadOnly || !isEnabled) return@setOnClickListener viewModel.setState(OXState.O) }
        btnX?.setOnClickListener {  if (isReadOnly || !isEnabled) return@setOnClickListener viewModel.setState(OXState.X) }
        btnT?.setOnClickListener {  if (isReadOnly || !isEnabled) return@setOnClickListener viewModel.setState(OXState.T) }
        btnNA?.setOnClickListener {  if (isReadOnly || !isEnabled) return@setOnClickListener viewModel.setState(OXState.NA) }

    }

    private fun observe() {
        CoroutineScope(Dispatchers.Main).launch {
            viewModel.state.collect { state ->
                updateUI(state)
            }
        }
    }

    private fun updateUI(state: OXState) {
        imageView?.setImageResource(
            when(state){
                OXState.O -> R.drawable.ic_circle
                OXState.X -> R.drawable.ic_x
                OXState.T -> R.drawable.ic_triangle
                OXState.NA -> R.drawable.ic_na
                else -> 0
            }
        )

        btnO?.isSelected = state == OXState.O
        btnX?.isSelected = state == OXState.X
        btnT?.isSelected = state == OXState.T
        btnNA?.isSelected = state == OXState.NA
    }

    override fun getValue(): String = viewModel.getValue()

    override fun setValue(value: String) {
        val state = OXState.values().firstOrNull { it.value == value }
            ?: OXState.EMPTY
        viewModel.setState(state)
    }

    override fun reset() {
        viewModel.setState(OXState.EMPTY)
    }

    fun setOnValueChangeListener(listener: OXValueChangeListener) {
        this.valueChangeListener = listener
        viewModel.valueChangeListener = listener
    }
}



