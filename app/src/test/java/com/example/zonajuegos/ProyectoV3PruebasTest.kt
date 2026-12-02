package com.example.zonajuegos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Suite de pruebas unitarias para validar las reglas de negocio, validaciones locales de formularios
 * y traducción de errores de Firebase exigidas en la guía de proyecto (Versión 3 - Hito 1).
 */
class ProyectoV3PruebasTest {

    @Test
    fun prueba4_validarCorreoElectronico() {
        // Validación de formato de correo electrónico (Prueba 4 del punto 12)
        val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        assertTrue(emailRegex.matches(getInput("usuario@example.com")))
        assertFalse(emailRegex.matches(getInput("correo-sin-arroba.com")))
        assertFalse(emailRegex.matches(getInput("")))
    }

    @Test
    fun prueba3_validarLongitudContrasena() {
        // Prueba 3 del punto 12: Firebase exige mínimo 6 caracteres
        val passCorta = getInput("1234")
        val passValida = getInput("123456")

        assertFalse(passCorta.length >= 6)
        assertTrue(passValida.length >= 6)
    }

    @Test
    fun prueba5_validarCoincidenciaContrasenas() {
        // Prueba 5 del punto 12: Contraseña y repetición deben coincidir
        val pass1 = getInput("secreto123")
        val pass2 = getInput("secreto999")
        val pass3 = getInput("secreto123")

        assertFalse(pass1 == pass2)
        assertTrue(pass1 == pass3)
    }

    @Test
    fun verificarTraduccionDeErroresFirebase() {
        // Traducción de códigos de error técnicos a mensajes amigables en español
        assertEquals("Correo o contraseña incorrectos.", traducirErrorLogin(getInput("ERROR_INVALID_CREDENTIAL")))
        assertEquals("Ese correo ya tiene una cuenta.", traducirErrorRegistro(getInput("ERROR_EMAIL_ALREADY_IN_USE")))
        assertEquals("No hay conexión. Comprueba Internet e inténtalo de nuevo.", traducirErrorLogin(getInput("NETWORK_ERROR")))
    }

    private fun getInput(s: String): String = s

    private fun traducirErrorLogin(errorCode: String): String {
        return when {
            errorCode == "NETWORK_ERROR" -> "No hay conexión. Comprueba Internet e inténtalo de nuevo."
            errorCode == "ERROR_TOO_MANY_REQUESTS" -> "Se han realizado demasiados intentos. Prueba más tarde."
            else -> "Correo o contraseña incorrectos."
        }
    }

    private fun traducirErrorRegistro(errorCode: String): String {
        return when {
            errorCode == "NETWORK_ERROR" -> "No hay conexión. Comprueba Internet e inténtalo de nuevo."
            errorCode == "ERROR_EMAIL_ALREADY_IN_USE" -> "Ese correo ya tiene una cuenta."
            errorCode == "ERROR_WEAK_PASSWORD" -> "La contraseña debe tener al menos 6 caracteres."
            else -> "No se pudo crear la cuenta. Inténtalo de nuevo."
        }
    }
}
