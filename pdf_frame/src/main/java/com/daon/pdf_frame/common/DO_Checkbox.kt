package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.util.Log
import android.widget.CheckBox
import androidx.appcompat.widget.AppCompatCheckBox
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.MutableLiveData
import com.daon.pdf_frame.R
import com.daon.pdf_frame.interface_class.OverlayControl
import com.google.android.material.checkbox.MaterialCheckBox


class DO_Checkbox @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.checkboxStyle
) : AppCompatCheckBox(context, attrs, defStyleAttr), OverlayControl {
    override lateinit var controlId: String
    override var isReadOnly: Boolean = false

    private var checkedDrawable: Drawable? = null
    private var uncheckedDrawable: Drawable? = null
    private var imageSize = 200
    private var imagePadding = 0

    var isRadioButton: Boolean = false
        private set
        get() {
            return radioButtonId.isNotEmpty()
        }
    var radioButtonId:String = ""

    var listenerChecked : ((Boolean)->Unit)? = null

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.DO_Checkbox)
        try {
            checkedDrawable = a.getDrawable(R.styleable.DO_Checkbox_checkedDrawable)
            uncheckedDrawable = a.getDrawable(R.styleable.DO_Checkbox_uncheckedDrawable)
            imageSize = a.getDimensionPixelSize(R.styleable.DO_Checkbox_imageSize, 0)
            imagePadding = a.getDimensionPixelSize(R.styleable.DO_Checkbox_imagePadding, 0)
        } finally {
            a.recycle()
        }
        // 기본 스타일 세팅
        buttonDrawable = null // 기본 체크아이콘 숨김 (필요 시)
        compoundDrawablePadding = imagePadding

        this.minWidth = 5
        this.minHeight = 5

        // 초기 이미지 설정
        updateImage(animated = false)

        // 상태 변화 리스너: setChecked 호출 시 자동으로 onCheckedChanged 호출됨
        setOnCheckedChangeListener { _, _ ->
            updateImage(animated = true)
        }
    }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    override fun setChecked(checked: Boolean) {
        if (isReadOnly) return
        super.setChecked(checked)
        Log.d("TAG", "DO_Checkbox setChecked() id:$tag, checked: $checked")
        // setOnCheckedChangeListener가 호출되어 updateImage가 실행되므로 보통 여기선 추가 작업 불필요
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateImage(animated = false) // 크기 변경 시 다시 맞춤
    }

    private fun updateImage(animated: Boolean) {

        if (width == 0 || height == 0) {
            post { updateImage(animated) }
            return
        }

        val target = if (isChecked) checkedDrawable else uncheckedDrawable
        val resized = target?.let { resizeDrawable(it, imageSize, imageSize) }

        background = resized
    }

    private fun resizeDrawable(drawable: Drawable, width: Int, height: Int): Drawable {
        if (width <= 0 || height <= 0) {
            return drawable // 그대로 반환하여 크래시 방지
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        return BitmapDrawable(resources, bitmap)
    }

    private fun wrapAndTint(d: Drawable): Drawable {
        val wrapped = DrawableCompat.wrap(d.mutate())
        // 필요하면 tint 적용: DrawableCompat.setTint(wrapped, someColor)
        return wrapped
    }

    /**
     * Sets the drawable to be used when this view is in the checked state.
     *
     * @param drawable The drawable to be used when the view is checked.
     *                 This drawable will be used to represent the checked state
     *                 of the view, for example, in a CheckBox or RadioButton.
     */
    fun setCheckedDrawable(drawable: Drawable?) {
        checkedDrawable = drawable
        updateImage(animated = false)
    }

    fun setUncheckedDrawable(drawable: Drawable?) {
        uncheckedDrawable = drawable
        updateImage(animated = false)
    }

    fun setCheckedDrawableRes(resId: Int) {
        setCheckedDrawable(ContextCompat.getDrawable(context, resId))
    }

    /**
     * Sets the drawable resource to be used for the unchecked state.
     *
     * @param resId The resource ID of the drawable to be used.
     * @return This object for method chaining.
     * @see #setCheckedDrawableRes(int)
     * @since 1.0
     */
    fun setUncheckedDrawableRes(resId: Int) {
        setUncheckedDrawable(ContextCompat.getDrawable(context, resId))
    }

    override fun getValue(): String = if (isChecked) "y" else "n"

    override fun setValue(value: String) {
        isChecked = (value == "y")
    }

    override fun reset() {
        isChecked = false
    }
}

// Kotlin extension helper
private fun Array<out Any?>.getOrNull(index: Int) = if (index in indices) this[index] else null