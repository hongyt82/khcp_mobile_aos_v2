package com.pels.mobile.db.util

import android.database.Cursor

fun Cursor.getStringOrNull(column: String): String? {

    val index = getColumnIndex(column)
    if (index == -1) return null

    return if (isNull(index)) null else getString(index)
}

fun Cursor.getIntOrNull(column: String): Int? {

    val index = getColumnIndex(column)
    if (index == -1) return null

    return if (isNull(index)) null else getInt(index)
}