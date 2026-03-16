package com.pels.mobile.db.dao

import android.database.sqlite.SQLiteDatabase
import android.content.ContentValues
import android.database.Cursor


data class UploadQueue(
    val id: Int? = null,
    val TST_UNQ_KY_VAL: Int?,
    val file_path: String?,
    val type: String?,
    val status: String?,
    val retry_count: Int?
)

object UploadStatus {
    const val READY = "READY"
    const val UPLOADING = "UPLOADING"
    const val SUCCESS = "SUCCESS"
    const val FAIL = "FAIL"
}

class UploadQueueDao(private val db: SQLiteDatabase) {

    private val TABLE = "upload_queue"

    fun insert(queue: UploadQueue): Long {

        val cv = ContentValues()

        cv.put("TST_UNQ_KY_VAL", queue.TST_UNQ_KY_VAL)
        cv.put("file_path", queue.file_path)
        cv.put("type", queue.type)
        cv.put("status", queue.status)
        cv.put("retry_count", queue.retry_count)

        return db.insert(TABLE, null, cv)
    }

    fun updateStatus(id: Int, status: String): Int {

        val cv = ContentValues()
        cv.put("status", status)

        return db.update(
            TABLE,
            cv,
            "id=?",
            arrayOf(id.toString())
        )
    }

    fun increaseRetry(id: Int): Int {

        return db.execSQL(
            "UPDATE $TABLE SET retry_count = retry_count + 1 WHERE id=?",
            arrayOf(id)
        ).let { 1 }
    }

    fun getReadyList(): List<UploadQueue> {

        val list = mutableListOf<UploadQueue>()

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE status='READY'",
            null
        )

        while (cursor.moveToNext()) {

            list.add(cursorToItem(cursor))
        }

        cursor.close()

        return list
    }

    fun delete(id: Int): Int {

        return db.delete(
            TABLE,
            "id=?",
            arrayOf(id.toString())
        )
    }

    private fun cursorToItem(c: Cursor): UploadQueue {

        return UploadQueue(
            id = c.getInt(c.getColumnIndexOrThrow("id")),
            TST_UNQ_KY_VAL = c.getInt(c.getColumnIndexOrThrow("TST_UNQ_KY_VAL")),
            file_path = c.getString(c.getColumnIndexOrThrow("file_path")),
            type = c.getString(c.getColumnIndexOrThrow("type")),
            status = c.getString(c.getColumnIndexOrThrow("status")),
            retry_count = c.getInt(c.getColumnIndexOrThrow("retry_count"))
        )
    }
}