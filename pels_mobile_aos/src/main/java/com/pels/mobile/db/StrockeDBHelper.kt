package com.pels.mobile.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import com.daon.pdf_frame.data.CtrlLog
import com.google.gson.Gson
import com.pels.mobile.datas.STROKE_EVENT_LOG

class StrockeDBHelper(context: Context) : SQLiteOpenHelper(context, "stroke_log.db", null, 1) {
    private val gson = Gson()
    private val TABLE = "strokes"
    private val COL_ID = "id"
    private val COL_LOG = "ctrlLog"

    private val COL_TYPE = "type"

    var onAfterDelete: ((Long, Long) -> Unit)? = null

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE ($COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, $COL_TYPE INTEGER NOT NULL, $COL_LOG TEXT NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    fun insert(type:Int, log: CtrlLog): Long {
        writableDatabase.use { db ->
            val values = ContentValues().apply {
                put(COL_LOG, gson.toJson(log))
                put(COL_TYPE, type)
            }
            return db.insert(TABLE, null, values)
        }
    }

    fun getAll(): List<STROKE_EVENT_LOG> {
        val list = mutableListOf<STROKE_EVENT_LOG>()

        readableDatabase.use { db ->
            db.query(
                TABLE,
                arrayOf(COL_ID, COL_TYPE, COL_LOG), // 🔥 TYPE 추가
                null,
                null,
                null,
                null,
                "$COL_ID DESC" // 🔥 최신순
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID))
                    val type = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TYPE))
                    val logJson = cursor.getString(cursor.getColumnIndexOrThrow(COL_LOG))
                    val log = gson.fromJson(logJson, CtrlLog::class.java)

                    list.add(
                        STROKE_EVENT_LOG(
                            id = id,
                            type = type,
                            ctrlLog = log
                        )
                    )
                }
            }
        }

        return list
    }

    fun getListLimit(types: List<Int>, maxCount: Int): List<STROKE_EVENT_LOG> {
        val list = mutableListOf<STROKE_EVENT_LOG>()

        if (types.isEmpty()) return emptyList()

        val placeholders = types.joinToString(",") { "?" }
        val selection = "$COL_TYPE IN ($placeholders)"
        val selectionArgs = types.map { it.toString() }.toTypedArray()

        readableDatabase.use { db ->
            db.query(
                TABLE,
                arrayOf(COL_ID, COL_TYPE, COL_LOG), // 🔥 TYPE도 가져오기
                selection,
                selectionArgs,
                null,
                null,
                "$COL_ID DESC", // 🔥 최신순
                maxCount.toString()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID))
                    val type = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TYPE))
                    val logJson = cursor.getString(cursor.getColumnIndexOrThrow(COL_LOG))
                    val log = gson.fromJson(logJson, CtrlLog::class.java)

                    list.add(
                        STROKE_EVENT_LOG(
                            id = id,
                            type = type,
                            ctrlLog = log
                        )
                    )
                }
            }
        }

        return list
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

    fun deleteLogs(items: List<STROKE_EVENT_LOG>) {
        if (items.isEmpty()) return

        val ids = items.map { it.id }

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

                // ✅ 안전한 범위 계산
                val minId = ids.minOrNull()
                val maxId = ids.maxOrNull()

                if (minId != null && maxId != null) {
                    onAfterDelete?.invoke(minId, maxId)
                }
            }
        }
    }

    fun getLogCount(types: List<Int>): Int {
        if (types.isEmpty()) return 0

        val placeholders = types.joinToString(",") { "?" }
        val selection = "$COL_TYPE IN ($placeholders)"
        val selectionArgs = types.map { it.toString() }.toTypedArray()

        readableDatabase.use { db ->
            db.query(
                TABLE,
                arrayOf("COUNT(*)"),
                selection,
                selectionArgs,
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

    fun getLogCount(type: Int): Int {
        readableDatabase.use { db ->
            db.query(
                TABLE,
                arrayOf("COUNT(*)"),
                "$COL_TYPE = ?",                  // 🔥 WHERE
                arrayOf(type.toString()),         // 🔥 값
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