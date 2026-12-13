package com.example.zonajuegos.data.entity

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Modelo de datos que representa una publicación en el feed de la comunidad en Cloud Firestore.
 *
 * Se almacena en la colección `posts/{postId}`. Conecta la comunidad con la temática de videojuegos (R10).
 *
 * @property id Identificador del documento del post en Firestore.
 * @property autorUid UID de Firebase Auth del usuario creador.
 * @property autorNombre Nombre del autor de la publicación.
 * @property autorFotoUrl Foto de perfil del autor.
 * @property texto Contenido de texto de la publicación.
 * @property imagenUrl URL opcional de la imagen adjunta subida a Cloudinary (R7).
 * @property juegoVinculado Nombre del videojuego vinculado de la biblioteca o API (R10).
 * @property fechaServer Marca de tiempo asignada por el servidor (Timestamp o Long).
 * @property likesCount Contador de "Me gusta" recibidos (Long para compatibilidad exacta con Firestore R17).
 * @property likesArray Lista de UIDs de usuarios que han dado "Me gusta".
 */
@IgnoreExtraProperties
data class Publicacion(
    val id: String = "",
    val autorUid: String = "",
    val autorNombre: String = "",
    val autorFotoUrl: String? = null,
    val texto: String = "",
    val imagenUrl: String? = null,
    val juegoVinculado: String? = null,
    val fechaServer: Any? = null,
    val likesCount: Long = 0L,
    val likesArray: List<String> = emptyList(),
    val comentariosCount: Long = 0L
) {
    fun obtenerFechaLong(): Long {
        return when (val f = fechaServer) {
            is Timestamp -> f.toDate().time
            is Number -> f.toLong()
            else -> System.currentTimeMillis()
        }
    }
}
