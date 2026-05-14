package com.daon.pdf_frame.common

import android.app.AlertDialog
import android.content.Context
import android.content.res.Configuration
import android.text.InputType
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import androidx.core.view.setMargins
import com.daon.pdf_frame.R
import com.daon.pdf_frame.data.SizePt
import com.daon.pdf_frame.interface_class.OverlayControl
import kotlin.math.max
import kotlin.math.min

class DO_Textbox  @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), OverlayControl{
    override lateinit var controlId: String
    private var _isReadOnly = false
    override var isReadOnly: Boolean
        set(value) {
            _isReadOnly = value
            if(_isReadOnly){
                super.setEnabled(true)
                editText.isEnabled = true
                setBackgroundResource(R.drawable.boder_component_readonly)
            }else{
                super.setEnabled(_isEnable)
                if (_isEnable) setBackgroundResource(R.drawable.boder_component_nomal)
                else setBackgroundResource(R.drawable.boder_component_disable)
                editText.isEnabled = _isEnable
            }
        }
        get() {
            return _isReadOnly
        }

    private var _isEnable = false
    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        _isEnable = enabled
        editText.isEnabled = enabled
        if (!isReadOnly){
            if (_isEnable) setBackgroundResource(R.drawable.boder_component_nomal)
            else setBackgroundResource(R.drawable.boder_component_disable)
        }
    }

    var gravity: Int
        set(value) {
            textView.gravity = value
            editText.gravity = value
        }
        get(){
            return textView.gravity
        }

    private var _text:String = ""
    var text: String
        set(value) {
            _text = value
            textView.text = value
            editText.setText(value)
        }
        get() {
            return _text
        }

    private var _inputType: Int = InputType.TYPE_CLASS_TEXT
    var inputType: Int
        set(value) {
            _inputType = value
            textView.inputType = _inputType
            editText.inputType = _inputType

            if ((_inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE)
                == InputType.TYPE_TEXT_FLAG_MULTI_LINE) {
                textView.isSingleLine = false
                textView.maxLines = Int.MAX_VALUE
                textView.imeOptions = EditorInfo.IME_ACTION_NONE

                editText.isSingleLine = false
                editText.maxLines = Int.MAX_VALUE
                editText.imeOptions = EditorInfo.IME_ACTION_NONE
            }else{
                textView.isSingleLine = true
                textView.imeOptions = EditorInfo.IME_ACTION_DONE

                editText.isSingleLine = true
                editText.imeOptions = EditorInfo.IME_ACTION_DONE
            }
        }
        get() {
            return _inputType
        }

    private var _textBoxType:DO_TEXTBOX_TYPE = DO_TEXTBOX_TYPE.nomal
    var textBoxType:DO_TEXTBOX_TYPE
        set(value) {
            _textBoxType = value
        }
        get() {
            return _textBoxType
        }

    private var _resultStatusType: DO_TEXTBOX_RESULT_STATUS_TYPE = DO_TEXTBOX_RESULT_STATUS_TYPE.nomal
    var resultStatusType: DO_TEXTBOX_RESULT_STATUS_TYPE
        set(value) {
            _resultStatusType = value
            boderView.setBackgroundResource(
                when(_resultStatusType) {
                    DO_TEXTBOX_RESULT_STATUS_TYPE.warning -> R.drawable.border_textview_yellow
                    DO_TEXTBOX_RESULT_STATUS_TYPE.error -> R.drawable.border_textview_red
                    else -> 0
                }
            )
        }
        get() {
            return _resultStatusType
        }

    private var _inputOption: DO_TEXTBOX_INPUT_OPTION = DO_TEXTBOX_INPUT_OPTION.dialog
    var inputOption: DO_TEXTBOX_INPUT_OPTION
        set(value) {
            _inputOption = value
            val isIODialog = _inputOption == DO_TEXTBOX_INPUT_OPTION.dialog

            textView.visibility = if(isIODialog) VISIBLE else GONE
            editText.visibility = if(isIODialog) GONE else VISIBLE

            isClickable = isIODialog
            isFocusable = isIODialog

            editText.isFocusable = !isIODialog
            editText.isFocusableInTouchMode = !isIODialog
            editText.isClickable = !isIODialog

            if (isIODialog) {
                editText.clearFocus()
                val imm = context.getSystemService(
                    Context.INPUT_METHOD_SERVICE
                ) as InputMethodManager

                imm.hideSoftInputFromWindow(
                    windowToken,
                    0
                )
            }

        }
        get() {return _inputOption}

    private val boderView = View(context)
    private val textView = BaseTextView(context)
    private val editText = BaseEditText(context)

    var lisenerChangeText:((String)-> Unit)? = null

    init {
        boderView.layoutParams = LayoutParams (
            LayoutParams.MATCH_PARENT, // width(px)
            LayoutParams.MATCH_PARENT  // height(px)
        )
        addView(boderView)

        val layoutParams = LayoutParams (
            LayoutParams.MATCH_PARENT, // width(px)
            LayoutParams.MATCH_PARENT  // height(px)
        )
        layoutParams.setMargins((3 * resources.displayMetrics.density).toInt())
        textView.layoutParams = layoutParams
        editText.layoutParams = layoutParams
        editText.visibility = GONE
        addView(textView)
        addView(editText)
        setBackgroundResource(R.drawable.boder_component_nomal)
        inputType = InputType.TYPE_CLASS_TEXT

        setOnClickListener {
            if (inputOption != DO_TEXTBOX_INPUT_OPTION.dialog) return@setOnClickListener
            if (isReadOnly || !isEnabled) return@setOnClickListener
            showInputDialog(context, text, inputType) { text->
                this@DO_Textbox.text = text
                lisenerChangeText?.invoke(text)
            }
        }

        // 키보드 완료 버튼 누르면 확인 버튼 클릭
        editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                editText.clearFocus()
                val imm = context.getSystemService(
                    Context.INPUT_METHOD_SERVICE
                ) as InputMethodManager

                imm.hideSoftInputFromWindow(
                    windowToken,
                    0
                )
                true
            } else {
                false
            }
        }

        editText.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                this@DO_Textbox.text = editText.text.toString()
                lisenerChangeText?.invoke(text)
            }
        }
    }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    override fun getValue(): String = text

    override fun setValue(value: String) {
        text = value
    }

    override fun reset() {
        text = ""
    }

    fun changeTextSize(pageHeightPx: Double){
        textView.changeTextSize(pageHeightPx)
        editText.changeTextSize(pageHeightPx)
    }

    private fun showInputDialog(context: Context, initialText: String = "", inputType:Int= InputType.TYPE_CLASS_TEXT, onTextEntered: (String) -> Unit) {
        val editText = EditText(context)
        editText.inputType = inputType
        editText.apply {
            setText(initialText)
            //hint = "입력하세요"
            if ((inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE)
                == InputType.TYPE_TEXT_FLAG_MULTI_LINE) {
                isSingleLine = false
                maxLines = Int.MAX_VALUE
                imeOptions = EditorInfo.IME_ACTION_NONE
            }else{
                isSingleLine = true
                imeOptions = EditorInfo.IME_ACTION_DONE
            }
            includeFontPadding = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
            setLineSpacing(0f, 1.0f)
            setSelection(initialText.length)
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle("텍스트 입력")
            .setView(editText)
            .setPositiveButton("확인") { _, _ ->
                onTextEntered(editText.text.toString())
            }
            .setNegativeButton("취소", null)
            .create()

        // 키보드 완료 버튼 누르면 확인 버튼 클릭
        editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.performClick()
                true
            } else {
                false
            }
        }

        dialog.setOnShowListener {
            editText.requestFocus()
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)
        }

        dialog.show()
    }
}

enum class DO_TEXTBOX_TYPE{
    nomal,
    unusing,
    username,
    verifier
}

enum class DO_TEXTBOX_RESULT_STATUS_TYPE {
    nomal,
    warning,
    error
}

enum class DO_TEXTBOX_INPUT_OPTION {
    dialog,
    edit
}
