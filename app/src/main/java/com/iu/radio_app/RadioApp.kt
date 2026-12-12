package com.iu.radio_app

import android.app.Application
import com.iu.radio_app.data.firebase.installAppCheck
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class RadioApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Vor der ersten Firebase-Anfrage, im Stub-Modus wird Firebase nicht genutzt
        if (!BuildConfig.USE_STUBS) installAppCheck()
        // Nur in der für den E2E-Test instrumentierten App aktiv
        installCoverageDump(this)
    }
}
