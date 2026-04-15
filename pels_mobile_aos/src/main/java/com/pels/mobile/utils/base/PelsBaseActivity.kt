package com.pels.mobile.utils.base

import android.R
import android.os.Bundle
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.pels.mobile.utils.screen.PelsScreenOrientation
import com.pels.mobile.utils.PelsStatusBarUtil

/**
 * 앱 내 모든 Activity의 공통 동작을 담당하는 추상 베이스 클래스.
 * - 세로 방향 고정 (Portrait)
 * - Status Bar 스타일 적용 (파란 배경, 흰색 아이콘)
 * - 시스템 창 영역 비침범: 상단 Notification·하단 네비게이션 바를 침범하지 않도록
 *   루트 뷰에 시스템 윈도우 인셋을 적용 (API 35+ edge-to-edge 대응 포함).
 * - 라이프사이클 훅: 하위에서 [onActivityCreate], [onActivityStart], [onActivityResume] 등만 override 하면
 *   해당 시점 로직을 바로 넣을 수 있음. super 호출은 베이스에서 처리.
 *
 * 사용 예:
 * - [onActivityCreate]: super.onCreate() 직후, 레이아웃·바인딩·초기화 (onCreate 대신 여기만 써도 됨)
 * - [onActivityStart]: 포그라운드 진입 직후 (세션 만료 체크 등)
 * - [onActivityResume]: 사용자 상호작용 직전 (활동 시각 갱신 등)
 * - [onActivityPause] / [onActivityStop] / [onActivityDestroy]: 정리·해제
 */
abstract class PelsBaseActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyPortraitOrientation()
        onActivityCreate(savedInstanceState)
        applyStatusBarStyle()
        applySystemWindowInsetsToRoot()
    }

    /**
     * 루트 콘텐츠 뷰에 시스템 바(상단 상태바·하단 네비게이션 바) 인셋을 패딩으로 공용 적용하여
     * 콘텐츠가 시스템 영역을 침범하지 않도록 한다.
     *
     * - `fitsSystemWindows`만으로는 기기/버전/edge-to-edge 설정에 따라 하단이 잘려 보이는 케이스가 있어,
     *   루트에 직접 systemBars 패딩을 적용하는 방식으로 통일한다.
     * - IME(키보드) 인셋은 화면별(예: Login)에서 별도 처리한다.
     * - 하위에서 [override][applySystemWindowInsetsToRoot] 하여 비활성화 가능.
     */
    protected open fun applySystemWindowInsetsToRoot() {
        val content = window.decorView.findViewById<ViewGroup>(R.id.content)
        val root = content.getChildAt(0) ?: return
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    override fun onStart() {
        super.onStart()
        onActivityStart()
    }

    override fun onResume() {
        super.onResume()
        onActivityResume()
    }

    override fun onPause() {
        onActivityPause()
        super.onPause()
    }

    override fun onStop() {
        onActivityStop()
        super.onStop()
    }

    override fun onDestroy() {
        onActivityDestroy()
        super.onDestroy()
    }

    // ---------- 라이프사이클 훅 (필요한 것만 override) ----------

    /**
     * [onCreate] 마지막에 호출. 레이아웃·바인딩·초기화를 여기서 하면 됨.
     * 기존처럼 [onCreate]를 override 하고 [super.onCreate] 후 처리해도 됨.
     */
    protected open fun onActivityCreate(savedInstanceState: Bundle?) {}

    /** [onStart] 직후 호출. 포그라운드 진입 시 처리 (예: 세션 만료 체크) */
    protected open fun onActivityStart() {}

    /** [onResume] 직후 호출. 화면 표시 직전 처리 (예: 활동 시각 갱신) */
    protected open fun onActivityResume() {}

    /** [onPause] 직전 호출. 화면 이탈 직전 정리 */
    protected open fun onActivityPause() {}

    /** [onStop] 직전 호출. 비가시화 직전 정리 */
    protected open fun onActivityStop() {}

    /** [onDestroy] 직전 호출. 리소스 해제 등 */
    protected open fun onActivityDestroy() {}

    // ---------- 공통 설정 (필요 시 하위에서 override) ----------

    /**
     * 세로 방향으로 고정. 필요 시 하위 클래스에서 override하여 비활성화 가능.
     */
    protected open fun applyPortraitOrientation() {
        //PelsScreenOrientation.applyPortrait(this)
    }

    /**
     * Status Bar 메인 스타일 적용 (배경색·아이콘). 필요 시 하위 클래스에서 override 가능.
     */
    protected open fun applyStatusBarStyle() {
        PelsStatusBarUtil.applyMainStyle(this)
    }
}
