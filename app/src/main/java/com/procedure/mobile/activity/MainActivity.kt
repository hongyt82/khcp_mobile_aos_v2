package com.procedure.mobile.activity

import android.app.AlertDialog
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.doOnLayout
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.procedure.mobile.R
import com.procedure.mobile.network.NetworkMonitor
import com.procedure.mobile.databinding.ActivityMainBinding
import com.procedure.mobile.fragment.tab_layout.TabLayoutFragment
import com.procedure.mobile.network.SendQueueManager

class MainActivity : AppCompatActivity(){
    private lateinit var binding : ActivityMainBinding
    private lateinit var model: MainViewModel
    private lateinit var networkMonitor: NetworkMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)
        model = ViewModelProvider(this).get(MainViewModel::class.java)
        binding.viewModel = model
        binding.lifecycleOwner = this

        SendQueueManager.getInstance(this)

        loadTabList()

        networkMonitor = NetworkMonitor(this)

        networkMonitor.register()

        binding.root.doOnLayout { view ->
            updateGridColumns(view.width)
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
        val tabList = supportFragmentManager.findFragmentById(R.id.containerFragment) as TabLayoutFragment
    }

    fun updateGridColumns(screenWidth: Int) {
        val tabList = supportFragmentManager.findFragmentById(R.id.containerFragment) as TabLayoutFragment
        tabList.updateGridColumns(screenWidth)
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