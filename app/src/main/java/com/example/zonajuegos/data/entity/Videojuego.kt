package com.example.zonajuegos.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad principal de Room que representa un videojuego perteneciente a la biblioteca personal del usuario.
 *
 * Mapea la tabla `videojuegos` e incluye campos para la gestión de metadatos, estado de progreso,
 * carátulas personalizadas o remotas, contadores de partidas y coordenadas geográficas de la última sesión.
 *
 * @property id Identificador clave primaria autogenerado por SQLite.
 * @property titulo Nombre del videojuego visible en las pantallas de biblioteca y detalle.
 * @property genero Categoría o género del título (p. ej., Acción, Rol, Carreras).
 * @property plataforma Plataforma de destino (PC, PlayStation, Xbox, Nintendo).
 * @property imagenUri URI local o persistente de la carátula capturada o seleccionada de la galería.
 * @property imagenUrl URL remota de la miniatura si el juego proviene del catálogo online.
 * @property rawgId Identificador heredado para compatibilidad con versiones previas.
 * @property trailerUrl Enlace web o vídeo promocional conservado de versiones anteriores.
 * @property urlJuego Enlace oficial a la ficha web del juego.
 * @property tiempoCompletar Estimación o duración aproximada introducida por el usuario.
 * @property tieneLogros Booleano que indica si se ha registrado la presencia de logros/trofeos.
 * @property numeroLogros Cantidad total de logros disponibles (opcional).
 * @property estado Estado de progreso actual (p. ej., "No jugado", "Jugando", "Completado").
 * @property creadoEn Marca de tiempo Unix de creación del registro para ordenación cronológica.
 * @property vecesJugado Contador acumulado de partidas o sesiones de juego registradas.
 * @property latitud Coordenada de latitud de la última partida guardada.
 * @property longitud Coordenada de longitud de la última partida guardada.
 */
@Entity(tableName = "videojuegos", indices = [Index("userId")])
data class Videojuego(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val titulo: String,
    val genero: String,
    val plataforma: String,

    val imagenUri: String? = null,
    val imagenUrl: String? = null,
    val rawgId: Int? = null,
    val trailerUrl: String? = null,
    val urlJuego: String? = null,
    val tiempoCompletar: String? = null,

    @ColumnInfo(defaultValue = "0")
    val tieneLogros: Boolean = false,

    val numeroLogros: Int? = null,

    @ColumnInfo(defaultValue = "'No jugado'")
    val estado: String = "No jugado",

    @ColumnInfo(defaultValue = "0")
    val creadoEn: Long = System.currentTimeMillis(),

    @ColumnInfo(defaultValue = "0")
    val vecesJugado: Int = 0,

    val latitud: Double? = null,
    val longitud: Double? = null,

    /** Identificador de usuario de Firebase Auth para aislar las bibliotecas por cuenta. */
    @ColumnInfo(defaultValue = "")
    val userId: String = ""
)


