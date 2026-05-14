package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.inputmethod.InputMethodManager
import com.daon.pdf_frame.R
import com.daon.pdf_frame.interface_class.ChangeTextSizeFromPageSize
import com.daon.pdf_frame.interface_class.OverlayControl

/**
 * DO_EditableTextBox
 * - DO_EditableContainerView 상속
 * - 내부에 EditText 포함
 * - editMode = true: 이동/리사이즈/삭제/테두리 가능
 * - editMode = false: 일반 EditText처럼 동작
 */
class DO_EditableTextBox @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : EditableContainerView(context, attrs), ChangeTextSizeFromPageSize, OverlayControl{

    override val basePageHeight = 690f
    override val baseTextSize = 11f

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

    override fun getValue(): String {
        return text.toString()
    }

    override fun setValue(value: String) {
        text = value
    }

    override fun reset() {
        text = ""
    }

    val editText: BaseTextView = BaseTextView(context).apply {
        setBackgroundColor(Color.TRANSPARENT)
        isSingleLine = false
        gravity = Gravity.CENTER

        // Text 변경 시 크기 조정
        addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                requestLayout()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        setOnClickListener { v ->
            if (isReadOnly) return@setOnClickListener
            // 포커스 제거
            editText.clearFocus()
            // 키보드 숨기기
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(editText.windowToken, 0)
            // 부모 뷰 클릭 이벤트 호출
            this@DO_EditableTextBox.callOnClick()
        }
    }

    init {
        setBackgroundResource(R.drawable.boder_component_nomal)
        // 내부 EditText 추가
        addView(editText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        applyEditMode()
    }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    /**
     * 텍스트 get/set
     */
    var text: CharSequence
        get() = editText.text ?: ""
        set(value) {
            editText.setText(value ?: "")
        }

    /**
     * 부모 클래스 editMode 변경 시 EditText 동작 변경
     */
    override var editMode: Boolean
        get() = super.editMode
        set(value) {
            super.editMode = value
            applyEditMode()
        }

    /**
     * editMode 상태에 따라 EditText의 동작을 설정하는 핵심 처리
     */
    private fun applyEditMode() {
        if (editMode) {
            // 편집기 모드 → 이동/리사이즈/삭제 버튼 표시
            // EditText는 입력 안됨
            editText.isFocusable = false
            editText.isFocusableInTouchMode = false
            editText.isCursorVisible = false
            editText.clearFocus()
        } else {
            // 정상 모드 → 사용자 텍스트 입력 가능, 테두리 숨김
            editText.isFocusable = true
            editText.isFocusableInTouchMode = true
            editText.isCursorVisible = true
        }

        invalidate()
    }

    /**
     * EditText에 대한 터치 이벤트 처리
     * editMode=true → EditText 터치 이벤트 비활성화 (이동/리사이즈 우선)
     * editMode=false → EditText가 터치를 직접 받음
     */
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        return editMode   // true면 EditText 터치 차단 → 이동/리사이즈 동작
    }

    override fun changeTextSize(pageHeightPx: Double) {
        editText.changeTextSize(pageHeightPx)
    }
}

