package com.pels.mobile.db.dao

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase

class LoginIdTableDao(private val db: SQLiteDatabase) {

    fun insertWithLimit(userId: String, maxSize: Int = 10) {
        db.beginTransaction()
        try {
            // 1. insert
            val values = ContentValues().apply {
                put("USER_ID", userId)
                put("UPDATED_AT", System.currentTimeMillis())
            }
            db.insert("userid_table", null, values)

            // 2. 개수 체크
            val cursor = db.rawQuery("SELECT COUNT(*) FROM userid_table", null)
            var count = 0
            cursor.use {
                if (it.moveToFirst()) {
                    count = it.getInt(0)
                }
            }

            // 3. 초과 시 가장 오래된 데이터 삭제
            if (count > maxSize) {
                db.execSQL(
                    """
                DELETE FROM userid_table
                WHERE id = (
                    SELECT id, UPDATED_AT FROM userid_table
                    ORDER BY UPDATED_AT ASC
                    LIMIT 1
                )
                """.trimIndent()
                )
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // 추가
    protected fun insert(userId: String) {
        val values = ContentValues().apply {
            put("USER_ID", userId)
            put("UPDATED_AT", System.currentTimeMillis())
        }
        db.insert("userid_table", null, values)
    }

    // 삭제
    fun delete(userId: String) {
        db.delete("userid_table", "USER_ID = ?", arrayOf(userId))
    }

    // 전체 삭제
    fun deleteAll() {
        db.delete("userid_table", null, null)
    }

    // 조회 (전체)
    fun getAll(): List<String> {
        val list = mutableListOf<String>()

        val cursor = db.rawQuery("SELECT USER_ID FROM userid_table", null)
        cursor.use {
            while (it.moveToNext()) {
                list.add(it.getString(0))
            }
        }
        return list
    }

    // 단건 조회
    fun get(userId: String): String? {
        val cursor = db.rawQuery(
            "SELECT USER_ID FROM userid_table WHERE USER_ID = ?",
            arrayOf(userId)
        )

        cursor.use {
            if (it.moveToFirst()) {
                return it.getString(0)
            }
        }
        return null
    }
}