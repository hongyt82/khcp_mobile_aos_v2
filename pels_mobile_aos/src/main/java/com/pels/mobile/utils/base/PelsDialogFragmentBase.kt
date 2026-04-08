package com.pels.mobile.utils.base

import android.R
import android.app.Dialog
import android.os.Bundle
import android.view.Gravity
import android.view.Window
import androidx.fragment.app.DialogFragment
import com.pels.mobile.utils.config.PelsAppLog
import com.pels.mobile.utils.config.PelsLogTags
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup

/**
 * DialogFragment 공용 추상 베이스.
 * 필수 다이얼로그 동작(타이틀 비표시, 윈도우 기본 설정)을 제공하고,
 * 하위 클래스는 [onSetupWindow] 등으로 상세를 구현한다.
 *
 * **GC·메모리 해제**
 * - [onDestroyView] / [onDestroy] 에서 [PelsLogTags.GC_CLEANUP] 로그로 해제 시점을 남긴다.
 * - 하위에서 binding 보유 시 [onDestroyView]에서 반드시 _binding = null 처리 (뷰 참조 해제).
 * - 정적 참조를 가진 DialogFragment는 [PelsFragmentStaticRefReleasable] 구현 후
 *   [onDetach]/[onDestroy]에서 [PelsFragmentCleanup] 호출로 공용 프레임 사용 가능.
 */
abstract class PelsDialogFragmentBase : DialogFragment() {

    private val gcTag: String get() = PelsLogTags.GC_CLEANUP

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        return dialog
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.let { window ->
            onSetupWindow(window)
        }
    }

    override fun onDestroyView() {
        PelsAppLog.d(gcTag, "[onDestroyView] dialogFragment=${javaClass.simpleName}")
        super.onDestroyView()
    }

    override fun onDestroy() {
        PelsAppLog.d(gcTag, "[onDestroy] dialogFragment=${javaClass.simpleName}")
        super.onDestroy()
        PelsFragmentCleanup.onDestroy(this)
    }

    override fun onDetach() {
        super.onDetach()
        PelsFragmentCleanup.onDetach(this)
    }

    /**
     * 다이얼로그 윈도우 레이아웃·배경 등 설정.
     * 기본: 가로 90%(최소 320dp), 세로 최대 85%, 중앙 정렬, 흰 배경.
     * 하위에서 오버라이드하여 키보드 대응 등 추가 가능.
     */
    protected open fun onSetupWindow(window: Window) {
        val dm = resources.displayMetrics
        val width = (dm.widthPixels * 0.9f).toInt().coerceAtLeast(320)
        val maxHeight = (dm.heightPixels * 0.85f).toInt()
        window.setLayout(width, maxHeight)
        window.setGravity(Gravity.CENTER)
        window.setBackgroundDrawableResource(R.color.white)
    }
}
