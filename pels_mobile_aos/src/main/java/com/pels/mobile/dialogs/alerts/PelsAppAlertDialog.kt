package com.pels.mobile.dialogs.alerts

import android.content.Context
import android.view.LayoutInflater
import android.text.InputType
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.pels.mobile.R
import com.pels.mobile.frame.utils.DimensionUtils

/**
 * AlertDialog 공용 유틸.
 * Activity / Fragment 어디서든 Context 만 넘기면 사용 가능.
 * (Activity: this, Fragment: requireContext())
 */
object PelsAppAlertDialog {

    /**
     * 확인·취소 버튼이 있는 알림.
     *
     * @param context Activity 또는 Fragment.requireContext()
     * @param titleRes 제목 문자열 리소스
     * @param messageRes 내용 문자열 리소스
     * @param onPositive 확인 버튼 클릭 시 (기본 라벨: R.string.confirm)
     * @param onNegative 취소 버튼 클릭 시 (기본 라벨: R.string.cancel). null 이면 취소 버튼 없음
     * @param cancelable 백 키·바깥 터치로 닫기 여부
     */
    fun showConfirm(
        context: Context,
        titleRes: Int,
        messageRes: Int,
        onPositive: () -> Unit,
        onNegative: (() -> Unit)? = {},
        cancelable: Boolean = true
    ) {
        AlertDialog.Builder(context)
            .setTitle(titleRes)
            .setMessage(messageRes)
            .setPositiveButton(R.string.confirm) { _, _ -> onPositive() }
            .apply {
                if (onNegative != null) {
                    setNegativeButton(R.string.cancel) { _, _ -> onNegative() }
                }
            }
            .setCancelable(cancelable)
            .show()
    }

    /**
     * 확인 버튼만 있는 알림 (메시지 표시용).
     */
    fun showMessage(
        context: Context,
        titleRes: Int,
        messageRes: Int,
        onDismiss: (() -> Unit)? = null
    ) {
        AlertDialog.Builder(context)
            .setTitle(titleRes)
            .setMessage(messageRes)
            .setPositiveButton(R.string.confirm) { _, _ -> onDismiss?.invoke() }
            .setCancelable(true)
            .show()
    }

    /**
     * 확인 버튼만 있는 알림 (문자열 직접 표시용).
     */
    fun showMessage(
        context: Context,
        title: CharSequence,
        message: CharSequence,
        onDismiss: (() -> Unit)? = null
    ) {
        AlertDialog.Builder(context)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.confirm) { _, _ -> onDismiss?.invoke() }
            .setCancelable(true)
            .show()
    }

    /**
     * 비밀번호 입력 필드가 있는 다이얼로그. 확인 시 입력 문자열을 [onPositive]에 전달.
     */
    fun showPasswordInput(
        context: Context,
        titleRes: Int,
        messageRes: Int,
        hintRes: Int,
        onPositive: (String) -> Unit,
        onNegative: (() -> Unit)? = null,
        onDismiss: (() -> Unit)? = null,
    ) {
        val padPx = DimensionUtils.dpToPx(context, 16)
        val editText = EditText(context).apply {
            setHint(hintRes)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(padPx, padPx, padPx, padPx)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(titleRes)
            .setMessage(messageRes)
            .setView(editText)
            .setPositiveButton(R.string.confirm) { _, _ -> onPositive(editText.text.toString()) }
            .setNegativeButton(R.string.cancel) { _, _ -> onNegative?.invoke() }
            .setCancelable(true)
            .create()
        if (onDismiss != null) {
            dialog.setOnDismissListener { onDismiss() }
        }
        dialog.show()
    }

    /**
     * WebView의 JS alert/confirm/prompt 등에서 사용할 수 있는 공용 \"텍스트 입력\" 다이얼로그.
     * 확인 시 입력 문자열을 [onPositive]에 전달한다.
     */
    fun showTextInput(
        context: Context,
        message: String,
        defaultValue: String = "",
        onPositive: (String) -> Unit,
        onNegative: (() -> Unit)? = null,
        cancelable: Boolean = false
    ) {
        val padPx = DimensionUtils.dpToPx(context, 16)
        val editText = EditText(context).apply {
            setText(defaultValue)
            setPadding(padPx, padPx, padPx, padPx)
        }
        AlertDialog.Builder(context)
            .setMessage(message)
            .setView(editText)
            .setPositiveButton(R.string.confirm) { _, _ ->
                onPositive(
                    editText.text?.toString().orEmpty()
                )
            }
            .apply {
                if (onNegative != null) setNegativeButton(R.string.cancel) { _, _ -> onNegative() }
            }
            .setCancelable(cancelable)
            .show()
    }

    /**
     * WebView의 JS alert 전용 공용 다이얼로그.
     */
    fun showJsAlert(
        context: Context,
        message: String,
        onConfirm: () -> Unit,
        cancelable: Boolean = false
    ) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(R.string.confirm) { _, _ -> onConfirm() }
            .setCancelable(cancelable)
            .show()
    }

    /**
     * WebView의 JS confirm 전용 공용 다이얼로그.
     */
    fun showJsConfirm(
        context: Context,
        message: String,
        onConfirm: () -> Unit,
        onCancel: () -> Unit,
        cancelable: Boolean = false
    ) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(R.string.confirm) { _, _ -> onConfirm() }
            .setNegativeButton(R.string.cancel) { _, _ -> onCancel() }
            .setCancelable(cancelable)
            .show()
    }

    /**
     * 긴 로그/스택트레이스 확인용 커스텀 뷰 다이얼로그.
     * - monospace + selectable + 넓은 영역으로 가독성 개선
     */
    fun showLogViewer(
        context: Context,
        title: CharSequence,
        meta: CharSequence,
        body: CharSequence
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_log_viewer, null, false)
        view.findViewById<TextView>(R.id.tv_log_meta).text = meta
        view.findViewById<TextView>(R.id.tv_log_body).text = body

        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(view)
            .setPositiveButton(R.string.confirm, null)
            .setCancelable(true)
            .show()
    }
}
