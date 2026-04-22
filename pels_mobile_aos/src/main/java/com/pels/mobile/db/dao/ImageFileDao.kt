package com.pels.mobile.db.dao

import android.database.sqlite.SQLiteDatabase
import android.content.ContentValues
import android.database.Cursor
import com.pels.mobile.datas.ImageFileInfo


class ImageFileDao(private val db: SQLiteDatabase) {

    private val TABLE = "image_file"

    fun insert(image: ImageFileInfo): Long {

        val cv = ContentValues()

        cv.put("CHCK_SNO", image.CHCK_SNO)
        cv.put("PWPL_ID", image.PWPL_ID)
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

    fun getByChckSno(chckSno: Int, pwplId: String, userId: String): List<ImageFileInfo> {

        val list = mutableListOf<ImageFileInfo>()

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE CHCK_SNO=? AND PWPL_ID=? AND OWNER_ID=?",
            arrayOf(chckSno.toString(), pwplId, userId)
        )

        while (cursor.moveToNext()) {
            list.add(cursorToItem(cursor))
        }

        cursor.close()

        return list
    }

    fun deleteByChckSno(chckSno: Int, pwplId: String, userId: String): Int {

        return db.delete(
            TABLE,
            "CHCK_SNO=? AND PWPL_ID=? AND OWNER_ID=?",
            arrayOf(chckSno.toString(), pwplId, userId)
        )
    }

    private fun cursorToItem(c: Cursor): ImageFileInfo {
        return ImageFileInfo(
            id = c.getInt(c.getColumnIndexOrThrow("id")),
            CHCK_SNO = c.getInt(c.getColumnIndexOrThrow("CHCK_SNO")),
            PWPL_ID = c.getString(c.getColumnIndexOrThrow("PWPL_ID")),
            page_no = c.getInt(c.getColumnIndexOrThrow("page_no")),
            image_path = c.getString(c.getColumnIndexOrThrow("image_path")),
            upload_status = c.getString(c.getColumnIndexOrThrow("upload_status")),
            ownerId = c.getString(c.getColumnIndexOrThrow("OWNER_ID"))
        )
    }
}