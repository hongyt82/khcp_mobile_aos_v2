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
        cv.put("executor_id", em.executor_id)

        return db.insert(TABLE, null, cv)
    }

    fun update(em: EXECUTOR_MAIN): Int {

        val cv = ContentValues()

        cv.put("CHCK_SNO", em.CHCK_SNO)
        cv.put("executor_id", em.executor_id)

        return db.update(
            TABLE,
            cv,
            "CHCK_SNO=?",
            arrayOf(
                em.CHCK_SNO.toString())
        )
    }

    fun get(chckSno: Long): EXECUTOR_MAIN? {

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE CHCK_SNO=? LIMIT 1",
            arrayOf(chckSno.toString())
        )

        val item =
            if (cursor.moveToFirst())
                cursorToItem(cursor)
            else
                null

        cursor.close()

        return item
    }

    fun delete(chckSno: Long): Int {

        return db.delete(
            TABLE,
            "CHCK_SNO=?",
            arrayOf(chckSno.toString())
        )
    }

    private fun cursorToItem(c: Cursor): EXECUTOR_MAIN {
        return EXECUTOR_MAIN(
            CHCK_SNO = c.getLong(c.getColumnIndexOrThrow("CHCK_SNO")),
            executor_id = c.getLong(c.getColumnIndexOrThrow("executor_id"))
        )
    }
}