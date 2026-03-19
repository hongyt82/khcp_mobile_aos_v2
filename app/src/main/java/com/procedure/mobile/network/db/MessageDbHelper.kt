package com.procedure.mobile.network.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import com.google.gson.Gson
import com.daon.pdf_frame.data.CtrlLog

class CtrlLogDbHelper(context: Context) : SQLiteOpenHelper(context, "ctrl_log.db", null, 1) {

    private val gson = Gson()
    private val TABLE = "logs"
    private val COL_ID = "id"
    private val COL_LOG = "log"

    var onAfterDelete: ((Long, Long) -> Unit)? = null

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE ($COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, $COL_LOG TEXT NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    fun insert(log: CtrlLog): Long {
        writableDatabase.use { db ->
            val values = ContentValues().apply {
                put(COL_LOG, gson.toJson(log))
            }
            return db.insert(TABLE, null, values)
        }
    }

    fun getAll(): List<Pair<Long, CtrlLog>> {
        val list = mutableListOf<Pair<Long, CtrlLog>>()
        readableDatabase.use { db ->
            db.query(TABLE, arrayOf(COL_ID, COL_LOG), null, null, null, null, "$COL_ID ASC")
                .use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID))
                        val logJson = cursor.getString(cursor.getColumnIndexOrThrow(COL_LOG))
                        val log = gson.fromJson(logJson, CtrlLog::class.java)
                        list.add(Pair(id, log))
                    }
                }
        }
        return list
    }

    fun getListLimit(maxCount: Int): List<Pair<Long, CtrlLog>> {
        val list = mutableListOf<Pair<Long, CtrlLog>>()

        readableDatabase.use { db ->
            db.query(
                TABLE,
                arrayOf(COL_ID, COL_LOG),
                null,
                null,
                null,
                null,
                "$COL_ID ASC",          // 🔥 최신순
                maxCount.toString()      // 🔥 LIMIT
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID))
                    val logJson = cursor.getString(cursor.getColumnIndexOrThrow(COL_LOG))
                    val log = gson.fromJson(logJson, CtrlLog::class.java)
                    list.add(Pair(id, log))
                }
            }
        }

        // 👉 최신 → 과거로 가져왔으니 필요하면 뒤집기
        return list.reversed()
    }

    fun delete(id: Long) {
        writableDatabase.use { db ->
            val count = db.delete(TABLE, "$COL_ID=?", arrayOf(id.toString()))
            Log.d("STROKE", "Deleted rows db id:$id")

            if (count > 0) {
                onAfterDelete?.invoke(id, id) // ✅ 삭제 후 콜백 호출
            }
        }
    }

    fun deleteLogs(items: List<Pair<Long, CtrlLog>>) {
        if (items.isEmpty()) return

        val ids = items.map { it.first }

        writableDatabase.use { db ->
            db.beginTransaction()
            try {
                val placeholders = ids.joinToString(",") { "?" }

                db.delete(
                    TABLE,
                    "$COL_ID IN ($placeholders)",
                    ids.map { it.toString() }.toTypedArray()
                )

                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
                onAfterDelete?.invoke(ids.first(), ids.last()) // ✅ 삭제 후 콜백 호출
            }
        }
    }

    fun getLogCount(): Int {
        readableDatabase.use { db ->
            db.query(
                TABLE,
                arrayOf("COUNT(*)"),
                null,
                null,
                null,
                null,
                null
            ).use { cursor ->
                return if (cursor.moveToFirst()) {
                    cursor.getInt(0)
                } else 0
            }
        }
    }
}