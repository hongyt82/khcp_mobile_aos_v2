package com.pels.mobile.db.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.pels.mobile.datas.EXECUTOR

class ExecutorTableDao(private val db: SQLiteDatabase) {
    private val TABLE = "executor_table"

    fun insert(executor: EXECUTOR): Long {

        val cv = ContentValues()

        cv.put("CHCK_SNO", executor.CHCK_SNO)
        cv.put("PWPL_ID", executor.PWPL_ID)
        cv.put("name", executor.name)
        cv.put("executor_id", executor.executor_id)

        return db.insert(TABLE, null, cv)
    }

    fun update(executor: EXECUTOR): Int {

        val cv = ContentValues()

        cv.put("CHCK_SNO", executor.CHCK_SNO)
        cv.put("PWPL_ID", executor.PWPL_ID)
        cv.put("name", executor.name)
        cv.put("executor_id", executor.executor_id)

        return db.update(
            TABLE,
            cv,
            "CHCK_SNO=? AND PWPL_ID=? AND name=?",
            arrayOf(
                executor.CHCK_SNO.toString(),
                executor.PWPL_ID,
                executor.name)
        )
    }

    fun getList(chckSno: Long, pwplId: String): List<EXECUTOR> {

        val list = mutableListOf<EXECUTOR>()

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE CHCK_SNO=? AND PWPL_ID=?",
            arrayOf(chckSno.toString(), pwplId)
        )

        cursor.use { c ->
            if (c.moveToFirst()) {
                do {
                    list.add(cursorToItem(c))
                } while (c.moveToNext())
            }
        }

        return list
    }

    fun delete(chckSno: Long, pwplId: String): Int {
        return db.delete(
            TABLE,
            "CHCK_SNO=? AND PWPL_ID=?",
            arrayOf(chckSno.toString(), pwplId)
        )
    }

    fun deleteItem(
        chckSno: Long,
        pwplId: String,
        executorId: Long
    ): Int {

        return db.delete(
            TABLE,
            "CHCK_SNO=? AND PWPL_ID=? AND executor_id=?",
            arrayOf(
                chckSno.toString(),
                pwplId,
                executorId.toString()
            )
        )
    }

    private fun cursorToItem(c: Cursor): EXECUTOR {

        return EXECUTOR(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            CHCK_SNO = c.getLong(c.getColumnIndexOrThrow("CHCK_SNO")),
            PWPL_ID = c.getString(c.getColumnIndexOrThrow("PWPL_ID")),
            name = c.getString(c.getColumnIndexOrThrow("name")),
            executor_id = c.getLong(c.getColumnIndexOrThrow("executor_id")),
        )
    }
}