package com.example.zonajuegos.data.entity

import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Modelo de datos que representa el perfil de un usuario dentro de la comunidad en Cloud Firestore.
 *
 * Se almacena en la colección `usuarios/{userId}` con el UID de Firebase Auth como clave primaria.
 *
 * @property uid Identificador único de Firebase Authentication.
 * @property nombre Nombre visible del usuario o jugador.
 * @property correo Dirección de correo electrónico asociada.
 * @property descripcion Biografía o descripción del perfil de jugador.
 * @property fotoUrl URL de la foto de perfil alojada en Cloudinary.
 * @property fechaRegistro Marca de tiempo Unix de creación de la cuenta.
 */
@IgnoreExtraProperties
data class UsuarioComunidad(
    val uid: String = "",
    val nombre: String = "",
    val correo: String = "",
    val descripcion: String = "Jugador de ZonaJuegos",
    val fotoUrl: String? = null,
    val fechaRegistro: Long = System.currentTimeMillis()
)
