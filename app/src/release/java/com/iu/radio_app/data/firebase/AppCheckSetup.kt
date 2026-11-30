package com.iu.radio_app.data.firebase

/**
 * Release-Builds haben keinen App-Check-Anbieter: Play Integrity braucht einen Eintrag im Play Store,
 * den es laut ADR 011 nicht gibt. Firebase AI Logic lehnt Anfragen aus Release-Builds daher ab.
 */
fun installAppCheck() = Unit
