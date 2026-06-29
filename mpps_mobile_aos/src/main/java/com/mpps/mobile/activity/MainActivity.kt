package com.mpps.mobile.activity

import android.app.AlertDialog
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.core.view.doOnLayout
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.mpps.mobile.databinding.ActivityMainBinding
import com.mpps.mobile.R
import com.mpps.mobile.frame.model.MppsMenuType
import com.mpps.mobile.frame.utils.ImeUtils
import com.mpps.mobile.network.NetworkMonitor
import com.mpps.mobile.network.SendQueueManager
import com.mpps.mobile.viewmodel.MainViewModel

class MainActivity : AppCompatActivity(){
    private lateinit var binding : ActivityMainBinding
    private lateinit var viewModel: MainViewModel
    private lateinit var networkMonitor: NetworkMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)
        viewModel = ViewModelProvider(this).get(MainViewModel::class.java)
        binding.viewModel = viewModel
        binding.lifecycleOwner = this

        SendQueueManager.getInstance(this)

        loadTabList()

        networkMonitor = NetworkMonitor(this)
        networkMonitor.register()

        binding.root.doOnLayout { view ->
            updateGridColumns(view.width)
        }


        viewModel.eventMenuInTopbar.observe(this) {
            if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                ImeUtils.hideKeyboard(this)
                binding.drawerLayout.openDrawer(GravityCompat.START)
            }
        }

        viewModel.currentMenu.observe(this) { menuType->

            menuType?.let {
                val title = when (menuType) {
                    MppsMenuType.NOTICE -> getString(R.string.menu_notice)
                    MppsMenuType.Improvement -> getString(R.string.menu_improvement)
                    MppsMenuType.Archive -> getString(R.string.menu_archive)
                    MppsMenuType.PeriodicInspect -> getString(R.string.menu_periodic_inspect)
                    MppsMenuType.PeriodicResult -> getString(R.string.menu_periodic_result)
                    MppsMenuType.InspectionA -> getString(R.string.menu_inspection_a)
                    MppsMenuType.InspectionB -> getString(R.string.menu_inspection_b)
                    else -> ""
                }

                viewModel.setHeaderTitle(title)
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            }
        }

//        onBackPressedDispatcher.addCallback(this) {
//            /showDialogAskFinish()
//        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        binding.root.doOnLayout {
            val width = dpToPx(newConfig.screenWidthDp)
            Log.d("Main", "onConfigurationChanged: ${newConfig.orientation} screenWidthDp=${newConfig.screenWidthDp} width=${width}")
            updateGridColumns( width)
        }
    }

    private fun Context.dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    override fun onDestroy() {
        super.onDestroy()
        networkMonitor.unregister()
    }

    fun loadTabList(){
        //val tabList = supportFragmentManager.findFragmentById(R.id.containerFragment) as TabLayoutFragment
    }

    fun updateGridColumns(screenWidth: Int) {
        //val tabList = supportFragmentManager.findFragmentById(R.id.containerFragment) as TabLayoutFragment
        //tabList.updateGridColumns(screenWidth)
    }

    fun showDialogAskFinish(){
        val dialog = AlertDialog.Builder(this)
            .setTitle("알림")
            .setMessage("프로그램을 종료하겠습니까?")
            .setPositiveButton("확인") { _, _ ->
                finish()
            }
            .setNegativeButton("취소", null)
            .create()
        dialog.show()
    }
}