package com.example.zonajuegos.data.entity

import com.example.zonajuegos.data.entity.Videojuego
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad de Room que representa el registro individual de una sesión de juego jugada localmente.
 *
 * Almacenar un registro por cada sesión de juego permite llevar un recuento exacto de frecuencia
 * y registrar las coordenadas geográficas aproximadas donde tuvo lugar cada sesión,
 * manteniendo una relación de clave foránea en cascada con la entidad [Videojuego].
 *
 * @property id Identificador clave primaria autogenerado por SQLite.
 * @property videojuegoId Identificador del juego al que pertenece esta sesión de juego (clave foránea).
 * @property latitud Coordenada de latitud aproximada registrada al guardar la sesión.
 * @property longitud Coordenada de longitud aproximada registrada al guardar la sesión.
 * @property fecha Marca de tiempo Unix en milisegundos cuando se registró la partida.
 */
@Entity(
    tableName = "partidas",
    foreignKeys = [
        ForeignKey(
            entity = Videojuego::class,
            parentColumns = ["id"],
            childColumns = ["videojuegoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("videojuegoId")]
)
data class Partida(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val videojuegoId: Int,
    val latitud: Double,
    val longitud: Double,
    val fecha: Long = System.currentTimeMillis()
)

/**
 * DTO liviano para proyecciones de Room que contienen únicamente campos geográficos.
 */
data class PartidaUbicacionDto(
    val videojuegoId: Int,
    val latitud: Double,
    val longitud: Double
)

