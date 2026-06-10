package com.pels.mobile.db

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PELSDatabase(context: Context)
    : SQLiteOpenHelper(context, "pels.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            """
            CREATE TABLE exam_item (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                PRCDOC_NO TEXT,             
                PRCDOC_NM TEXT,             
                PRCDOC_RVSN_NO TEXT, 
                PRCDOC_SNO INTEGER,                
                PRT_NO TEXT,
                DOC_TYP_CD TEXT,
                CHCK_TITL TEXT,
                CHCK_DT TEXT,
                CHCK_SNO INTEGER,
                LISTNUM INTEGER,
                PRSTS_CFY_NM TEXT,
                PRSTS_CFY TEXT,
                FM_CHCK_STRT_DT TEXT,
                CHCK_STRT_DT TEXT,
                CHCK_END_DT TEXT,
                CHKPR_ID TEXT,
                CHKPR_FNM TEXT,
                PWPL_ID TEXT,
                FM_RG_DT TEXT,
                STATUS TEXT,
                OWNER_ID TEXT,
                COMPLETED_DT TEXT,
                FRM_NM TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE document_file (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                CHCK_SNO INTEGER,
                PWPL_ID TEXT,
                pdf_path TEXT,
                overlay_path TEXT,
                constants_path TEXT,
                OWNER_ID TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE image_file (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                CHCK_SNO INTEGER,
                PWPL_ID TEXT,
                page_no INTEGER,
                image_path TEXT,
                upload_status TEXT,
                OWNER_ID TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE upload_queue (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                CHCK_SNO INTEGER,
                PWPL_ID TEXT,
                file_path TEXT,
                type TEXT,
                status TEXT,
                retry_count INTEGER
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE executor_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                CHCK_SNO INTEGER,
                PWPL_ID TEXT,
                name TEXT,
                executor_id INTEGER
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE executor_main (   
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                CHCK_SNO INTEGER,  
                PWPL_ID TEXT,              
                executor_id INTEGER
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        db.beginTransaction()
        try {

            if (oldVersion < 2) {
                if (!columnExists(db, "exam_item", "COMPLETED_DT")) {
                    db.execSQL(
                        "ALTER TABLE exam_item ADD COLUMN COMPLETED_DT TEXT"
                    )
                }
            }

            if (oldVersion < 3) {
                if (!columnExists(db, "exam_item", "FRM_NM")) {
                    db.execSQL(
                        "ALTER TABLE exam_item ADD COLUMN FRM_NM TEXT"
                    )
                }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun columnExists(
        db: SQLiteDatabase,
        tableName: String,
        columnName: String
    ): Boolean {
        val cursor = db.rawQuery("PRAGMA table_info($tableName)", null)

        var exists = false
        while (cursor.moveToNext()) {
            val name = cursor.getString(1)
            if (name.equals(columnName, ignoreCase = true)) {
                exists = true
                break
            }
        }

        cursor.close()
        return exists
    }
}