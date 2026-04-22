package com.pels.mobile.db.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.pels.mobile.datas.EXECUTOR_MAIN

class ExecutorMainDao(private val db: SQLiteDatabase) {
    private val TABLE = "executor_main"

    fun insert(em: EXECUTOR_MAIN): Long {

        val cv = ContentValues()

        cv.put("CHCK_SNO", em.CHCK_SNO)
        cv.put("PWPL_ID", em.PWPL_ID)
        cv.put("executor_id", em.executor_id)

        return db.insert(TABLE, null, cv)
    }

    fun update(em: EXECUTOR_MAIN): Int {
        val cv = ContentValues()

        cv.put("CHCK_SNO", em.CHCK_SNO)
        cv.put("PWPL_ID", em.PWPL_ID)
        cv.put("executor_id", em.executor_id)

        return db.update(
            TABLE,
            cv,
            "CHCK_SNO=? AND PWPL_ID=?",
            arrayOf(
                em.CHCK_SNO.toString(), em.PWPL_ID)
        )
    }

    fun exist(chckSno: Long, pwplId: String): Boolean {
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE CHCK_SNO=? AND PWPL_ID=?",
            arrayOf(chckSno.toString(), pwplId)
        )

        val result = cursor.moveToFirst()
        cursor.close()

        return result
    }

    fun get(chckSno: Long, pwplId: String): EXECUTOR_MAIN? {

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE CHCK_SNO=? AND PWPL_ID=? LIMIT 1",
            arrayOf(chckSno.toString(), pwplId)
        )

        val item =
            if (cursor.moveToFirst())
                cursorToItem(cursor)
            else
                null

        cursor.close()

        return item
    }

    fun delete(chckSno: Long, pwplId: String): Int {

        return db.delete(
            TABLE,
            "CHCK_SNO=? AND PWPL_ID=?",
            arrayOf(chckSno.toString(), pwplId)
        )
    }

    private fun cursorToItem(c: Cursor): EXECUTOR_MAIN {
        return EXECUTOR_MAIN(
            CHCK_SNO = c.getLong(c.getColumnIndexOrThrow("CHCK_SNO")),
            PWPL_ID = c.getString(c.getColumnIndexOrThrow("PWPL_ID")),
            executor_id = c.getLong(c.getColumnIndexOrThrow("executor_id"))
        )
    }
}