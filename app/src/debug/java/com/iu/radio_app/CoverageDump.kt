package com.iu.radio_app

import android.content.Context
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import java.io.File

/**
 * Nur Debug-Builds: Ist die App für die Messung des E2E-Tests gebaut (`-Pradio.e2eCoverage=true`),
 * schreibt sie die Abdeckung von JaCoCo nach `files/coverage.ec`, sobald sie in den Hintergrund geht.
 * Das Skript e2e/happy-path.sh holt die Datei danach vom Gerät. Ohne Messung tut die Funktion nichts.
 */
fun installCoverageDump(context: Context) {
    // Die Laufzeit von JaCoCo gibt es nur in der instrumentierten App, deshalb über Reflection
    val agent = runCatching { Class.forName(JACOCO_RT).getMethod("getAgent").invoke(null) }.getOrNull() ?: return
    val getExecutionData = Class.forName(JACOCO_AGENT).getMethod("getExecutionData", Boolean::class.javaPrimitiveType)
    ProcessLifecycleOwner.get().lifecycle.addObserver(
        object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                runCatching {
                    // false: Zähler nicht zurücksetzen, die Datei enthält immer alles seit dem Start der App
                    val data = getExecutionData.invoke(agent, false) as ByteArray
                    File(context.filesDir, FILE).writeBytes(data)
                }.onSuccess { Log.i(TAG, "Abdeckung gespeichert") }
                    .onFailure { Log.w(TAG, "Abdeckung nicht gespeichert", it) }
            }
        },
    )
}

private const val JACOCO_RT = "org.jacoco.agent.rt.RT"
private const val JACOCO_AGENT = "org.jacoco.agent.rt.IAgent"
private const val FILE = "coverage.ec"
private const val TAG = "CoverageDump"
