package com.iu.radio_app.data.firebase

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug-Builds weisen sich bei App Check mit einem Debug-Token aus. Firebase AI Logic verlangt App Check.
 * Beim ersten Start steht das Token in Logcat („Enter this debug secret into the allow list …“).
 * Jede Person trägt es für ihr Gerät in der Firebase Console ein: App Check → Apps → Debug-Tokens verwalten.
 * Das Token ist geheim wie ein Passwort und gehört weder ins Repository noch in einen Chat.
 */
fun installAppCheck() {
    Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
