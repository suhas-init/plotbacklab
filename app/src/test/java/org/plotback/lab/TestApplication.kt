package org.plotback.lab

import android.app.Application

/** Existing UI tests start past the first-launch introduction. IntroUiTest clears this flag to test the introduction itself. */
class TestApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        org.plotback.lab.domain.Spoken.hindi = false
        getSharedPreferences(AppLanguage.PREFS, MODE_PRIVATE).edit().putBoolean("onboarded", true).commit()
    }
}
