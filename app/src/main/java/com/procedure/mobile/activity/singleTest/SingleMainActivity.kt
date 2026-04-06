package com.procedure.mobile.activity.singleTest

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.procedure.mobile.R
import com.procedure.mobile.network.NetworkMonitor
import com.procedure.mobile.databinding.ActivitySingleMainBinding
import com.procedure.mobile.fragment.PdfViewerFragment
import com.procedure.mobile.fragment.single_pdf_view.SingleTabLayoutFragment
import com.procedure.mobile.network.SendQueueManager

class SingleMainActivity : AppCompatActivity(){
    private lateinit var binding : ActivitySingleMainBinding
    private lateinit var model: SingleMainViewModel
    private lateinit var networkMonitor: NetworkMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = DataBindingUtil.setContentView(this, R.layout.activity_single_main)
        model = ViewModelProvider(this).get(SingleMainViewModel::class.java)
        binding.viewModel = model
        binding.lifecycleOwner = this

        SendQueueManager.getInstance(this)

        //loadDocument()
        loadTabDocument()

        networkMonitor = NetworkMonitor(this)

        networkMonitor.register()
    }

    override fun onDestroy() {
        super.onDestroy()
        networkMonitor.unregister()
    }

    fun loadDocument(){
        val pdfViewerFragment = supportFragmentManager.findFragmentById(R.id.containerFragment) as PdfViewerFragment

        pdfViewerFragment.viewLifecycleOwnerLiveData.observe(this) { viewLifecycleOwner ->
            if (viewLifecycleOwner != null) {
                pdfViewerFragment.loadPdfFileFromAssets(model.pdfPath,
                    model.pdfPassword,
                    model.overlayJsonPath,
                    model.constraintsJsonPath)
            }
        }
    }

    fun loadTabDocument(){
        val tabFragment = supportFragmentManager.findFragmentById(R.id.containerFragment) as SingleTabLayoutFragment
        tabFragment.viewModel.pdfPath = model.pdfPath
        tabFragment.viewModel.pdfPassword = model.pdfPassword
        tabFragment.viewModel.overlayJsonPath = model.overlayJsonPath
        tabFragment.viewModel.constraintsJsonPath = model.constraintsJsonPath
    }
}