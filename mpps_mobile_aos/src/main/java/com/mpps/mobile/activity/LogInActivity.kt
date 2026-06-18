package com.mpps.mobile.activity

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mpps.mobile.databinding.ActivityLoginBinding
import com.mpps.mobile.adapter.AccountAdapter
import com.mpps.mobile.grantExternalStoragePermission
import com.mpps.mobile.isPhone
import com.mpps.mobile.network.baseUrl
import com.mpps.mobile.onRequestPermissionsResultCustom
import com.mpps.mobile.R
import com.mpps.mobile.data.AccountStorage
import com.mpps.mobile.dialog.LoadingDialogManager
import com.mpps.mobile.network.repository.LoginRepository
import com.mpps.mobile.network.createLogInRetrofitService
import com.mpps.mobile.showMessage
import com.mpps.mobile.toast
import com.mpps.mobile.viewmodel.LoginViewModel
import com.mpps.mobile.viewmodel.LoginViewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class LogInActivity : AppCompatActivity() {
    private lateinit var binding : ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels {
        LoginViewModelFactory(
            LoginRepository(
                createLogInRetrofitService(),
                AccountStorage(applicationContext)
            )
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = DataBindingUtil.setContentView(this, R.layout.activity_login)
        binding.viewModel = viewModel
        binding.lifecycleOwner = this

        viewModel.init()

        supportActionBar?.hide()
        supportActionBar.let {
            it?.elevation = 0F
        }

        val version = packageManager.getPackageInfo(packageName, 0).versionName
        viewModel.versionText.postValue("ver. $version")

        val screenSizeType =
            this.resources.configuration.screenLayout and Configuration.SCREENLAYOUT_SIZE_MASK

        if (!(screenSizeType == Configuration.SCREENLAYOUT_SIZE_LARGE || screenSizeType == Configuration.SCREENLAYOUT_SIZE_XLARGE)) {
            isPhone = true
        }

        setupObservers()

        grantExternalStoragePermission(this)
        checkExternalFiles()
    }

    private fun setupObservers(){
        viewModel.showToastEvent.observe(this) {
            toast(it)
        }

        viewModel.loginSuccessEvent.observe(this) {
            LoadingDialogManager.hide()
            startMainActivity()
        }

        viewModel.loginFailEvent.observe(this) {
            LoadingDialogManager.hide()
            showMessage("로그인 실패", it)
        }

        viewModel.showAccountSelectEvent.observe(this) { accounts ->
            accounts?.let {
                showCustomAccountSelectionDialog(this, it){ account ->
                    viewModel.sabunText.value = account
                }
            }
        }

        viewModel.showLoadingDialog.observe(this) { show ->
            if (show) LoadingDialogManager.show(this, "로그인 중입니다...")
            else LoadingDialogManager.hide()
        }
    }

    private fun startMainActivity() {
        val intent = android.content.Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    fun showCustomAccountSelectionDialog(
        context: Context,
        accounts: List<String>,
        onAccountSelected: (String) -> Unit
    ) {
        val dialogView =
            LayoutInflater.from(context).inflate(R.layout.dialog_account_selection, null)
        val recyclerView = dialogView.findViewById<RecyclerView>(R.id.account_recycler_view)

        lateinit var dialog: AlertDialog

        val adapter = AccountAdapter(accounts) { selectedAccount ->
            onAccountSelected(selectedAccount)
            dialog.dismiss()
        }
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(context)

        val dividerItemDecoration =
            DividerItemDecoration(recyclerView.context, LinearLayoutManager.VERTICAL)
        recyclerView.addItemDecoration(dividerItemDecoration)

        dialog = AlertDialog.Builder(context)
            .setTitle("계정 선택")
            .setView(dialogView)
            .create()

        dialog.setOnShowListener {
            val window = dialog.window
            window?.setLayout(600, WindowManager.LayoutParams.WRAP_CONTENT)
        }

        dialog.show()
    }

    private fun checkExternalFiles() {
        val externalStorageVolumes = ContextCompat.getExternalFilesDirs(applicationContext, null)
        val primaryExternalStorage = externalStorageVolumes[0]

        val source = "resources/assets/js/gfn.js";

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val file = File(primaryExternalStorage, "gfn.js")

                val client = OkHttpClient()
                val request =
                    Request.Builder().url("${baseUrl}$source").build()
                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    val fos = FileOutputStream(file)
                    fos.write(response.body?.bytes())
                    fos.close()
                } else {
                    Log.e("DAON download", "gfn.js 파일 다운로드 실패")
                }
            } catch (e: Exception) {
                Log.e("DAON download", e.toString())
            }
        }

        /*
        *  오래된 파일 삭제
        */
//        try {
//            val files = primaryExternalStorage.listFiles()
//            if (files != null) {
//                for (file in files) {
//                    if (file.name.endsWith(".ozd") || file.name.endsWith(".pdf")) {
//                        file.delete()
//                    }
//                }
//            }
//        } catch (e: Exception) {
//            Toast.makeText(applicationContext, "오래된 파일 삭제 실패", Toast.LENGTH_SHORT).show()
//        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        onRequestPermissionsResultCustom(requestCode, permissions, grantResults)
    }


}