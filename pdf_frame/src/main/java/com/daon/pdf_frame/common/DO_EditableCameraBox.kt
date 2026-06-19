package com.daon.pdf_frame.common

import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageButton
import android.widget.ImageView
import androidx.exifinterface.media.ExifInterface
import com.daon.pdf_frame.interface_class.OverlayControl
import androidx.core.view.isVisible

class DO_EditableCameraBox @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : EditableContainerView(context, attrs), OverlayControl {
    override lateinit var controlId: String
    override var isReadOnly: Boolean = false

    var isOnlyCameraMode = true
    var listenerRequestCameraOpen: ((DO_EditableCameraBox)-> Unit)? = null
    var listenerRequestGalleryOpen: ((DO_EditableCameraBox)-> Unit)? = null

    override fun getValue(): String {
        TODO("Not yet implemented")
    }

    override fun setValue(value: String) {
        TODO("Not yet implemented")
    }

    override fun reset() {
        TODO("Not yet implemented")
    }

    fun bind(controlId: String) {
        this.controlId = controlId
    }

    private val imageView = ImageView(context).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        layoutParams = LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.MATCH_PARENT
        )
        setBackgroundColor(0x66000000)

        setOnClickListener {
            if (editMode || this.drawable == null) return@setOnClickListener
            if (cameraButton.isVisible) {
                cameraButton.visibility = GONE
            }else{
                cameraButton.visibility = VISIBLE
            }
        }
    }

    private val cameraButton = ImageButton(context).apply {
        setImageResource(android.R.drawable.ic_menu_camera)
        background = null
        layoutParams = LayoutParams(80.dp, 80.dp, Gravity.CENTER)
        visibility = VISIBLE

        setOnClickListener {
            if (isReadOnly) return@setOnClickListener
            onClickedCameraButton()
        }
    }

    /** ⭐ 가장 중요: 편집 UI를 그릴 오버레이 뷰 (ImageView 위로 올라감) */
    //private val overlayView = EditorOverlayView(context)

    init {
        addView(imageView)
        addView(cameraButton)
       // addView(overlayView)   // ⭐ 항상 제일 위 레이어
    }

    private fun onClickedCameraButton(){
        if(isReadOnly) return
        if(isOnlyCameraMode){
            listenerRequestCameraOpen?.invoke(this@DO_EditableCameraBox)
        }else {
            AlertDialog.Builder(context)
                .setTitle("이미지 선택")
                .setItems(arrayOf("촬영", "앨범")) { _, which ->
                    when (which) {
                        0 -> {
                            listenerRequestCameraOpen?.invoke(this@DO_EditableCameraBox)
                        }

                        1 -> {
                            listenerRequestGalleryOpen?.invoke(this@DO_EditableCameraBox)
                        }
                    }
                }
                .setNegativeButton("취소", null)
                .show()
        }
    }


    /** 촬영된 사진을 박스에 표시 */
    fun setImage(bitmap: Bitmap) {
        imageView.setImageBitmap(bitmap)
        cameraButton.visibility = GONE
        invalidate()
    }

    /** 혹은 Uri도 지원할 수 있음 */
    fun setImage(uri: Uri) {
        imageView.setImageURI(uri)
        cameraButton.visibility = GONE
        invalidate()
    }

    fun setFilePath(path:String?) {
        if (path.isNullOrEmpty()) {
            imageView.setImageBitmap(null)
            cameraButton.visibility = VISIBLE
        }else {
            val rawBitmap = BitmapFactory.decodeFile(path)
            if (rawBitmap == null) {
                imageView.setImageBitmap(null)
                cameraButton.visibility = VISIBLE
            } else {
                val fixedBitmap = fixBitmapOrientation(path, rawBitmap)
                imageView.setImageBitmap(fixedBitmap)
                cameraButton.visibility = GONE
            }
        }
        invalidate()
    }

    override var editMode: Boolean
        get() = super.editMode
        set(value) {
            super.editMode = value
        }

    fun fixBitmapOrientation(path: String, bitmap: Bitmap): Bitmap {
        val exif = ExifInterface(path)
        val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
        return com.daon.pdf_frame.pdfviewer.util.BitmapOrientationUtils.applyExifOrientation(
            bitmap,
            orientation
        )
    }

    private val Int.dp get() = (this * resources.displayMetrics.density).toInt()
    private val Float.dp get() = (this * resources.displayMetrics.density)
}