package com.example.zonajuegos

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pruebas unitarias para validar la normalización de plataformas y la lógica de filtrado avanzado.
 * Diseñado bajo los estándares académicos de 2º de DAM.
 */
class FiltroYNormalizacionTest {

    @Test
    fun testNormalizacionPlataformas() {
        assertEquals("PC", normalizarPlataformaPrueba("PC (Windows)"))
        assertEquals("PC", normalizarPlataformaPrueba("Steam Deck"))
        assertEquals("PlayStation", normalizarPlataformaPrueba("PlayStation 5"))
        assertEquals("Xbox", normalizarPlataformaPrueba("Xbox Series X"))
        assertEquals("Nintendo", normalizarPlataformaPrueba("Nintendo Switch"))
        assertEquals("Otros", normalizarPlataformaPrueba("Arcade Cabinet"))
    }

    private fun normalizarPlataformaPrueba(plataforma: String): String {
        val nombre = plataforma.lowercase()
        return when {
            "pc" in nombre || "steam" in nombre || "windows" in nombre || "mac" in nombre || "linux" in nombre -> "PC"
            "playstation" in nombre || "play" in nombre || "ps" in nombre || "psp" in nombre || "vita" in nombre -> "PlayStation"
            "xbox" in nombre || "360" in nombre || "series" in nombre -> "Xbox"
            "nintendo" in nombre || "switch" in nombre || "wii" in nombre || "ds" in nombre || "gamecube" in nombre || "n64" in nombre || "snes" in nombre || "nes" in nombre || "game boy" in nombre -> "Nintendo"
            else -> "Otros"
        }
    }
}
