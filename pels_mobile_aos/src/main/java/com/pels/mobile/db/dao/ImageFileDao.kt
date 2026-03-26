package com.pels.mobile.db.dao

import android.database.sqlite.SQLiteDatabase
import android.content.ContentValues
import android.database.Cursor

data class ImageFile(
    val id: Int? = null,
    val CHCK_SNO: Int?,
    val page_no: Int?,
    val image_path: String?,
    val upload_status: String?,
    val ownerId: String?
)

class ImageFileDao(private val db: SQLiteDatabase) {

    private val TABLE = "image_file"

    fun insert(image: ImageFile): Long {

        val cv = ContentValues()

        cv.put("CHCK_SNO", image.CHCK_SNO)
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

    fun getByChckSno(chckSno: Int, userId: String): List<ImageFile> {

        val list = mutableListOf<ImageFile>()

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE CHCK_SNO=? AND OWNER_ID=?",
            arrayOf(chckSno.toString(), userId)
        )

        while (cursor.moveToNext()) {
            list.add(cursorToItem(cursor))
        }

        cursor.close()

        return list
    }

    fun deleteByChckSno(chckSno: Int, userId: String): Int {

        return db.delete(
            TABLE,
            "CHCK_SNO=? AND OWNER_ID=?",
            arrayOf(chckSno.toString(), userId)
        )
    }

    private fun cursorToItem(c: Cursor): ImageFile {
        return ImageFile(
            id = c.getInt(c.getColumnIndexOrThrow("id")),
            CHCK_SNO = c.getInt(c.getColumnIndexOrThrow("CHCK_SNO")),
            page_no = c.getInt(c.getColumnIndexOrThrow("page_no")),
            image_path = c.getString(c.getColumnIndexOrThrow("image_path")),
            upload_status = c.getString(c.getColumnIndexOrThrow("upload_status")),
            ownerId = c.getString(c.getColumnIndexOrThrow("OWNER_ID"))
        )
    }
}