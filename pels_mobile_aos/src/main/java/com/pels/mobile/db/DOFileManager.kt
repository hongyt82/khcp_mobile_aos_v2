package com.pels.mobile.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.pels.mobile.datas.DocumentSession
import java.io.File

class DOFileManager(context: Context) {
    private lateinit var pelsDB: PELSDatabase

    init {
        pelsDB = PELSDatabase(context)
    }

    fun getPELSDatabase(): PELSDatabase {
        return pelsDB
    }

    fun getDocDir(
        context: Context,
        tstKey: Int
    ): File {

        val dir = File(
            context.filesDir,
            "documents/$tstKey"
        )

        if (!dir.exists()) dir.mkdirs()

        return dir
    }

    fun deleteDocument(
        context: Context,
        tstKey: Int
    ) {

        val dir = File(
            context.filesDir,
            "documents/$tstKey"
        )

        dir.deleteRecursively()

        val db = pelsDB.writableDatabase

        db.delete(
            "exam_item",
            "TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
        )

        db.delete(
            "document_file",
            "TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
        )

        db.delete(
            "image_file",
            "TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
        )
    }

    fun createSession(
        context: Context,
        tstKey: Int
    ): DocumentSession {

        val dir = getDocDir(context, tstKey)

        return DocumentSession(
            tstKey,
            File(dir, "main.pdf"),
            File(dir, "overlay.xml"),
            File(dir, "constants.xml"),
            File(dir, "images")
        )
    }
}