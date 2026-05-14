package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.view.setMargins
import androidx.lifecycle.MutableLiveData
import com.daon.pdf_frame.R
import com.daon.pdf_frame.interface_class.OverlayControl

class DO_CircleSlash @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), OverlayControl {
    override lateinit var controlId: String
    private var _isReadOnly = false
    override var isReadOnly: Boolean
        set(value) {
            _isReadOnly = value
            if(_isReadOnly){
                super.setEnabled(true)
                setBackgroundResource(R.drawable.boder_component_readonly_transparent)
            }else{
                super.setEnabled(_isEnable)
                if (_isEnable) setBackgroundResource(R.drawable.boder_component_nomal_transparent)
                else setBackgroundResource(R.drawable.boder_component_disable_transparent)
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
            if (_isEnable) setBackgroundResource(R.drawable.boder_component_nomal_transparent)
            else setBackgroundResource(R.drawable.boder_component_disable_transparent)
        }
    }

    private var imageView = ImageView(context)

    // 4가지 상태
    enum class State {
        None, Cirecle, CircleSliash, NA
    }

    var state = State.None
         set(value) {
            field = value
            updateImage()
        }

    var stateChangeListener: ((State) -> Unit)? = null

    init {
        val layoutParams = LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.MATCH_PARENT
        )
        layoutParams.setMargins((1 * resources.displayMetrics.density).toInt())
        imageView.layoutParams = layoutParams
        addView(imageView)

        setBackgroundResource(R.drawable.boder_component_nomal_transparent)
        setOnClickListener {
            if (isReadOnly) return@setOnClickListener
            nextState()
        }
        updateImage()
    }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    private fun nextState() {
        state = when (state) {
            State.None -> State.Cirecle
            State.Cirecle -> State.CircleSliash
            State.CircleSliash -> State.NA
            State.NA -> State.None
        }
        stateChangeListener?.invoke(state)
    }

    private fun updateImage() {
        // 상태별 이미지 변경
        imageView.setImageResource(
            when (state) {
                State.Cirecle -> R.drawable.ic_circle
                State.CircleSliash -> R.drawable.ic_circleslash
                State.NA -> R.drawable.ic_na
                else -> 0
            }
        )
    }

    override fun getValue(): String {
        return when (state) {
            State.None -> ""
            State.Cirecle -> "c"
            State.CircleSliash -> "cs"
            State.NA -> "na"
        }
    }

    override fun setValue(value: String) {
        state = when (value) {
            "c" -> State.Cirecle
            "cs" -> State.CircleSliash
            "na" -> State.NA
            else -> State.None
        }
    }

    override fun reset() {
        state = State.None
    }
}