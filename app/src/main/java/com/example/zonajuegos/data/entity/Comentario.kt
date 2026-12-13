
package com.example.zonajuegos.data.entity

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Comentario(
    val id: String = "",
    val postId: String = "",
    val autorUid: String = "",
    val autorNombre: String = "",
    val autorFotoUrl: String? = null,
    val texto: String = "",
    val fechaServer: Any? = null
) {
    fun obtenerFechaLong(): Long {
        return when (val fecha = fechaServer) {
            is Timestamp -> fecha.toDate().time
            is Number -> fecha.toLong()
            else -> System.currentTimeMillis()
        }
    }
}
