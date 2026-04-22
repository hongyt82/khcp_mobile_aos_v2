package com.pels.mobile.db.dao
import android.database.sqlite.SQLiteDatabase
import android.content.ContentValues
import android.database.Cursor
import com.pels.mobile.datas.DocumentFile
import com.pels.mobile.datas.DocumentSession
import java.io.File

class DocumentFileDao(private val db: SQLiteDatabase) {
    private val TABLE = "document_file"

    fun insert(file: DocumentFile): Long {

        val cv = ContentValues()

        cv.put("CHCK_SNO", file.CHCK_SNO)
        cv.put("PWPL_ID", file.PWPL_ID)
        cv.put("pdf_path", file.pdf_path)
        cv.put("overlay_path", file.overlay_path)
        cv.put("constants_path", file.constants_path)
        cv.put("OWNER_ID", file.OWNER_ID)

        return db.insert(TABLE, null, cv)
    }

    fun update(file: DocumentFile): Int {

        val cv = ContentValues()

        cv.put("pdf_path", file.pdf_path)
        cv.put("overlay_path", file.overlay_path)
        cv.put("constants_path", file.constants_path)
        cv.put("OWNER_ID", file.OWNER_ID)

        return db.update(
            TABLE,
            cv,
            "CHCK_SNO=? AND PWPL_ID=? AND OWNER_ID=?",
            arrayOf(
                file.CHCK_SNO.toString(),
                file.PWPL_ID,
                file.OWNER_ID)
        )
    }

    fun getByChckSno(chckSno: Long, pwplId: String, userId: String): DocumentFile? {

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

    fun deleteByChckSno(chckSno: Long, pwplId: String, userId: String): Int {

        return db.delete(
            TABLE,
            "CHCK_SNO=? AND PWPL_ID=? AND OWNER_ID=?",
            arrayOf(chckSno.toString(), pwplId, userId)
        )
    }

    private fun cursorToItem(c: Cursor): DocumentFile {

        return DocumentFile(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            CHCK_SNO = c.getLong(c.getColumnIndexOrThrow("CHCK_SNO")),
            PWPL_ID = c.getString(c.getColumnIndexOrThrow("PWPL_ID")),
            pdf_path = c.getString(c.getColumnIndexOrThrow("pdf_path")),
            overlay_path = c.getString(c.getColumnIndexOrThrow("overlay_path")),
            constants_path = c.getString(c.getColumnIndexOrThrow("constants_path")),
            OWNER_ID = c.getString(c.getColumnIndexOrThrow("OWNER_ID"))
        )
    }
}