package com.pels.mobile.frame.preferences.enc

import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * 암호화 SharedPreferences 자료형별 get/put 래퍼.
 * 저장 시 암호화, 조회 시 복호화되어 평문으로 반환. API는 [com.pels.mobile.frame.preferences.PelsTypedPrefs] 와 동일.
 */
class PelsEncTypedPrefs(private val prefs: SharedPreferences) {

    fun getString(key: String, default: String? = null): String? =
        prefs.getString(key, default)

    fun putString(key: String, value: String?) {
        prefs.edit { putString(key, value) }
    }

    fun getInt(key: String, default: Int = 0): Int =
        prefs.getInt(key, default)

    fun putInt(key: String, value: Int) {
        prefs.edit { putInt(key, value) }
    }

    fun getLong(key: String, default: Long = 0L): Long =
        prefs.getLong(key, default)

    fun putLong(key: String, value: Long) {
        prefs.edit { putLong(key, value) }
    }

    fun getFloat(key: String, default: Float = 0f): Float =
        prefs.getFloat(key, default)

    fun putFloat(key: String, value: Float) {
        prefs.edit { putFloat(key, value) }
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean =
        prefs.getBoolean(key, default)

    fun putBoolean(key: String, value: Boolean) {
        prefs.edit { putBoolean(key, value) }
    }

    fun getStringSet(key: String, default: Set<String>? = null): Set<String>? =
        prefs.getStringSet(key, default)

    fun putStringSet(key: String, value: Set<String>?) {
        prefs.edit { putStringSet(key, value) }
    }

    fun remove(key: String) {
        prefs.edit { remove(key) }
    }

    fun clear() {
        prefs.edit { clear() }
    }

    fun contains(key: String): Boolean = prefs.contains(key)
}
