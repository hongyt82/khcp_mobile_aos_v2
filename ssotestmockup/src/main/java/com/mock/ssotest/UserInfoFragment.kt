package com.mock.ssotest

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.LayoutInflater
import android.widget.TextView
import androidx.fragment.app.Fragment

/**
 * Fragment 에서 MPortalInstanceStore.getUserInfo() 를 가져오는 형태 예시.
 *
 * - onCreate/onViewCreated/onResume 같은 라이프사이클에서도 조회 가능
 * - 별도 함수(이벤트/콜백 등)에서도 조회 가능
 *
 * 주의: 이 Fragment 는 예시용이며, 실제 화면에 붙이려면 Activity 에서 add/replace 해주면 됨.
 */
class UserInfoFragment : Fragment() {

    private var tv: TextView? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return TextView(requireContext()).also {
            it.text = buildUserInfoText("onCreateView")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 예시 1) onCreate 에서 Store 조회
        buildUserInfoText("onCreate")
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tv = view as TextView
        // 예시 2) onViewCreated 에서 Store 조회 후 출력
        tv?.text = buildUserInfoText("onViewCreated")
    }

    override fun onResume() {
        super.onResume()
        // 예시 3) onResume 에서 Store 재조회 후 출력
        tv?.text = buildUserInfoText("onResume")
    }

    // 예시 4) 특정 함수(버튼/네트워크/콜백 등)에서 Store 조회 후 UI 갱신
    fun refreshFromAnywhere() {
        tv?.text = buildUserInfoText("refreshFromAnywhere")
    }

    private fun buildUserInfoText(tag: String): String {
        val userInfo = MPortalInstanceStore.getUserInfo()
        return buildString {
            appendLine("=== UserInfoFragment/$tag ===")
            appendLine("=== getUserInfo() ===")
            if (userInfo != null) {
                appendLine("userInfo: EXISTS")
                appendLine(userInfo.toInstanceInfoText())
            } else {
                appendLine("userInfo: NULL")
            }
            appendLine()
            appendLine("=== displayText(snapshot) ===")
            append(MPortalInstanceStore.getDisplayText() ?: "(no snapshot)")
        }
    }
}

