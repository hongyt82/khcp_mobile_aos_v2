package com.daon.pdf_frame.common

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.daon.pdf_frame.R
import com.daon.pdf_frame.interface_class.OverlayControl

class DO_SatisfactionBox @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), OverlayControl {
    override lateinit var controlId: String
    override var isReadOnly: Boolean = false

    enum class State { NONE, SATISFIED, DISSATISFIED }

    private val mainHandler = Handler(Looper.getMainLooper())

    private val textView: BaseTextView = BaseTextView(context).apply {
        layoutParams = LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.MATCH_PARENT
        ).apply {
            gravity = Gravity.CENTER
        }
        gravity = Gravity.CENTER

        // 크기에 맞춰 글자 크기 조정
        viewTreeObserver.addOnGlobalLayoutListener {
            val height = height
            if (height > 0) {
                val textSize = height * 0.4f
                setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
            }
        }
    }

    var stateChangeListener: ((State) -> Unit)? = null
    var listenerState: ((State) -> Unit)? = null

    var state: State = State.NONE
        set(value) {
            field = value
            updateUI(value)
            Log.d("TAG", "SatisfactionBox setState() id:$tag, state: $value")
        }

    init {
        addView(textView)
        updateUI(State.NONE)

        setBackgroundResource(R.drawable.border_textview)

        setOnClickListener {
            if (isReadOnly) return@setOnClickListener
            state = when (state) {
                State.NONE -> State.SATISFIED
                State.SATISFIED -> State.DISSATISFIED
                State.DISSATISFIED -> State.NONE
            }
            stateChangeListener?.invoke(state)
        }
    }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    private fun updateUI(newState: State) {
        when (newState) {
            State.NONE -> {
                textView.text = ""
                textView.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                invalidate()
            }
            State.SATISFIED -> {
                textView.text = "만족"
                textView.setTextColor(ContextCompat.getColor(context, R.color.black))
                invalidate()
            }
            State.DISSATISFIED -> {
                textView.text = "불만족"
                textView.setTextColor(ContextCompat.getColor(context, android.R.color.holo_red_light))
                invalidate()
            }
        }
    }

    override fun getValue(): String{
        return when (state) {
            State.NONE -> ""
            State.SATISFIED -> "good"
            State.DISSATISFIED -> "bad"
        }
    }

    override fun setValue(value: String) {
        state = when (value) {
            "good" -> State.SATISFIED
            "bad" -> State.DISSATISFIED
            else -> State.NONE
        }
    }

    override fun reset() {
        state = State.NONE
    }
}