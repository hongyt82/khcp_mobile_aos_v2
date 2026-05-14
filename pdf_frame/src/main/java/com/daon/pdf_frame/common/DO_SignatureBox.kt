package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.Bitmap
import android.util.AttributeSet
import android.util.TypedValue
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.daon.pdf_frame.R
import com.daon.pdf_frame.dialog.SignatureDialog
import com.daon.pdf_frame.interface_class.OverlayControl

class DO_SignatureBox @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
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

    private var tvHint: TextView
    private var imageView: ImageView
    private var imageUrl: String? = null

    // 이미지 등록 이벤트
    var onSignatureSaved: ((Bitmap) -> Unit)? = null

    init {
        LayoutInflater.from(context).inflate(R.layout.view_signature_box, this, true)
        imageView = findViewById(R.id.signature_image)
        tvHint = findViewById(R.id.tvHint)
        this.setOnClickListener { openSignatureDialog() }

        setBackgroundResource(R.drawable.boder_component_nomal_transparent)

        imageView.scaleType = ImageView.ScaleType.FIT_CENTER

        tvHint.viewTreeObserver.addOnGlobalLayoutListener {
            val height = tvHint.height
            if (height > 0) {
                // 높이에 비례해서 글자 크기 지정 (예: 높이의 40%)
                val textSize = height * 0.4f
                tvHint.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
            }
        }
    }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    fun setImage(url: String?) {
        imageUrl = url
        if (url != null) {
            // Glide 또는 Coil로 이미지 로드
            Glide.with(context).load(url).into(imageView)
            tvHint.visibility = GONE
        } else {
            tvHint.visibility = VISIBLE
            imageView.setImageBitmap(null) // 기본 빈 박스 이미지
        }
    }

    fun setImage(bitmap: Bitmap){
        imageUrl = null
        tvHint.visibility = GONE
        imageView.setImageBitmap(bitmap)
    }

    private fun openSignatureDialog() {
        if (isReadOnly) return
        val dialog = SignatureDialog { bitmap ->
            if (bitmap == null) {
                tvHint.visibility = VISIBLE
                imageView.setImageBitmap(null)
                return@SignatureDialog
            }
            tvHint.visibility = GONE
            imageView.setImageBitmap(bitmap)

            onSignatureSaved?.invoke(bitmap)
        }
        dialog.show((context as AppCompatActivity).supportFragmentManager, "signatureDialog")
    }

    override fun getValue(): String = ""

    override fun setValue(value: String) {
    }

    override fun reset() {
    }
}
