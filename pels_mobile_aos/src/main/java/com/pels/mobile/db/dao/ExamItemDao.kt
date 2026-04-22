package com.pels.mobile.db.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.core.database.getLongOrNull
import com.pels.mobile.datas.ExamItem
import com.pels.mobile.db.util.getIntOrNull
import com.pels.mobile.db.util.getStringOrNull

class ExamItemDao(private val db: SQLiteDatabase) {

    private val TABLE = "exam_item"

    /* ===============================
     * INSERT
     * =============================== */
    fun insert(item: ExamItem): Long {

        val exist = exists(item.CHCK_SNO ?: 0, item.PWPL_ID ?: "", item.OWNER_ID ?: "")
        if (exist) return -1

        val cv = toContentValues(item)

        return db.insert(TABLE, null, cv)
    }

    /* ===============================
     * UPDATE STATUS
     * =============================== */
    fun updateStatus(
        chckSno: Int,
        pwplId: String,
        userId: String,
        status: String
    ): Int {

        val cv = ContentValues()
        cv.put("STATUS", status)

        return db.update(
            TABLE,
            cv,
            "CHCK_SNO=? AND PWPL_ID=? AND OWNER_ID=?",
            arrayOf(chckSno.toString(), pwplId, userId)
        )
    }

    fun successUpdateStatus(
        chckSno: Int,
        pwplId: String,
        userId: String,
        status: String
    ): Int {
        val nm = when(status) {
            "R" -> "준비"
            "F" -> "수행"
            "C" -> "완료"
            else -> "준비"
        }
        val cv = ContentValues()
        cv.put("PRSTS_CFY", status)
        cv.put("PRSTS_CFY_NM", nm)

        return db.update(
            TABLE,
            cv,
            "CHCK_SNO=? AND PWPL_ID=? AND OWNER_ID=?",
            arrayOf(chckSno.toString(), pwplId, userId)
        )
    }

    /* ===============================
     * UPDATE ALL
     * =============================== */
    fun update(item: ExamItem): Int {

        val cv = toContentValues(item)

        return db.update(
            TABLE,
            cv,
            "CHCK_SNO=? AND PWPL_ID=? AND OWNER_ID=?",
            arrayOf(item.CHCK_SNO.toString(), item.PWPL_ID, item.OWNER_ID)
        )
    }

    /* ===============================
     * DELETE
     * =============================== */
    fun deleteByChckSno(chckSno: Int, pwplId: String, userId: String): Int {

        return db.delete(
            TABLE,
            "CHCK_SNO=? AND PWPL_ID=? AND OWNER_ID=?",
            arrayOf(chckSno.toString(), pwplId, userId)
        )
    }

    /* ===============================
     * SELECT ONE
     * =============================== */
    fun getByChckSno(chckSno: Long, pwplId: String, userId: String): ExamItem? {

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE CHCK_SNO=? AND PWPL_ID=? AND OWNER_ID=? LIMIT 1",
            arrayOf(chckSno.toString(), pwplId, userId)
        )

        val item =
            if (cursor.moveToFirst())
                cursorToItem(cursor)
            else
                null

        cursor.close()

        return item
    }

    /* ===============================
     * SELECT ALL
     * =============================== */
    fun getAll(userId: String): List<ExamItem> {

        val list = mutableListOf<ExamItem>()

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE OWNER_ID=?",
            arrayOf(userId)
        )

        while (cursor.moveToNext()) {

            list.add(cursorToItem(cursor))
        }

        cursor.close()

        return list
    }

    /* ===============================
     * SELECT BY STATUS
     * =============================== */
    fun getByStatus(status: String, userId: String): List<ExamItem> {

        val list = mutableListOf<ExamItem>()

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE STATUS=? AND OWNER_ID=?",
            arrayOf(status)
        )

        while (cursor.moveToNext()) {

            list.add(cursorToItem(cursor))
        }

        cursor.close()

        return list
    }

    /* ===============================
     * EXIST CHECK
     * =============================== */
    fun exists(chckSno: Long, pwplId: String, userId: String): Boolean {

        val cursor = db.rawQuery(
            "SELECT 1 FROM $TABLE WHERE CHCK_SNO=? AND PWPL_ID=? AND OWNER_ID=? LIMIT 1",
            arrayOf(chckSno.toString(), pwplId, userId)
        )

        val exist = cursor.moveToFirst()

        cursor.close()

        return exist
    }

    /* ===============================
     * Cursor → ExamItem
     * =============================== */
    private fun cursorToItem(c: Cursor): ExamItem {

        return ExamItem(
            PRCDOC_NO = c.getStringOrNull("PRCDOC_NO"),
            PRCDOC_NM = c.getStringOrNull("PRCDOC_NM"),
            PRCDOC_RVSN_NO = c.getStringOrNull("PRCDOC_RVSN_NO"),
            PRCDOC_SNO = c.getLong(c.getColumnIndexOrThrow("PRCDOC_SNO")),

            PRT_NO = c.getStringOrNull("PRT_NO"),
            DOC_TYP_CD = c.getStringOrNull("DOC_TYP_CD"),

            CHCK_TITL = c.getStringOrNull("CHCK_TITL"),
            CHCK_DT = c.getStringOrNull("CHCK_DT"),
            CHCK_SNO = c.getLong(c.getColumnIndexOrThrow("CHCK_SNO")),

            LISTNUM = c.getLongOrNull(c.getColumnIndexOrThrow("LISTNUM")),

            PRSTS_CFY_NM = c.getStringOrNull("PRSTS_CFY_NM"),
            PRSTS_CFY = c.getStringOrNull("PRSTS_CFY"),

            FM_CHCK_STRT_DT = c.getStringOrNull("FM_CHCK_STRT_DT"),
            CHCK_STRT_DT = c.getStringOrNull("CHCK_STRT_DT"),
            CHCK_END_DT = c.getStringOrNull("CHCK_END_DT"),

            CHKPR_ID = c.getStringOrNull("CHKPR_ID"),
            CHKPR_FNM = c.getStringOrNull("CHKPR_FNM"),

            PWPL_ID = c.getStringOrNull("PWPL_ID"),
            FM_RG_DT = c.getStringOrNull("FM_RG_DT"),

            STATUS = c.getStringOrNull("STATUS"),
            OWNER_ID = c.getStringOrNull("OWNER_ID")
        )
    }

    /* ===============================
     * ExamItem → ContentValues
     * =============================== */
    private fun toContentValues(item: ExamItem): ContentValues {

        val cv = ContentValues()

        cv.put("PRCDOC_NO", item.PRCDOC_NO)
        cv.put("PRCDOC_NM", item.PRCDOC_NM)
        cv.put("PRCDOC_RVSN_NO", item.PRCDOC_RVSN_NO)
        cv.put("PRCDOC_SNO", item.PRCDOC_SNO)
        cv.put("PRT_NO", item.PRT_NO)
        cv.put("DOC_TYP_CD", item.DOC_TYP_CD)
        cv.put("CHCK_TITL", item.CHCK_TITL)
        cv.put("CHCK_DT", item.CHCK_DT)
        cv.put("CHCK_SNO", item.CHCK_SNO)
        cv.put("LISTNUM", item.LISTNUM)
        cv.put("PRSTS_CFY_NM", item.PRSTS_CFY_NM)
        cv.put("PRSTS_CFY", item.PRSTS_CFY)
        cv.put("FM_CHCK_STRT_DT", item.FM_CHCK_STRT_DT)
        cv.put("CHCK_STRT_DT", item.CHCK_STRT_DT)
        cv.put("CHCK_END_DT", item.CHCK_END_DT)
        cv.put("CHKPR_ID", item.CHKPR_ID)
        cv.put("CHKPR_FNM", item.CHKPR_FNM)
        cv.put("PWPL_ID", item.PWPL_ID)
        cv.put("FM_RG_DT", item.FM_RG_DT)
        cv.put("STATUS", item.STATUS)
        cv.put("OWNER_ID", item.OWNER_ID)

        return cv
    }
}