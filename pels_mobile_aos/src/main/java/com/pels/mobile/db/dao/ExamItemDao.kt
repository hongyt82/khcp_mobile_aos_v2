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

        val exist = exists(item.TST_UNQ_KY_VAL?.toInt() ?: -1)
        if (exist) return -1

        val cv = toContentValues(item)

        return db.insert(TABLE, null, cv)
    }

    /* ===============================
     * UPDATE STATUS
     * =============================== */
    fun updateStatus(
        tstKey: Int,
        status: String
    ): Int {

        val cv = ContentValues()
        cv.put("STATUS", status)

        return db.update(
            TABLE,
            cv,
            "TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
        )
    }

    fun successUpdateStatus(
        tstKey: Int,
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
            "TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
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
            "TST_UNQ_KY_VAL=?",
            arrayOf(item.TST_UNQ_KY_VAL.toString())
        )
    }

    /* ===============================
     * DELETE
     * =============================== */
    fun deleteByTstKey(tstKey: Int): Int {

        return db.delete(
            TABLE,
            "TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
        )
    }

    /* ===============================
     * SELECT ONE
     * =============================== */
    fun getByTstKey(tstKey: Long): ExamItem? {

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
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
    fun getAll(): List<ExamItem> {

        val list = mutableListOf<ExamItem>()

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE ORDER BY RG_DT DESC",
            null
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
    fun getByStatus(status: String): List<ExamItem> {

        val list = mutableListOf<ExamItem>()

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE STATUS=?",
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
    fun exists(tstKey: Int): Boolean {

        val cursor = db.rawQuery(
            "SELECT 1 FROM $TABLE WHERE TST_UNQ_KY_VAL=? LIMIT 1",
            arrayOf(tstKey.toString())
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
            PRCDOC_TYP = c.getStringOrNull("PRCDOC_TYP"),
            PRCDOC_CFY = c.getStringOrNull("PRCDOC_CFY"),
            PRCDOC_CFY_NM = c.getStringOrNull("PRCDOC_CFY_NM"),
            DOC_TYP = c.getStringOrNull("DOC_TYP"),
            DOC_PART_NO = c.getStringOrNull("DOC_PART_NO"),
            FRM_UNQ_KY_VAL = c.getLongOrNull(c.getColumnIndexOrThrow("FRM_UNQ_KY_VAL")),
            TST_UNQ_KY_VAL = c.getLongOrNull(c.getColumnIndexOrThrow("TST_UNQ_KY_VAL")),

            TITL_NM = c.getStringOrNull("TITL_NM"),
            PRSTS_CFY = c.getStringOrNull("PRSTS_CFY"),
            PRSTS_CFY_NM = c.getStringOrNull("PRSTS_CFY_NM"),

            ATWT_RQST_YN = c.getStringOrNull("ATWT_RQST_YN"),
            MNTRG_YN = c.getStringOrNull("MNTRG_YN"),

            LISTNUM = c.getIntOrNull("LISTNUM"),

            CHCK_DT = c.getStringOrNull("CHCK_DT"),
            CHCK_STRT_DT = c.getStringOrNull("CHCK_STRT_DT"),
            CHCK_END_DT = c.getStringOrNull("CHCK_END_DT"),

            CHKPR_ID = c.getStringOrNull("CHKPR_ID"),
            CHKPR_FNM = c.getStringOrNull("CHKPR_FNM"),
            CNMR_ID = c.getStringOrNull("CNMR_ID"),
            CNMR_FNM = c.getStringOrNull("CNMR_FNM"),
            WRKOR_NO = c.getStringOrNull("WRKOR_NO"),

            RG_DT = c.getStringOrNull("RG_DT"),
            FM_RG_DT = c.getStringOrNull("FM_RG_DT"),
            FNAME1 = c.getStringOrNull("FNAME1"),

            REGPR_ID = c.getStringOrNull("REGPR_ID"),
            REGPR_NM = c.getStringOrNull("REGPR_NM"),

            STATUS = c.getStringOrNull("STATUS")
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
        cv.put("PRCDOC_TYP", item.PRCDOC_TYP)
        cv.put("PRCDOC_CFY", item.PRCDOC_CFY)
        cv.put("PRCDOC_CFY_NM", item.PRCDOC_CFY_NM)
        cv.put("DOC_TYP", item.DOC_TYP)
        cv.put("DOC_PART_NO", item.DOC_PART_NO)
        cv.put("FRM_UNQ_KY_VAL", item.FRM_UNQ_KY_VAL)
        cv.put("TST_UNQ_KY_VAL", item.TST_UNQ_KY_VAL)

        cv.put("TITL_NM", item.TITL_NM)
        cv.put("PRSTS_CFY", item.PRSTS_CFY)
        cv.put("PRSTS_CFY_NM", item.PRSTS_CFY_NM)

        cv.put("ATWT_RQST_YN", item.ATWT_RQST_YN)
        cv.put("MNTRG_YN", item.MNTRG_YN)

        cv.put("LISTNUM", item.LISTNUM)

        cv.put("CHCK_DT", item.CHCK_DT)
        cv.put("CHCK_STRT_DT", item.CHCK_STRT_DT)
        cv.put("CHCK_END_DT", item.CHCK_END_DT)

        cv.put("CHKPR_ID", item.CHKPR_ID)
        cv.put("CHKPR_FNM", item.CHKPR_FNM)
        cv.put("CNMR_ID", item.CNMR_ID)
        cv.put("CNMR_FNM", item.CNMR_FNM)
        cv.put("WRKOR_NO", item.WRKOR_NO)

        cv.put("RG_DT", item.RG_DT)
        cv.put("FM_RG_DT", item.FM_RG_DT)
        cv.put("FNAME1", item.FNAME1)

        cv.put("REGPR_ID", item.REGPR_ID)
        cv.put("REGPR_NM", item.REGPR_NM)

        cv.put("STATUS", item.STATUS)

        return cv
    }
}