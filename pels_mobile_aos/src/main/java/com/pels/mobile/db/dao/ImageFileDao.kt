package com.pels.mobile.db.dao

import android.database.sqlite.SQLiteDatabase
import android.content.ContentValues
import android.database.Cursor

data class ImageFile(
    val id: Int? = null,
    val TST_UNQ_KY_VAL: Int?,
    val page_no: Int?,
    val image_path: String?,
    val upload_status: String?,
    val ownerId: String?
)

class ImageFileDao(private val db: SQLiteDatabase) {

    private val TABLE = "image_file"

    fun insert(image: ImageFile): Long {

        val cv = ContentValues()

        cv.put("TST_UNQ_KY_VAL", image.TST_UNQ_KY_VAL)
        cv.put("page_no", image.page_no)
        cv.put("image_path", image.image_path)
        cv.put("upload_status", image.upload_status)
        cv.put("OWNER_ID", image.ownerId)


        return db.insert(TABLE, null, cv)
    }

    fun updateStatus(id: Int, status: String): Int {

        val cv = ContentValues()
        cv.put("upload_status", status)

        return db.update(
            TABLE,
            cv,
            "id=?",
            arrayOf(id.toString())
        )
    }

    fun getByTstKey(tstKey: Int, userId: String): List<ImageFile> {

        val list = mutableListOf<ImageFile>()

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE TST_UNQ_KY_VAL=? AND OWNER_ID=?",
            arrayOf(tstKey.toString(), userId)
        )

        while (cursor.moveToNext()) {
            list.add(cursorToItem(cursor))
        }

        cursor.close()

        return list
    }

    fun deleteByTstKey(tstKey: Int, userId: String): Int {

        return db.delete(
            TABLE,
            "TST_UNQ_KY_VAL=? AND OWNER_ID=?",
            arrayOf(tstKey.toString(), userId)
        )
    }

    private fun cursorToItem(c: Cursor): ImageFile {
        return ImageFile(
            id = c.getInt(c.getColumnIndexOrThrow("id")),
            TST_UNQ_KY_VAL = c.getInt(c.getColumnIndexOrThrow("TST_UNQ_KY_VAL")),
            page_no = c.getInt(c.getColumnIndexOrThrow("page_no")),
            image_path = c.getString(c.getColumnIndexOrThrow("image_path")),
            upload_status = c.getString(c.getColumnIndexOrThrow("upload_status")),
            ownerId = c.getString(c.getColumnIndexOrThrow("OWNER_ID"))
        )
    }
}