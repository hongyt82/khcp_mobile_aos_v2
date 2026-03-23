package com.pels.mobile.db.dao

import android.database.sqlite.SQLiteDatabase
import android.content.ContentValues
import android.database.Cursor


data class UploadItem(
    val id: Long? = null,
    val TST_UNQ_KY_VAL: Long, // 시험 고유키
    val type: String, // DU (문서 업로드), DS (문서상태 업로드)
    val file_path: String?=null, //Overlay.json 파일 경로
    val status: String?=null, // R(준비), F(진행), C(완료), N(아무상태아님)
    val retry_count: Int=0
)


class UploadQueueDao(private val db: SQLiteDatabase) {

    private val TABLE = "upload_queue"

    var onAfterDelete: ((Long) -> Unit)? = null

    fun insert(queue: UploadItem): Long {

        val cv = ContentValues()

        cv.put("TST_UNQ_KY_VAL", queue.TST_UNQ_KY_VAL)
        cv.put("file_path", queue.file_path)
        cv.put("type", queue.type)
        cv.put("status", queue.status)
        cv.put("retry_count", queue.retry_count)

        return db.insert(TABLE, null, cv)
    }

    fun increaseRetry(id: Long): Int {
        return db.execSQL(
            "UPDATE $TABLE SET retry_count = retry_count + 1 WHERE id=?",
            arrayOf(id)
        ).let { 1 }
    }

    fun getFirstItem(): UploadItem? {
        val cursor = db.rawQuery(
            "SELECT * FROM upload_queue ORDER BY id ASC LIMIT 1",
            null
        )

        return cursor.use {
            if (it.moveToFirst()) {
                UploadItem(
                    id = it.getLong(it.getColumnIndexOrThrow("id")),
                    TST_UNQ_KY_VAL = it.getLong(it.getColumnIndexOrThrow("TST_UNQ_KY_VAL")),
                    file_path = it.getString(it.getColumnIndexOrThrow("file_path")),
                    type = it.getString(it.getColumnIndexOrThrow("type")),
                    status = it.getString(it.getColumnIndexOrThrow("status")),
                    retry_count = it.getInt(it.getColumnIndexOrThrow("retry_count"))
                )
            } else null
        }
    }


    fun delete(id: Long): Int {

        val count = db.delete(
            TABLE,
            "id=?",
            arrayOf(id.toString())
        )

        if (count>0){
            onAfterDelete?.invoke(id)
        }

        return count
    }

    private fun cursorToItem(c: Cursor): UploadItem {

        return UploadItem(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            TST_UNQ_KY_VAL = c.getLong(c.getColumnIndexOrThrow("TST_UNQ_KY_VAL")),
            file_path = c.getString(c.getColumnIndexOrThrow("file_path")),
            type = c.getString(c.getColumnIndexOrThrow("type")),
            status = c.getString(c.getColumnIndexOrThrow("status")),
            retry_count = c.getInt(c.getColumnIndexOrThrow("retry_count"))
        )
    }
}