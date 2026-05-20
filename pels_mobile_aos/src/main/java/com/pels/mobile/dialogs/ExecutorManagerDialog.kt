package com.pels.mobile.dialogs

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.pels.mobile.R
import com.pels.mobile.adapters.ExecutorAdapter
import com.pels.mobile.datas.EXECUTOR
import com.pels.mobile.datas.EXECUTOR_MAIN
import com.pels.mobile.manager.DOFileManager
import okhttp3.internal.notifyAll

class ExecutorManagerDialog (
    context: Context,
    private val userInfo: EXECUTOR,
    private val onSelect: (EXECUTOR) -> Unit
) : Dialog(context) {

    private lateinit var adapter: ExecutorAdapter
    private val list: MutableList<EXECUTOR> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_mang_executor)

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        val btnAdd = findViewById<Button>(R.id.btnAdd)
        val btnOk = findViewById<Button>(R.id.btnOk)
        val btnClose = findViewById<Button>(R.id.btnClose)

        window?.setBackgroundDrawableResource(android.R.color.transparent)

        initRecyclerView(recyclerView)

        // 추가
        btnAdd.setOnClickListener {
            showInputDialog(context) { name ->
                val newItem = EXECUTOR(
                    id = null,
                    CHCK_SNO = userInfo.CHCK_SNO,
                    PWPL_ID = userInfo.PWPL_ID,
                    name = name,
                    executor_id = System.currentTimeMillis()
                )
                DOFileManager.getInstance().insertExecutor(newItem)
                adapter.addItem(newItem)
            }
        }

        // 선택
        btnOk.setOnClickListener {
            val selected = adapter.getSelected()
            if (selected != null) {
                val em = EXECUTOR_MAIN(
                    CHCK_SNO = userInfo.CHCK_SNO,
                    PWPL_ID = userInfo.PWPL_ID,
                    executor_id = selected.executor_id
                )
                DOFileManager.getInstance().setExecutorMain(em)
                onSelect(selected)
                dismiss()
            } else {
                Toast.makeText(context, "선택하세요", Toast.LENGTH_SHORT).show()
            }
        }

        // 취소
        btnClose.setOnClickListener {
            dismiss()
        }

        adapter.listenerDelete = { pos ->
            val delItem = adapter.getItem(pos)
            delItem?.let {
                if (pos == adapter.selectedPosition) {
                    adapter.selectedPosition = 0
                }
                DOFileManager.getInstance().deleteExecutor(delItem)
                adapter.deleteItem(delItem)
            }
        }
    }

    private fun initUserList(userInfo: EXECUTOR){
        list.add(userInfo)
        list.addAll(DOFileManager.getInstance().getExecutorList(userInfo.CHCK_SNO, userInfo.PWPL_ID))
    }

    private fun initRecyclerView(recyclerView: RecyclerView) {
        initUserList(userInfo)
        adapter = ExecutorAdapter(list)
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter

        val selUser = DOFileManager.getInstance().getExecutorMain(userInfo.CHCK_SNO, userInfo.PWPL_ID)
        if (selUser == null) {
            adapter.setSelected(0)
        }else{
            adapter.setSelectedByExecutorId(selUser.executor_id)
        }
    }


    private fun showInputDialog(context: Context, onResult: (String) -> Unit) {
        ExecutorInuptNameDialog(context) { name ->
            onResult(name)
        }.show()
    }
}