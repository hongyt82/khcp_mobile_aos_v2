package com.pels.mobile.db.dao
import android.database.sqlite.SQLiteDatabase
import android.content.ContentValues
import android.database.Cursor
import com.pels.mobile.datas.DocumentSession
import java.io.File


data class DocumentFile(
    val id: Long? = null,
    val CHCK_SNO: Long,
    val pdf_path: String?,
    val overlay_path: String?,
    val constants_path: String?,
    val OWNER_ID: String
)

fun DocumentFile.toSession(): DocumentSession {

    return DocumentSession(
        chckSno = CHCK_SNO,
        pdfFile = File(pdf_path ?: ""),
        overlayFile = File(overlay_path ?: ""),
        constraintsFile = File(constants_path ?: ""),
        imageDir = File(pdf_path ?: "").parentFile!!.resolve("images"),
        ownerId = OWNER_ID
    )
}

class DocumentFileDao(private val db: SQLiteDatabase) {
    private val TABLE = "document_file"

    fun insert(file: DocumentFile): Long {

        val cv = ContentValues()

        cv.put("CHCK_SNO", file.CHCK_SNO)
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
            "CHCK_SNO=? AND OWNER_ID=?",
            arrayOf(
                file.CHCK_SNO.toString(),
                file.OWNER_ID)
        )
    }

    fun getByChckSno(chckSno: Long, userId: String): DocumentFile? {

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE WHERE CHCK_SNO=? AND OWNER_ID=? LIMIT 1",
            arrayOf(chckSno.toString(), userId)
        )

        val item =
            if (cursor.moveToFirst())
                cursorToItem(cursor)
            else
                null

        cursor.close()

        return item
    }

    fun deleteByChckSno(chckSno: Long, userId: String): Int {

        return db.delete(
            TABLE,
            "CHCK_SNO=? AND OWNER_ID=?",
            arrayOf(chckSno.toString(), userId)
        )
    }

    private fun cursorToItem(c: Cursor): DocumentFile {

        return DocumentFile(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            CHCK_SNO = c.getLong(c.getColumnIndexOrThrow("CHCK_SNO")),
            pdf_path = c.getString(c.getColumnIndexOrThrow("pdf_path")),
            overlay_path = c.getString(c.getColumnIndexOrThrow("overlay_path")),
            constants_path = c.getString(c.getColumnIndexOrThrow("constants_path")),
            OWNER_ID = c.getString(c.getColumnIndexOrThrow("OWNER_ID"))
        )
    }
}