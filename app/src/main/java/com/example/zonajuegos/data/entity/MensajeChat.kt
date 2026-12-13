package com.example.zonajuegos.data.entity

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Modelo de datos que representa un mensaje individual dentro de una conversación de chat en tiempo real.
 *
 * Se almacena en la subcolección `conversaciones/{chatId}/mensajes/{mensajeId}` (R8).
 *
 * @property id Identificador del mensaje en Firestore.
 * @property emisorUid UID del usuario que envía el mensaje.
 * @property receptorUid UID del usuario que recibe el mensaje.
 * @property texto Contenido del mensaje de texto.
 * @property fechaServer Marca de tiempo en milisegundos cuando fue enviado el mensaje.
 */
@IgnoreExtraProperties
data class MensajeChat(
    val id: String = "",
    val emisorUid: String = "",
    val receptorUid: String = "",
    val texto: String = "",
    val fechaServer: Any? = null
) {
    fun obtenerFechaLong(): Long {
        return when (val f = fechaServer) {
            is Timestamp -> f.toDate().time
            is Number -> f.toLong()
            else -> System.currentTimeMillis()
        }
    }
}
