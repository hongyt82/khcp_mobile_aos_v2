package com.pels.mobile.fragments.menu

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.pels.mobile.R
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.screen.PelsScreenOrientation
import com.pels.mobile.screen.PelsScreenOrientationController

/**
 * 현재 작업 정보 화면
 *
 * 이 Fragment 가 표시될 때는 화면을 세로(PORTRAIT)로 고정하고,
 * 벗어날 때는 Activity 기본 방향으로 복원한다.
 */
class PelsWorkInfoFragment : Fragment(), PelsFragmentStaticRefReleasable {

    companion object {
        @Volatile
        private var instance: PelsWorkInfoFragment? = null
        fun getInstance(): PelsWorkInfoFragment =
            instance ?: synchronized(this) { instance ?: PelsWorkInfoFragment().also { instance = it } }
        /** @deprecated Use getInstance() for singleton. Kept for API compatibility. */
        @JvmStatic
        fun newInstance(): PelsWorkInfoFragment = getInstance()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_work_info, container, false)
    }

    override fun onResume() {
        super.onResume()
        (activity as? PelsScreenOrientationController)
            ?.lockOrientation(PelsScreenOrientation.PORTRAIT)
    }

    override fun onPause() {
        super.onPause()
        (activity as? PelsScreenOrientationController)
            ?.restoreDefaultOrientation()
    }

    override fun releaseStaticRefOnDestroy() {
        if (instance === this) instance = null
    }

    override fun releaseStaticRefOnDetach(isRemoving: Boolean) {
        if (isRemoving) instance = null
    }

    override fun onDetach() {
        super.onDetach()
        PelsFragmentCleanup.onDetach(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        PelsFragmentCleanup.onDestroy(this)
    }
}
