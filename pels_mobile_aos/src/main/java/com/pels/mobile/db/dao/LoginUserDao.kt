package com.pels.mobile.db.dao

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.pels.mobile.api.data.dto.response.PelsLoginMResponse

class LoginUserDao(private val db: SQLiteDatabase) {

    // 추가
    fun insert(user: PelsLoginMResponse) {
        val values = ContentValues().apply {
            put("USER_ID", user.userId)
            put("USER_NAME", user.userName)
            put("DEPT_NM", user.deptNm)
            put("DEPT_CD", user.deptCode)
            put("PLANT", user.plant)
            put("PLANT_DESC", user.plantDesc)
            put("UNIT_TYPE", user.unitType)
            put("TYPE_CD", user.typeCd)
            put("PCODE", user.pcode)
            put("TYPE_DESC", user.typeDesc)
            put("JIKJE5", user.jikje5)
            put("JIKJE3", user.jikje3)
            put("JIKJE4", user.jikje4)
            put("JIKJE1", user.jikje1)
            put("JIKJE2", user.jikje2)
            put("JJTXT1", user.jjtxt1)
            put("JJTXT2", user.jjtxt2)
            put("JJTXT3", user.jjtxt3)
            put("JJTXT4", user.jjtxt4)
            put("JJTXT5", user.jjtxt5)
            put("JJTXT", user.jjtxt)
            put("UPDATED_AT", System.currentTimeMillis())
        }

        db.insert("login_user_table", null, values)
    }

    // 삭제 (USER_ID 기준)
    fun delete(userId: String) {
        db.delete("login_user_table", "USER_ID = ?", arrayOf(userId))
    }

    // 전체 삭제
    fun deleteAll() {
        db.delete("login_user_table", null, null)
    }

    // 조회 (단건)
    fun get(userId: String): PelsLoginMResponse? {
        val cursor = db.rawQuery(
            "SELECT * FROM login_user_table WHERE USER_ID = ?",
            arrayOf(userId)
        )

        cursor.use {
            if (it.moveToFirst()) {
                return PelsLoginMResponse(
                    userId = it.getString(it.getColumnIndexOrThrow("USER_ID")),
                    userName = it.getString(it.getColumnIndexOrThrow("USER_NAME")),
                    deptNm = it.getString(it.getColumnIndexOrThrow("DEPT_NM")),
                    deptCode = it.getString(it.getColumnIndexOrThrow("DEPT_CD")),
                    plant = it.getString(it.getColumnIndexOrThrow("PLANT")),
                    plantDesc = it.getString(it.getColumnIndexOrThrow("PLANT_DESC")),
                    unitType = it.getString(it.getColumnIndexOrThrow("UNIT_TYPE")),
                    typeCd = it.getString(it.getColumnIndexOrThrow("TYPE_CD")),
                    pcode = it.getString(it.getColumnIndexOrThrow("PCODE")),
                    typeDesc = it.getString(it.getColumnIndexOrThrow("TYPE_DESC")),
                    jikje5 = it.getString(it.getColumnIndexOrThrow("JIKJE5")),
                    jikje3 = it.getString(it.getColumnIndexOrThrow("JIKJE3")),
                    jikje4 = it.getString(it.getColumnIndexOrThrow("JIKJE4")),
                    jikje1 = it.getString(it.getColumnIndexOrThrow("JIKJE1")),
                    jikje2 = it.getString(it.getColumnIndexOrThrow("JIKJE2")),
                    jjtxt1 = it.getString(it.getColumnIndexOrThrow("JJTXT1")),
                    jjtxt2 = it.getString(it.getColumnIndexOrThrow("JJTXT2")),
                    jjtxt3 = it.getString(it.getColumnIndexOrThrow("JJTXT3")),
                    jjtxt4 = it.getString(it.getColumnIndexOrThrow("JJTXT4")),
                    jjtxt5 = it.getString(it.getColumnIndexOrThrow("JJTXT5")),
                    jjtxt = it.getString(it.getColumnIndexOrThrow("JJTXT"))
                )
            }
        }
        return null
    }

    fun update(user: PelsLoginMResponse): Int {
        val values = ContentValues().apply {
            put("USER_NAME", user.userName)
            put("DEPT_NM", user.deptNm)
            put("DEPT_CD", user.deptCode)
            put("PLANT", user.plant)
            put("PLANT_DESC", user.plantDesc)
            put("UNIT_TYPE", user.unitType)
            put("TYPE_CD", user.typeCd)
            put("PCODE", user.pcode)
            put("TYPE_DESC", user.typeDesc)
            put("JIKJE5", user.jikje5)
            put("JIKJE3", user.jikje3)
            put("JIKJE4", user.jikje4)
            put("JIKJE1", user.jikje1)
            put("JIKJE2", user.jikje2)
            put("JJTXT1", user.jjtxt1)
            put("JJTXT2", user.jjtxt2)
            put("JJTXT3", user.jjtxt3)
            put("JJTXT4", user.jjtxt4)
            put("JJTXT5", user.jjtxt5)
            put("JJTXT", user.jjtxt)
            put("UPDATED_AT", System.currentTimeMillis())
        }

        return db.update(
            "login_user_table",
            values,
            "USER_ID = ?",
            arrayOf(user.userId)
        )
    }

    // 전체 조회
    fun getAll(): List<PelsLoginMResponse> {
        val list = mutableListOf<PelsLoginMResponse>()

        val cursor = db.rawQuery("SELECT * FROM login_user_table", null)

        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    PelsLoginMResponse(
                        userId = it.getString(it.getColumnIndexOrThrow("USER_ID")),
                        userName = it.getString(it.getColumnIndexOrThrow("USER_NAME")),
                        deptNm = it.getString(it.getColumnIndexOrThrow("DEPT_NM")),
                        deptCode = it.getString(it.getColumnIndexOrThrow("DEPT_CD")),
                        plant = it.getString(it.getColumnIndexOrThrow("PLANT")),
                        plantDesc = it.getString(it.getColumnIndexOrThrow("PLANT_DESC")),
                        unitType = it.getString(it.getColumnIndexOrThrow("UNIT_TYPE")),
                        typeCd = it.getString(it.getColumnIndexOrThrow("TYPE_CD")),
                        pcode = it.getString(it.getColumnIndexOrThrow("PCODE")),
                        typeDesc = it.getString(it.getColumnIndexOrThrow("TYPE_DESC")),
                        jikje5 = it.getString(it.getColumnIndexOrThrow("JIKJE5")),
                        jikje3 = it.getString(it.getColumnIndexOrThrow("JIKJE3")),
                        jikje4 = it.getString(it.getColumnIndexOrThrow("JIKJE4")),
                        jikje1 = it.getString(it.getColumnIndexOrThrow("JIKJE1")),
                        jikje2 = it.getString(it.getColumnIndexOrThrow("JIKJE2")),
                        jjtxt1 = it.getString(it.getColumnIndexOrThrow("JJTXT1")),
                        jjtxt2 = it.getString(it.getColumnIndexOrThrow("JJTXT2")),
                        jjtxt3 = it.getString(it.getColumnIndexOrThrow("JJTXT3")),
                        jjtxt4 = it.getString(it.getColumnIndexOrThrow("JJTXT4")),
                        jjtxt5 = it.getString(it.getColumnIndexOrThrow("JJTXT5")),
                        jjtxt = it.getString(it.getColumnIndexOrThrow("JJTXT"))
                    )
                )
            }
        }
        return list
    }
}