package com.pels.mobile.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import com.daon.pdf_frame.data.CtrlLog
import com.daon.pdf_frame.data.PathDeltaData
import com.google.gson.Gson
import com.pels.mobile.datas.STROKE_EVENT_LOG

class StrockeDBHelper(context: Context) : SQLiteOpenHelper(context, "stroke_log.db", null, 2) {
    private val gson = Gson()
    private val TABLE = "strokes"
    private val COL_ID = "id"
    private val COL_LOG = "ctrlLog"
    private val COL_UNIQUE_KEY = "uniqueKey"
    private val COL_TYPE = "type"

    var onAfterDelete: ((Long, Long) -> Unit)? = null

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
        CREATE TABLE $TABLE (
            $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            $COL_TYPE INTEGER NOT NULL,
            $COL_UNIQUE_KEY TEXT NOT NULL,
            $COL_LOG TEXT NOT NULL
        )
        """.trimIndent()
        )

        db.execSQL(
            "CREATE UNIQUE INDEX idx_stroke_unique ON $TABLE($COL_UNIQUE_KEY)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {

            db.execSQL(
                "ALTER TABLE $TABLE ADD COLUMN $COL_UNIQUE_KEY TEXT"
            )

            // 기존 데이터는 id를 이용해 임시 uniqueKey 생성
            db.execSQL(
                """
            UPDATE $TABLE
            SET $COL_UNIQUE_KEY = 'OLD_' || $COL_ID
            WHERE $COL_UNIQUE_KEY IS NULL
            """.trimIndent()
            )

            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_stroke_unique ON $TABLE($COL_UNIQUE_KEY)"
            )
        }
    }

    fun insert(
        type: Int,
        log: CtrlLog
    ): Long {
        val strokeInfo = Gson().fromJson(log.value, PathDeltaData::class.java)
        val strokeId = strokeInfo?.id ?: return -1
        val uniqueKey = "${log.doc.publishId}_${log.doc.pageNo}_${log.doc.addPageSeq}_${strokeInfo.id}"

        writableDatabase.use { db ->

            val values = ContentValues().apply {
                put(COL_TYPE, type)
                put(COL_UNIQUE_KEY, uniqueKey)
                put(COL_LOG, gson.toJson(log))
            }

            return db.insertWithOnConflict(
                TABLE,
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
            )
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
                "$COL_ID ASC"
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

    fun getFirstLog(): STROKE_EVENT_LOG? {

        readableDatabase.use { db ->
            db.query(
                TABLE,
                arrayOf(COL_ID, COL_TYPE, COL_LOG),
                null,
                null,
                null,
                null,
                "$COL_ID ASC",   // 🔥 가장 오래된 것
                "1"              // 🔥 1개만
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID))
                    val type = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TYPE))
                    val logJson = cursor.getString(cursor.getColumnIndexOrThrow(COL_LOG))
                    val log = gson.fromJson(logJson, CtrlLog::class.java)

                    return STROKE_EVENT_LOG(
                        id = id,
                        type = type,
                        ctrlLog = log
                    )
                }
            }
        }

        return null
    }

    fun getListLimit(types: List<Int>, maxCount: Int): List<STROKE_EVENT_LOG> {
        val list = mutableListOf<STROKE_EVENT_LOG>()

        val (selection, selectionArgs) = if (types.isEmpty()) {
            null to null // 🔥 전체 조회
        } else {
            val placeholders = types.joinToString(",") { "?" }
            "$COL_TYPE IN ($placeholders)" to types.map { it.toString() }.toTypedArray()
        }

        readableDatabase.use { db ->
            db.query(
                TABLE,
                arrayOf(COL_ID, COL_TYPE, COL_LOG),
                selection,
                selectionArgs,
                null,
                null,
                "$COL_ID ASC",
                maxCount.toString()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID))
                    val type = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TYPE))
                    val logJson = cursor.getString(cursor.getColumnIndexOrThrow(COL_LOG))
                    val log = gson.fromJson(logJson, CtrlLog::class.java)

                    list.add(STROKE_EVENT_LOG(id, type, log))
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
        val sql = "SELECT COUNT(*) FROM $TABLE WHERE $COL_TYPE IN ($placeholders)"
        val args = types.map { it.toString() }.toTypedArray()

        readableDatabase.use { db ->
            db.rawQuery(sql, args).use { cursor ->
                return if (cursor.moveToFirst()) cursor.getInt(0) else 0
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