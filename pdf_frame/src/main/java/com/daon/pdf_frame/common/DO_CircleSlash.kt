package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageView
import androidx.lifecycle.MutableLiveData
import com.daon.pdf_frame.R
import com.daon.pdf_frame.interface_class.OverlayControl

class DO_CircleSlash @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr), OverlayControl {
    override lateinit var controlId: String
    override var isReadOnly: Boolean = false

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
        when (state) {
            State.None -> setImageResource(R.drawable.circleslash_none)
            State.Cirecle -> setImageResource(R.drawable.circleslash_c)
            State.CircleSliash -> setImageResource(R.drawable.circleslash_cs)
            State.NA -> setImageResource(R.drawable.circleslash_na)
        }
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