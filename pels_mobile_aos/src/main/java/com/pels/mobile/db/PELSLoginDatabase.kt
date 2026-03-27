package com.pels.mobile.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PELSLoginDatabase (context: Context)
    : SQLiteOpenHelper(context, "pelsLogin.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE userid_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                USER_ID TEXT,
                UPDATED_AT INTEGER
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE login_user_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                USER_ID TEXT,
                USER_NAME TEXT,
                DEPT_NM TEXT,
                DEPT_CD TEXT,
                PLANT TEXT,
                PLANT_DESC TEXT,
                UNIT_TYPE TEXT,
                TYPE_CD TEXT,
                PCODE TEXT,
                TYPE_DESC TEXT,
                JIKJE5 TEXT,
                JIKJE3 TEXT,
                JIKJE4 TEXT,
                JIKJE1 TEXT,
                JIKJE2 TEXT,
                JJTXT1 TEXT,
                JJTXT2 TEXT,
                JJTXT3 TEXT,
                JJTXT4 TEXT,
                JJTXT5 TEXT,
                JJTXT TEXT,
                UPDATED_AT INTEGER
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