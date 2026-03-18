package com.procedure.mobile.psTest

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import com.procedure.mobile.network.NetworkMonitor
import com.google.android.material.tabs.TabLayout
import com.procedure.mobile.R
import com.procedure.mobile.apiTest.DOMainViewModel
import com.procedure.mobile.apiTest.DOTabLayoutContainerFragment
import com.procedure.mobile.apiTest.TabItem
import com.procedure.mobile.data.GlobalData
import com.procedure.mobile.data.TokenManager
import com.procedure.mobile.databinding.ActivityDoMainBinding
import com.procedure.mobile.psTest.api.PSSendQueueManager

class PSMainActivity : AppCompatActivity() {
    private lateinit var binding : ActivityDoMainBinding
    private lateinit var networkMonitor: NetworkMonitor
    private val viewModel = PSMainViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = DataBindingUtil.setContentView(this, R.layout.activity_do_main)
        binding.lifecycleOwner = this

        networkMonitor = NetworkMonitor(this)
        networkMonitor.register()

        TokenManager.init(this)
        TokenManager.saveTokens(GlobalData.loginInfo?.accessToken ?: "", GlobalData.loginInfo?.refreshToken ?: "")

        PSSendQueueManager.getInstance(this)

        setupObservers()
        setupTabLayout()
        setupAddTabButton()
        setupBackPress()

        viewModel.addTab() // 최초 탭

        PSSendQueueManager.retryAll(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        networkMonitor.unregister()
    }

    // ---------------------------
    // LiveData Observe
    // ---------------------------
    private fun setupObservers() {

        viewModel.tabs.observe(this) { tabs ->
            binding.tabLayout.removeAllTabs()
            tabs.forEachIndexed { index, tab ->
                val tabView = createTabView(tab, index)
                binding.tabLayout.addTab(
                    binding.tabLayout.newTab().setCustomView(tabView),
                    index == viewModel.selectedTabIndex.value
                )
            }
        }

        viewModel.selectedTabIndex.observe(this) { index ->
            showFragment(index)
            binding.tabLayout.getTabAt(index)?.select()
        }
    }

    // ---------------------------
    // TabLayout
    // ---------------------------
    private fun setupTabLayout() {
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                viewModel.selectedTabIndex.value = tab.position
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun setupAddTabButton() {
        binding.btnAddTab.setOnClickListener {
            viewModel.addTab()
        }
    }

    private fun createTabView(tab: PSTabItem, index: Int): View {
        val view = layoutInflater.inflate(R.layout.daon_tab, null)
        val title = view.findViewById<TextView>(R.id.tab_title)
        val close = view.findViewById<ImageButton>(R.id.btn_close_tab)

        title.text = tab.title

        if (index == 0) close.visibility = View.GONE
        close.setOnClickListener {
            viewModel.removeTab(index)
        }
        return view
    }

    // ---------------------------
    // Fragment 처리 (핵심)
    // ---------------------------
    private fun showFragment(index: Int) {
        val tab = viewModel.getTab(index) ?: return
        val fm = supportFragmentManager
        val tx = fm.beginTransaction()

        val tag = tab.id
        var target = fm.findFragmentByTag(tag)

        if (target == null) {
            target = PSTabLayoutContainerFragment.newInstance()
            tx.add(R.id.fragmentContainer, target, tag)
        }

        fm.fragments.forEach {
            if (it == target) tx.show(it)
            else tx.hide(it)
        }

        tx.commitAllowingStateLoss()
    }

    // ---------------------------
    // Back Press
    // ---------------------------
    private fun setupBackPress() {
        onBackPressedDispatcher.addCallback(this) {
            val index = viewModel.selectedTabIndex.value ?: 0
            val fm = supportFragmentManager
            val tab = viewModel.getTab(index) ?: return@addCallback
            val tag = tab.id
            val target = fm.findFragmentByTag(tag) as PSTabLayoutContainerFragment

            if (target.handleBackPressed()) return@addCallback

            if (index == 0) {
                showExitDialog()
            } else {
                showCloseTabDialog(index)
            }
        }
    }

    private fun showCloseTabDialog(index: Int) {
        AlertDialog.Builder(this)
            .setTitle("알림")
            .setMessage("현재 탭을 종료하시겠습니까?")
            .setPositiveButton("확인") { _, _ ->
                viewModel.removeTab(index)
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun showExitDialog() {
        AlertDialog.Builder(this)
            .setTitle("알림")
            .setMessage("프로그램을 종료하시겠습니까?")
            .setPositiveButton("확인") { _, _ -> finish() }
            .setNegativeButton("취소", null)
            .show()
    }
}