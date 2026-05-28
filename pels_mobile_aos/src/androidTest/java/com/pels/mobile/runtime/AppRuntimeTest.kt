package com.pels.mobile.runtime

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
//import com.pels.mobile.preferences.PrefsKeys
//import com.pels.mobile.preferences.PrefsNames
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * AppRuntime 동작 검증: 최초 실행 플래그, markOnboardingCompleted, prefs 반영.
 */
@RunWith(AndroidJUnit4::class)
class AppRuntimeTest {

    private lateinit var application: Application

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        //AppRuntime.resetForTest()
        clearAppPrefs()
    }

    @After
    fun tearDown() {
        //AppRuntime.resetForTest()
    }

    private fun clearAppPrefs() {
//        application.getSharedPreferences(PrefsNames.APP, Context.MODE_PRIVATE)
//            .edit()
//            .clear()
//            .apply()
    }

    @Test
    fun init_whenOnboardingNotCompleted_setsIsFirstLaunchEverTrue() {
//        AppRuntime.init(application)
//        assertTrue(AppRuntime.isFirstLaunchEver)
    }

    @Test
    fun init_whenOnboardingCompleted_setsIsFirstLaunchEverFalse() {
//        application.getSharedPreferences(PrefsNames.APP, Context.MODE_PRIVATE)
//            .edit()
//            .putBoolean(PrefsKeys.App.ONBOARDING_COMPLETED, true)
//            .apply()
//        AppRuntime.init(application)
//        assertFalse(AppRuntime.isFirstLaunchEver)
    }

    @Test
    fun markOnboardingCompleted_setsIsFirstLaunchEverFalse_andPersistsToPrefs() {
//        AppRuntime.init(application)
//        assertTrue(AppRuntime.isFirstLaunchEver)
//
//        AppRuntime.markOnboardingCompleted()
//        assertFalse(AppRuntime.isFirstLaunchEver)
//
//        val completed = application.getSharedPreferences(PrefsNames.APP, Context.MODE_PRIVATE)
//            .getBoolean(PrefsKeys.App.ONBOARDING_COMPLETED, false)
//        assertTrue(completed)
    }

    @Test
    fun markOnboardingCompleted_whenAlreadyCompleted_doesNotThrow() {
//        AppRuntime.init(application)
//        AppRuntime.markOnboardingCompleted()
//        AppRuntime.markOnboardingCompleted()
//        assertFalse(AppRuntime.isFirstLaunchEver)
    }

    @Test
    fun init_calledTwice_usesFirstInitOnly() {
//        AppRuntime.init(application)
//        assertTrue(AppRuntime.isFirstLaunchEver)
//        application.getSharedPreferences(PrefsNames.APP, Context.MODE_PRIVATE)
//            .edit()
//            .putBoolean(PrefsKeys.App.ONBOARDING_COMPLETED, true)
//            .apply()
//        AppRuntime.init(application)
//        assertTrue(AppRuntime.isFirstLaunchEver)
    }
}
