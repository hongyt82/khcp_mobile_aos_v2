package com.pels.mobile.views.webview

import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import com.pels.mobile.R

/**
 * WebView 화면에서 자주 함께 사용하는 뷰들을 하나의 프레임 객체로 묶은 구조체.
 *
 * - WebView 본체 + 로딩 ProgressBar + 에러 레이아웃 + 재시도 버튼
 * - 상단 내비게이션 버튼(Back/Forward/Refresh/Home)
 *
 * 레이아웃 규약:
 * - WebView ID           : @id/webView
 * - ProgressBar ID       : @id/progressBar
 * - 에러 레이아웃 ID     : @id/errorView
 * - 에러 메시지 TextView : @id/tvErrorMessage
 * - 에러 사유 TextView   : @id/tvErrorReason (선택)
 * - 재시도 버튼 ID       : @id/btnRetry
 * - 내비 Back 버튼       : @id/btnWebBack
 * - 내비 Forward 버튼    : @id/btnWebPrevious
 * - 내비 Refresh 버튼    : @id/btnWebRefresh
 * - 내비 Home 버튼       : @id/btnWebHome
 *
 * 위 ID 규약을 지키는 한, Fragment/Activity 어디서든
 * `PelsWebViewFrame.fromRoot(view)` 한 줄로 동일한 구조를 재사용할 수 있다.
 */
data class PelsWebViewFrame(
    val webView: PelsWebView,
    val progressBar: ProgressBar,
    val errorView: ViewGroup,
    val tvError: TextView,
    val tvErrorReason: TextView?,
    val btnRetry: Button,
    val btnWebBack: ImageButton,
    val btnWebPrevious: ImageButton,
    val btnWebRefresh: ImageButton,
    val btnWebHome: ImageButton
) {
    companion object {
        fun fromRoot(root: View): PelsWebViewFrame {
            val webView = root.findViewById<PelsWebView>(R.id.webView)
            val progressBar = root.findViewById<ProgressBar>(R.id.progressBar)
            val errorView = root.findViewById<ViewGroup>(R.id.errorView)
            val tvError = root.findViewById<TextView>(R.id.tvErrorMessage)
            val tvErrorReason = root.findViewById<TextView?>(R.id.tvErrorReason)
            val btnRetry = root.findViewById<Button>(R.id.btnRetry)
            val btnWebBack = root.findViewById<ImageButton>(R.id.btnWebBack)
            val btnWebPrevious = root.findViewById<ImageButton>(R.id.btnWebPrevious)
            val btnWebRefresh = root.findViewById<ImageButton>(R.id.btnWebRefresh)
            val btnWebHome = root.findViewById<ImageButton>(R.id.btnWebHome)
            return PelsWebViewFrame(
                webView = webView,
                progressBar = progressBar,
                errorView = errorView,
                tvError = tvError,
                tvErrorReason = tvErrorReason,
                btnRetry = btnRetry,
                btnWebBack = btnWebBack,
                btnWebPrevious = btnWebPrevious,
                btnWebRefresh = btnWebRefresh,
                btnWebHome = btnWebHome
            )
        }
    }
}

