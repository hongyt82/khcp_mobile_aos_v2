package com.pels.mobile.frame.utils

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * IME(키보드) 표시 시 특정 컨테이너(ViewGroup 포함)를 위로 이동(translationY)시켜
 * anchor 뷰(예: 버튼)가 키보드에 가려지지 않도록 한다.
 *
 * - 레이아웃 배치는 유지하고, 필요한 경우에만 translationY로 보정한다.
 * - systemBars(상단/하단 내비게이션)는 별도 처리(예: BaseActivity)하고, 여기서는 IME만 고려한다.
 */
object PelsKeyboardAvoidance {

    /**
     * @param container IME 표시 시 위로 올릴 컨테이너 뷰 (예: 폼 전체 컨테이너)
     * @param anchor    키보드 위로 노출되어야 하는 기준 뷰 (예: 로그인 버튼)
     * @param root      화면 좌표 계산 기준 루트 (보통 binding.root)
     * @param marginDp  anchor와 키보드 사이 여유( dp )
     */
    @JvmStatic
    fun attachTranslation(
        container: View,
        anchor: View,
        root: View,
        marginDp: Float = 16f
    ) {
        val marginPx = (marginDp * container.resources.displayMetrics.density).toInt()

        // root에 이미 insets listener가 붙어 있어도 충돌을 피하기 위해 container에 listener를 단다.
        ViewCompat.setOnApplyWindowInsetsListener(container) { _, insets ->
            val imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            if (!imeVisible) {
                container.translationY = 0f
                return@setOnApplyWindowInsetsListener insets
            }

            val imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            container.post {
                val rootLoc = IntArray(2)
                root.getLocationOnScreen(rootLoc)
                val rootTop = rootLoc[1]
                val keyboardTopOnScreen = rootTop + root.height - imeBottom

                val anchorLoc = IntArray(2)
                anchor.getLocationOnScreen(anchorLoc)
                val anchorBottomOnScreen = anchorLoc[1] + anchor.height

                val shift = (anchorBottomOnScreen + marginPx) - keyboardTopOnScreen
                container.translationY = if (shift > 0) -shift.toFloat() else 0f
            }

            insets
        }

        ViewCompat.requestApplyInsets(container)
    }
}

