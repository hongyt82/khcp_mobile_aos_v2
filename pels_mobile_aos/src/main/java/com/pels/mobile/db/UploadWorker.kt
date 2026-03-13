package com.pels.mobile.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.io.File

class UploadWorker(
    context: Context,
    params: WorkerParameters,
    val dbHelper: PELSDatabase
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {

        val db = dbHelper.writableDatabase

        val cursor = db.rawQuery(
            "SELECT * FROM upload_queue WHERE status='READY'",
            null
        )

        while (cursor.moveToNext()) {

            val id = cursor.getInt(
                cursor.getColumnIndexOrThrow("id")
            )

            val path = cursor.getString(
                cursor.getColumnIndexOrThrow("file_path")
            )

            try {

                val success = uploadFile(File(path))

                updateStatus(
                    db,
                    id,
                    if(success) "SUCCESS" else "FAIL"
                )

            } catch (e: Exception) {

                updateStatus(
                    db,
                    id,
                    "ERROR"
                )
            }
        }

        cursor.close()

        return Result.success()
    }

    private fun uploadFile(file: File) : Boolean {

        // 서버 업로드 구현
        return false
    }

    /* ==========================
       status 업데이트 함수
       ========================== */
    private fun updateStatus(
        db: SQLiteDatabase,
        id: Int,
        status: String
    ) {

        val cv = ContentValues()
        cv.put("status", status)

        db.update(
            "upload_queue",
            cv,
            "id=?",
            arrayOf(id.toString())
        )
    }
}