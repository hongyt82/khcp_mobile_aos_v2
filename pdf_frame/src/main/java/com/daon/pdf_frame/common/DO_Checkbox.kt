package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.util.Log
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.appcompat.widget.AppCompatCheckBox
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.setMargins
import androidx.lifecycle.MutableLiveData
import com.daon.pdf_frame.R
import com.daon.pdf_frame.interface_class.OverlayControl
import com.google.android.material.checkbox.MaterialCheckBox


class DO_Checkbox @JvmOverloads constructor(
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

    private var checkedDrawable: Drawable? = null
    private var uncheckedDrawable: Drawable? = null

    private val ivCheckbox = ImageView(context)

    private var _isChecked = false
    var isChecked: Boolean
        set(value) {
            if (isReadOnly) return
            _isChecked = value
            if (_isChecked){
                ivCheckbox.setImageDrawable(checkedDrawable)
            }else{
                ivCheckbox.setImageDrawable(uncheckedDrawable)
            }
            Log.d("checkbox", "DO_Checkbox setChecked() id:$tag, checked: $value")
        }
        get() {
            return _isChecked
        }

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
        } finally {
            a.recycle()
        }

        val layoutParams = LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.MATCH_PARENT
        )
        layoutParams.setMargins((1 * resources.displayMetrics.density).toInt())
        ivCheckbox.layoutParams = layoutParams
        addView(ivCheckbox)

        setCheckedDrawableRes(R.drawable.ic_checkbox_checked)
        setBackgroundResource(R.drawable.boder_component_nomal_transparent)

        // 초기 이미지 설정
        updateImage(animated = false)

        setOnClickListener {
            if (!isEnabled || isReadOnly) return@setOnClickListener
            isChecked = !isChecked
            listenerChecked?.invoke(isChecked)
        }
    }

    fun bind(controlId: String) {
        this.controlId = controlId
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