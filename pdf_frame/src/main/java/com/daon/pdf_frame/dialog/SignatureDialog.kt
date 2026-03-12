package com.daon.pdf_frame.dialog

import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.DialogFragment
import com.daon.pdf_frame.R
import com.daon.pdf_frame.common.SignatureView

class SignatureDialog(
    private val onSaved: (Bitmap?) -> Unit
) : DialogFragment() {

    private lateinit var signatureView: SignatureView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.dialog_signature, container, false)
        signatureView = view.findViewById(R.id.signature_view)

        view.findViewById<Button>(R.id.btn_ok).setOnClickListener {
            val bitmap = signatureView.getSignatureBitmap()
            dismiss()
            onSaved(bitmap)
        }

        view.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            dismiss()
        }

        view.findViewById<Button>(R.id.btn_clear).setOnClickListener {
            signatureView.clear()
        }

        return view
    }
}