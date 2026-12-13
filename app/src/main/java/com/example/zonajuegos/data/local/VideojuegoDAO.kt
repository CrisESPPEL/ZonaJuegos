package com.example.zonajuegos.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.example.zonajuegos.data.entity.JuegoCatalogo
import com.example.zonajuegos.data.entity.Partida
import com.example.zonajuegos.data.entity.PartidaUbicacionDto
import com.example.zonajuegos.data.entity.PublicacionGuardada
import com.example.zonajuegos.data.entity.Videojuego
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) para abstraer el acceso a la base de datos Room.
 *
 * Proporciona métodos reactivos basados en [Flow] para observaciones continuas
 * y funciones suspendidas para operaciones de escritura/lectura asíncronas no bloqueantes.
 */
@Dao
interface VideojuegoDao {

    // =========================================================================
    // CONSULTAS Y OPERACIONES DEL CATÁLOGO CACHEADO (FreeToGame)
    // =========================================================================

    /**
     * Emite la lista de juegos del catálogo cacheados localmente ordenados por título.
     * Permite a la interfaz de usuario funcionar en modo offline.
     */
    @Query("SELECT * FROM catalogo_juegos ORDER BY titulo COLLATE NOCASE")
    fun observarCatalogo(): Flow<List<JuegoCatalogo>>

    /**
     * Obtiene una entrada individual del catálogo cacheado por su ID.
     */
    @Query("SELECT * FROM catalogo_juegos WHERE id = :id LIMIT 1")
    suspend fun obtenerJuegoCatalogo(id: Int): JuegoCatalogo?

    /**
     * Busca un juego en el catálogo cacheado por coincidencia parcial de título.
     */
    @Query("SELECT * FROM catalogo_juegos WHERE titulo LIKE :titulo LIMIT 1")
    suspend fun buscarPorTitulo(titulo: String): JuegoCatalogo?

    /**
     * Inserta o actualiza masivamente los registros de juegos descargados de la API.
     */
    @Upsert
    suspend fun guardarCatalogo(juegos: List<JuegoCatalogo>)

    /**
     * Inserta o actualiza el detalle de un juego individual del catálogo.
     */
    @Upsert
    suspend fun guardarJuegoCatalogo(juego: JuegoCatalogo)

    // =========================================================================
    // OPERACIONES DE LA BIBLIOTECA PERSONAL (Videojuego)
    // =========================================================================

    /**
     * Inserta un nuevo videojuego en la biblioteca personal.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(videojuego: Videojuego)

    /**
     * Elimina un videojuego específico de la biblioteca.
     */
    @Delete
    suspend fun eliminar(videojuego: Videojuego)

    /**
     * Emite en tiempo real la lista completa de videojuegos de la biblioteca del usuario ordenados por fecha de creación descendente.
     */
    @Query("SELECT * FROM videojuegos WHERE userId = :userId ORDER BY creadoEn DESC, id DESC")
    fun obtenerTodos(userId: String): Flow<List<Videojuego>>

    /**
     * Busca un videojuego de la biblioteca por su ID primario.
     */
    @Query("SELECT * FROM videojuegos WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: Int): Videojuego?

    /**
     * Recupera el último videojuego añadido a la biblioteca del usuario actual.
     */
    @Query("SELECT * FROM videojuegos WHERE userId = :userId ORDER BY creadoEn DESC, id DESC LIMIT 1")
    suspend fun obtenerUltimo(userId: String): Videojuego?

    /**
     * Actualiza el estado de progreso de un juego de la biblioteca.
     */
    @Query("UPDATE videojuegos SET estado = :estado WHERE id = :id")
    suspend fun guardarEstado(id: Int, estado: String)

    /**
     * Actualiza o vincula la URL del tráiler para un juego determinado.
     */
    @Query("UPDATE videojuegos SET trailerUrl = :url WHERE id = :id")
    suspend fun guardarTrailer(id: Int, url: String?)

    // =========================================================================
    // OPERACIONES DE PARTIDAS E HISTORIAL DE UBICACIÓN
    // =========================================================================

    /**
     * Obtiene el listado de partidas guardadas del usuario que cuentan con coordenadas de ubicación registradas.
     */
    @Query("SELECT partidas.* FROM partidas INNER JOIN videojuegos ON partidas.videojuegoId = videojuegos.id WHERE videojuegos.userId = :userId AND partidas.latitud IS NOT NULL AND partidas.longitud IS NOT NULL")
    suspend fun obtenerPartidasConUbicacion(userId: String): List<Partida>

    /**
     * Proyección liviana que recupera únicamente los IDs de juego y coordenadas para optimizar consultas de geolocalización.
     */
    @Query("SELECT partidas.videojuegoId, partidas.latitud, partidas.longitud FROM partidas INNER JOIN videojuegos ON partidas.videojuegoId = videojuegos.id WHERE videojuegos.userId = :userId AND partidas.latitud IS NOT NULL AND partidas.longitud IS NOT NULL")
    suspend fun obtenerPartidasConUbicacionDto(userId: String): List<PartidaUbicacionDto>

    /**
     * Inserta un nuevo registro de sesión de juego en la tabla de partidas.
     */
    @Insert
    suspend fun insertarPartida(partida: Partida)

    /**
     * Incrementa el contador de veces jugado de un videojuego y actualiza sus coordenadas
     * de última ubicación sin sobreescribirlas con valores nulos si no se especifican.
     */
    @Query("UPDATE videojuegos SET vecesJugado = vecesJugado + 1, latitud = COALESCE(:latitud, latitud), longitud = COALESCE(:longitud, longitud) WHERE id = :id")
    suspend fun registrarPartida(id: Int, latitud: Double?, longitud: Double?)

    // =========================================================================
    // OPERACIONES DE POSTS GUARDADOS OFFLINE (Ampliación R16)
    // =========================================================================

    @Query("SELECT * FROM posts_guardados ORDER BY fecha DESC")
    fun observarPostsGuardados(): Flow<List<PublicacionGuardada>>

    @Upsert
    suspend fun guardarPostOffline(post: PublicacionGuardada)

    @Delete
    suspend fun eliminarPostOffline(post: PublicacionGuardada)
}

