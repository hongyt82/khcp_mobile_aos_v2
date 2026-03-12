package com.procedure.mobile.activity

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.GridView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.zxing.integration.android.IntentIntegrator
import com.procedure.mobile.R
import com.procedure.mobile.adapter.FormListItemAdapter
import com.procedure.mobile.data.parseJsonFormList
import com.procedure.mobile.databinding.ActivityListFormNoteNewBinding
import com.procedure.mobile.isPhone
import com.procedure.mobile.network.baseUrl
import com.procedure.mobile.network.createRetrofitService
import com.procedure.mobile.showMessageDialog
import kotlinx.coroutines.launch

class ListFormNoteNewActivity : AppCompatActivity() {
    private lateinit var binding : ActivityListFormNoteNewBinding
    private lateinit var viewModel: ListFormNoteNewViewModel


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this).get(ListFormNoteNewViewModel::class.java)
        viewModel.context = this

        binding = DataBindingUtil.setContentView(this, R.layout.activity_list_form_note_new)
        binding.viewModel = viewModel
        binding.lifecycleOwner = this

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        val title = intent.getStringExtra("TITLE")

        supportActionBar?.title = title ?: "신규 점검지 양식 선택"

        val width = resources.displayMetrics.widthPixels

        if (isPhone) {
            binding.gridView.numColumns = 1
        } else if (width > 1800) {
            binding.gridView.numColumns = 3
        } else if (width > 1200) {
            binding.gridView.numColumns = 2
        } else {
            binding.gridView.numColumns = 1
        }

        getData()
    }

    fun getData() {
        val service = createRetrofitService()

        lifecycleScope.launch {
            try {
                val xmlData = service.getFormPDFList()

                viewModel.items = parseJsonFormList(xmlData)

                val gridView: GridView = findViewById(R.id.gridView)

                val adapter = FormListItemAdapter(this@ListFormNoteNewActivity, viewModel.items)
                gridView.adapter = adapter

                gridView.setOnItemClickListener { _, _, position, _ ->
                    if (!viewModel.items[position].OZD_FNAME1.isEmpty()) {
                        val fileNames = listOfNotNull(
                            baseUrl + "ozd/pdf.ozd",
                            baseUrl + "upload/" + viewModel.items[position].ATFL_PHCL_NM
                        )

                        val externalStorageVolumes =
                            ContextCompat.getExternalFilesDirs(applicationContext, null)
                        val primaryExternalStorage = externalStorageVolumes[0]

//                        downloadFiles2(
//                            fileNames,
//                            fileNames.map { "$primaryExternalStorage/${it.substringAfterLast("/")}" },
//                            this@ListFormNoteNewActivity
//                        ) {
//                            val intent =
//                                Intent()
//
//                            intent.putExtra(
//                                "FILES",
//                                DocItemData(
//                                    items[position].FRM_UNQ_KY_VAL,
//                                    -99,
//                                    "",
//                                    fileNames.map { it.substringAfterLast("/") },
//                                    -1,
//                                    items[position].ATFL_PHCL_NM.substringAfterLast("/")
//                                ),
//                            )
//
//                            setResult(RESULT_OK, intent)
//                            finish()
//
//                        }

                    } else {
                        val fileNames = listOfNotNull(
                            baseUrl + "ozd/pdf.ozd",
                            baseUrl + "upload/" + viewModel.items[position].ATFL_PHCL_NM
                        )

                        val externalStorageVolumes =
                            ContextCompat.getExternalFilesDirs(applicationContext, null)
                        val primaryExternalStorage = externalStorageVolumes[0]

//                        downloadFiles2(
//                            fileNames,
//                            fileNames.map { "$primaryExternalStorage/${it.substringAfterLast("/")}" },
//                            this@ListFormNoteNewActivity
//                        ) {
//                            val intent = Intent()
//
//                            intent.putExtra("TST_UNQ_KY_VAL", items[position].FRM_UNQ_KY_VAL)
//                            intent.putExtra("fileNames",
//                                fileNames.map { it.substringAfterLast("/") }
//                                    .toMutableList() as ArrayList<String>
//                            )
//                            intent.putExtra("originFileSize", fileNames.size)
//                            intent.putExtra(
//                                "PDF",
//                                items[position].ATFL_PHCL_NM.substringAfterLast("/")
//                            )
//
//                            setResult(RESULT_OK, intent)
//                            finish()
//                        }
                    }
                    return@setOnItemClickListener
                }
            } catch (e: Exception) {
                showMessageDialog(
                    this@ListFormNoteNewActivity,
                    "오류",
                    "데이터를 불러오는데 실패했습니다."
                )
            }
        }
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == IntentIntegrator.REQUEST_CODE && resultCode == RESULT_OK) {
            val didChange = data?.getBooleanExtra("CHANGED", false)

            setResult(RESULT_OK, intent)
            finish()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    fun showLoading() {
        runOnUiThread {
            binding.progressOverlay.visibility = View.VISIBLE
        }
    }

    fun hideLoading() {
        runOnUiThread {
            binding.progressOverlay.visibility = View.GONE
        }
    }
}
