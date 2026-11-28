package com.unal.nachoquest.ui.components

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

private const val PREFERENCIAS = "ajustes"
private const val CLAVE_VIBRACION = "vibracion_activada"

/** Patrones de vibración: tiempos alternos de espera y vibración, en milisegundos. */
enum class PatronVibracion(internal val tiempos: LongArray) {
    // Tres toques: el jugador acaba de quedar a menos de 75 m de un reto pendiente
    RETO_CERCA(longArrayOf(0, 90, 70, 90, 70, 220)),
    // Dos toques cortos: llegó al destino de «Cómo llegar»
    LLEGADA(longArrayOf(0, 70, 60, 70))
}

/**
 * Vibración del teléfono para avisos que el jugador puede no estar mirando (por ejemplo, con el
 * celular en la mano mientras camina). Se puede apagar desde el perfil; la preferencia se guarda
 * en el teléfono, igual que la de [Sonidos].
 */
object Vibracion {

    private var preferencias: SharedPreferences? = null
    private var vibrador: Vibrator? = null

    var activada: Boolean = true
        private set

    fun iniciar(context: Context) {
        val app = context.applicationContext
        preferencias = app.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
        activada = preferencias?.getBoolean(CLAVE_VIBRACION, true) ?: true
        vibrador = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            app.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            app.getSystemService(Vibrator::class.java)
        }
    }

    /** true si el teléfono tiene motor de vibración (las tabletas suelen no tenerlo). */
    val disponible: Boolean
        get() = vibrador?.hasVibrator() == true

    fun cambiarActivada(valor: Boolean) {
        activada = valor
        preferencias?.edit()?.putBoolean(CLAVE_VIBRACION, valor)?.apply()
    }

    fun vibrar(patron: PatronVibracion) {
        if (!activada) return
        val motor = vibrador?.takeIf { it.hasVibrator() } ?: return
        try {
            motor.vibrate(VibrationEffect.createWaveform(patron.tiempos, -1))
        } catch (_: RuntimeException) {
            // Algunos fabricantes bloquean la vibración (modo ahorro, no molestar): se sigue sin ella
        }
    }
}
