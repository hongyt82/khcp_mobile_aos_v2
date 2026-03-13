package com.pels.mobile.db

import android.content.Context
import com.pels.mobile.datas.ExamItem
import com.pels.mobile.db.dao.ExamItemDao
import java.io.File

class DocumentRepository(
    private val context: Context,
    private val db: PELSDatabase
) {

    private val examDao = ExamItemDao(db.writableDatabase)

    fun downloadDocument(
        item: ExamItem,
        pdfBytes: ByteArray
    ) {

        val dir = File(
            context.filesDir,
            "documents/${item.TST_UNQ_KY_VAL}"
        )

        if (!dir.exists()) dir.mkdirs()

        val pdfFile = File(dir, "main.pdf")

        pdfFile.writeBytes(pdfBytes)

        examDao.insert(item)
    }

    fun startDocument(tstKey: Int) {

        examDao.updateStatus(
            tstKey,
            "PROGRESS"
        )
    }

    fun completeDocument(tstKey: Int) {

        examDao.updateStatus(
            tstKey,
            "COMPLETE"
        )
    }
}