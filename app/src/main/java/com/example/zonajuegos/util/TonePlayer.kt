package com.example.zonajuegos.util

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

/**
 * Utilidad eficiente para reproducir tonos de confirmación adaptados a la plataforma
 * utilizando un único hilo de manejo y control de liberación de recursos de [ToneGenerator].
 */
object TonePlayer {

    private val handler = Handler(Looper.getMainLooper())

    /**
     * Reproduce una secuencia de tonos acústicos según la plataforma seleccionada.
     *
     * @platforma Nombre de la plataforma del videojuego añadido.
     */
    fun reproducirSonido(plataforma: String) {
        val tonos = when {
            "pc" in plataforma.lowercase() -> listOf(ToneGenerator.TONE_PROP_ACK)
            "play" in plataforma.lowercase() -> listOf(ToneGenerator.TONE_PROP_BEEP, ToneGenerator.TONE_PROP_ACK)
            "xbox" in plataforma.lowercase() -> listOf(ToneGenerator.TONE_PROP_NACK)
            "nintendo" in plataforma.lowercase() || "switch" in plataforma.lowercase() ->
                listOf(ToneGenerator.TONE_PROP_BEEP2, ToneGenerator.TONE_PROP_BEEP)
            else -> listOf(ToneGenerator.TONE_PROP_BEEP)
        }

        try {
            val generador = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            fun siguiente(indice: Int) {
                if (indice >= tonos.size) {
                    try {
                        generador.release()
                    } catch (_: Exception) {
                    }
                } else {
                    try {
                        generador.startTone(tonos[indice], 120)
                        handler.postDelayed({ siguiente(indice + 1) }, 160)
                    } catch (_: Exception) {
                        generador.release()
                    }
                }
            }
            siguiente(0)
        } catch (_: Exception) {
            // Maneja dispositivos sin soporte de audio de notificaciones.
        }
    }
}
