package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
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
    override var isReadOnly: Boolean = false
    private lateinit var viewModel: DO_OXBoxViewModel

    private lateinit var uiType: OXUIType
    private lateinit var type: OXButtonType


    private var textView: TextView? = null
    private var btnO: Button? = null
    private var btnX: Button? = null
    private var btnT: Button? = null
    private var btnNA: Button? = null

    private var valueChangeListener: OXValueChangeListener? = null

    fun bind(controlId: String, type: OXButtonType, uiType: OXUIType) {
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
        inflate(context, R.layout.view_ox_button_group, this)
        textView = findViewById(R.id.tvValue)
        textView?.apply {
            setBackgroundColor(Color.TRANSPARENT)
            isSingleLine = false
            gravity = Gravity.CENTER

        }

        btnO = findViewById(R.id.btnO)
        btnX = findViewById(R.id.btnX)
        btnT = findViewById(R.id.btnT)
        btnNA = findViewById(R.id.btnNA)

        textView?.visibility = VISIBLE
        btnO?.visibility = GONE
        btnX?.visibility = GONE
        btnT?.visibility = GONE
        btnNA?.visibility = GONE

        textView?.setOnClickListener {
            if (isReadOnly) return@setOnClickListener
            viewModel.cycle()
        }
    }

    // ================= UI TYPE 2 =================
    private fun initButtonGroup() {
        inflate(context, R.layout.view_ox_button_group, this)

        textView = findViewById(R.id.tvValue)

        btnO = findViewById(R.id.btnO)
        btnX = findViewById(R.id.btnX)
        btnNA = findViewById(R.id.btnNA)
        btnT = findViewById(R.id.btnT)

        textView?.visibility = GONE
        btnO?.visibility = VISIBLE
        btnX?.visibility = VISIBLE
        btnT?.visibility = if(type==OXButtonType.OXT || type==OXButtonType.OXTN) VISIBLE else GONE
        btnNA?.visibility = if(type==OXButtonType.OXN || type==OXButtonType.OXTN) VISIBLE else GONE

        btnO?.setOnClickListener { viewModel.setState(OXState.O) }
        btnX?.setOnClickListener { viewModel.setState(OXState.X) }
        btnT?.setOnClickListener { viewModel.setState(OXState.T) }
        btnNA?.setOnClickListener { viewModel.setState(OXState.NA) }

    }

    private fun observe() {
        CoroutineScope(Dispatchers.Main).launch {
            viewModel.state.collect { state ->
                updateUI(state)
            }
        }
    }

    private fun updateUI(state: OXState) {
        textView?.text = state.value.ifEmpty { "선택" }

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



