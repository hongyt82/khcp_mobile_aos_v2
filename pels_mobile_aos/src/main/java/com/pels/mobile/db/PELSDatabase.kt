package com.pels.mobile.db

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PELSDatabase(context: Context)
    : SQLiteOpenHelper(context, "pels.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            """
            CREATE TABLE exam_item (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                PRCDOC_NO TEXT,             
                PRCDOC_NM TEXT,             
                PRCDOC_RVSN_NO TEXT,        
                PRCDOC_TYP TEXT,            
                PRCDOC_CFY TEXT,
                PRCDOC_CFY_NM TEXT,
                DOC_TYP TEXT,   
                DOC_PART_NO TEXT,
                FRM_UNQ_KY_VAL INTEGER,
                TST_UNQ_KY_VAL INTEGER,
                TITL_NM TEXT,
                PRSTS_CFY TEXT,
                PRSTS_CFY_NM TEXT,
                ATWT_RQST_YN TEXT,
                MNTRG_YN TEXT,
                LISTNUM INTEGER,
                CHCK_DT TEXT,
                CHCK_STRT_DT TEXT,
                CHCK_END_DT TEXT,
                CHKPR_ID TEXT,
                CHKPR_FNM TEXT,
                CNMR_ID TEXT,
                CNMR_FNM TEXT,
                WRKOR_NO TEXT,
                RG_DT TEXT,
                FM_RG_DT TEXT,
                FNAME1 TEXT,
                REGPR_ID TEXT,
                REGPR_NM TEXT,
                STATUS TEXT,
                OWNER_ID TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE document_file (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                TST_UNQ_KY_VAL INTEGER,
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
                TST_UNQ_KY_VAL INTEGER,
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
                TST_UNQ_KY_VAL INTEGER,
                file_path TEXT,
                type TEXT,
                status TEXT,
                retry_count INTEGER
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {}
}