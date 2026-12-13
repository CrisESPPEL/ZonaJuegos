package com.example.zonajuegos

import com.example.zonajuegos.data.entity.Conversacion
import com.example.zonajuegos.data.entity.MensajeChat
import com.example.zonajuegos.data.entity.Publicacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Suite de pruebas unitarias para validar las funciones de los nuevos modelos y utilidades
 * de la comunidad (R4, R8, R15, R17).
 */
class ComunidadYModeloTest {

    @Test
    fun testObtenerFechaLongPublicacion() {
        val postConLong = Publicacion(fechaServer = 1700000000000L)
        assertEquals(1700000000000L, postConLong.obtenerFechaLong())

        val postConNulo = Publicacion(fechaServer = null)
        assertTrue(postConNulo.obtenerFechaLong() > 0L)
    }

    @Test
    fun testObtenerFechaLongMensaje() {
        val mensaje = MensajeChat(fechaServer = 1600000000000L)
        assertEquals(1600000000000L, mensaje.obtenerFechaLong())
    }

    @Test
    fun testObtenerFechaLongConversacion() {
        val conversacion = Conversacion(fechaUltimo = 1500000000000L)
        assertEquals(1500000000000L, conversacion.obtenerFechaLong())
    }

    @Test
    fun testLogicaLikePublicacion() {
        val post = Publicacion(id = "p1", likesCount = 2L, likesArray = listOf("userA", "userB"))
        val myUid = "userC"

        val likes = post.likesArray.toMutableList()
        val nuevoCount: Long
        if (likes.contains(myUid)) {
            likes.remove(myUid)
            nuevoCount = (post.likesCount - 1).coerceAtLeast(0L)
        } else {
            likes.add(myUid)
            nuevoCount = post.likesCount + 1L
        }

        assertEquals(3L, nuevoCount)
        assertTrue(likes.contains("userC"))
    }
}
