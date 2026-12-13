package com.example.zonajuegos.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidad de Room para cumplir con la ampliación R16 (Room para algo con sentido):
 * Permite almacenar publicaciones favoritas o del feed localmente para poder leerlas sin conexión.
 */
@Entity(tableName = "posts_guardados")
data class PublicacionGuardada(
    @PrimaryKey
    val id: String,
    val autorNombre: String,
    val texto: String,
    val imagenUrl: String? = null,
    val juegoVinculado: String? = null,
    val fecha: Long = System.currentTimeMillis()
)
