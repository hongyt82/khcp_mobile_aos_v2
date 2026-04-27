package com.mock.ssotest

import android.app.Application

/**
 * 앱에서 어떠한 오류 발생후 ANR 되거나 해서 문제 발생후
 * 재시작하는 경우 대비 => 이전에 문제발생하기 앱 종료전에
 * Shared 에 저정된 UserInfo 가 저장되어 있다면 해당 정보를 가져옴.
 * (사용자가 앱을 직접 종료하거나 프로세스를 의도적으로 내린 경우는 제외한다.)
 */
class SsotestMockupApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // 앱 프로세스 시작 시점에 이전 UserInfo 가 있으면 복원
        MPortalInstanceStore.restoreUserInfoIfExists(applicationContext)
    }
}

