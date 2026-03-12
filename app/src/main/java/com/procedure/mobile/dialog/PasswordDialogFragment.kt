package com.procedure.mobile.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentActivity
import com.procedure.mobile.R

/**
 * Password 입력란 DialogFragment
 */
class PasswordDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view =
            LayoutInflater.from(requireContext()).inflate(R.layout.dialog_dr_password, null, false)
        val et = view.findViewById<EditText>(R.id.etPassword)

        return AlertDialog.Builder(requireContext())
            .setTitle("PDF 암호 입력란")
            .setView(view)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val pw = et.text?.toString().orEmpty()
                parentFragmentManager.setFragmentResult(
                    REQUEST_KEY,
                    bundleOf(RESULT_PASSWORD to pw)
                )
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
    }

    companion object {
        private const val TAG_DIALOG = "PasswordDialogFragment"
        private const val REQUEST_KEY = "PasswordDialogFragment_request"
        private const val RESULT_PASSWORD = "password"

        fun show(host: FragmentActivity, onEntered: (String) -> Unit) {
            // 결과 리스너 등록 (다이얼로그 표시 전)
            host.supportFragmentManager.setFragmentResultListener(REQUEST_KEY, host) { _, bundle ->
                val pw = bundle.getString(RESULT_PASSWORD).orEmpty()
                onEntered(pw)
            }
            // 다이얼로그 표시
            PasswordDialogFragment().show(host.supportFragmentManager, TAG_DIALOG)
        }
    }
}