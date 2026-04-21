package com.pels.mobile.test

import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.appcompat.widget.Toolbar
import androidx.core.view.WindowCompat
import com.pels.mobile.R
import com.pels.mobile.frame.base.PelsBaseActivity

/**
 * 테스트 전용 Activity 베이스.
 * 테스트 화면은 edge-to-edge/인셋 보정 정책이 일반 화면과 달라서,
 * 테스트 전용으로 시스템 창 영역을 명시적으로 OS 기본 동작(fitsSystemWindows)으로 처리한다.
 *
 * - `setDecorFitsSystemWindows(true)` 로 시스템바(상/하단) 영역을 자동 회피
 * - `PelsBaseActivity`의 systemBars 패딩 보정/edge-to-edge StatusBar 적용은 비활성화
 *
 * 툴바 공통 설정: [setupTestToolbar] 로 setSupportActionBar + 업 버튼·타이틀을 한 번에 적용.
 */
abstract class PelsTestBaseActivity : PelsBaseActivity() {

    /** 테스트 화면은 레이아웃이 시스템바 영역을 침범하지 않게 OS 기본 처리로 통일한다. */
    override fun applySystemWindowInsetsToRoot() = Unit

    /** 테스트 화면 상단 Bar(상태바) 색상: lime 계열로 통일. */
    override fun applyStatusBarStyle() {
        // 테스트 화면은 decorFitsSystemWindows(true) 정책을 유지해야 하므로,
        // edge-to-edge로 전환하는 유틸을 사용하지 않고 window.statusBarColor로만 적용한다.
        val color = ContextCompat.getColor(this, R.color.pels_lime_500)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = true // 밝은 배경 → 검정 아이콘
        @Suppress("DEPRECATION")
        window.statusBarColor = color
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // super.onCreate 내부에서 onActivityCreate(setContentView)가 실행되므로,
        // 그 전에 decorFitsSystemWindows(true)를 적용해야 툴바가 status bar 아래로 깔리지 않는다.
        WindowCompat.setDecorFitsSystemWindows(window, true)
        super.onCreate(savedInstanceState)
    }

    /**
     * 테스트 화면 공용 툴바 설정.
     * setSupportActionBar(toolbar) 및 업 버튼 표시를 적용하고, [title] 이 있으면 설정.
     * [onSupportNavigateUp] override 시 업 버튼 동작 가능.
     */
    protected fun setupTestToolbar(toolbar: Toolbar, title: CharSequence? = null) {
        // ActionBar(툴바) 배경색을 테스트 전용 lime으로 통일
        val bg = ContextCompat.getColor(this, R.color.pels_lime_500)
        val fg = ContextCompat.getColor(this, R.color.black)
        toolbar.setBackgroundColor(bg)
        toolbar.setTitleTextColor(fg)

        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            if (title != null) this.title = title
        }
        // 업 버튼 아이콘도 밝은 배경에서 보이도록 검정으로 틴트
        toolbar.navigationIcon?.setTint(fg)
    }
}
