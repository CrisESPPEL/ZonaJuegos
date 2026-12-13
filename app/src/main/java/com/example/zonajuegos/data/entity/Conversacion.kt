package com.example.zonajuegos.data.entity

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Modelo de datos que representa una conversación de chat activa entre dos usuarios (R15).
 *
 * Se almacena en la colección `conversaciones/{chatId}`.
 *
 * @property chatId Identificador único calculado combinando alfabéticamente los UIDs de los dos participantes.
 * @property participantes Lista con los dos UIDs de los usuarios que forman el chat.
 * @property ultimoMensaje Fragmento del último mensaje enviado.
 * @property fechaUltimo Marca de tiempo de la última actividad del chat.
 */
@IgnoreExtraProperties
data class Conversacion(
    val chatId: String = "",
    val participantes: List<String> = emptyList(),
    val ultimoMensaje: String = "",
    val fechaUltimo: Any? = null
) {
    fun obtenerFechaLong(): Long {
        return when (val f = fechaUltimo) {
            is Timestamp -> f.toDate().time
            is Number -> f.toLong()
            else -> System.currentTimeMillis()
        }
    }
}
