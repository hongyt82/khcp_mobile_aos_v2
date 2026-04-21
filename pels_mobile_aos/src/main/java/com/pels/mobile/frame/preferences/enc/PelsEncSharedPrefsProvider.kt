package com.pels.mobile.frame.preferences.enc

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * 암호화 SharedPreferences 진입점 (싱글톤).
 * 저장 시 암호화, 조회 시 복호화되어 평문으로 반환.
 * 평문 [com.pels.mobile.frame.preferences.PelsSharedPrefsProvider] 와 별도.
 */
class PelsEncSharedPrefsProvider private constructor(context: Context) {

    private val appContext = context.applicationContext

    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val encPrefsCache = mutableMapOf<String, SharedPreferences>()

    fun getEncPrefs(name: String): SharedPreferences {
        return synchronized(encPrefsCache) {
            encPrefsCache.getOrPut(name) {
                EncryptedSharedPreferences.create(
                    appContext,
                    name,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            }
        }
    }

    fun getEncTyped(name: String): PelsEncTypedPrefs =
        PelsEncTypedPrefs(getEncPrefs(name))

    fun getSessionEncTyped(): PelsEncTypedPrefs = getEncTyped(PelsEncPrefsNames.SESSION)
    fun getUserEncTyped(): PelsEncTypedPrefs = getEncTyped(PelsEncPrefsNames.USER)
    fun getAppEncTyped(): PelsEncTypedPrefs = getEncTyped(PelsEncPrefsNames.APP)

    companion object {
        @Volatile
        private var instance: PelsEncSharedPrefsProvider? = null

        fun getInstance(context: Context): PelsEncSharedPrefsProvider =
            instance ?: synchronized(this) {
                instance ?: PelsEncSharedPrefsProvider(context.applicationContext).also {
                    instance = it
                }
            }
    }
}
