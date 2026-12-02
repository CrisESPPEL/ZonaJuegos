package com.example.zonajuegos.data.repository

import android.content.Context
import com.example.zonajuegos.data.entity.Partida
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.local.VideojuegoDao
import com.example.zonajuegos.data.local.VideojuegoDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Repositorio encargada de gestionar los datos locales de la biblioteca personal de videojuegos y sus partidas.
 *
 * Utiliza [Dispatchers.IO] para asegurar que todas las operaciones de acceso a base de datos
 * se ejecuten fuera del hilo principal de la interfaz de usuario.
 *
 * @property dao Instancia del Data Access Object [VideojuegoDao].
 */
class BibliotecaRepository(private val dao: VideojuegoDao) {

    /**
     * Devuelve un flujo reactivo [Flow] con la lista actualizada de juegos de la biblioteca.
     */
    fun observarJuegos(): Flow<List<Videojuego>> = dao.obtenerTodos()

    /** Inserta un nuevo videojuego en la biblioteca personal. */
    suspend fun insertar(juego: Videojuego) = withContext(Dispatchers.IO) {
        dao.insertar(juego)
    }

    /** Recupera un videojuego por su identificador primario. */
    suspend fun obtenerPorId(id: Int): Videojuego? = withContext(Dispatchers.IO) {
        dao.obtenerPorId(id)
    }

    /** Actualiza el estado de progreso de un juego determinado. */
    suspend fun guardarEstado(id: Int, estado: String) = withContext(Dispatchers.IO) {
        dao.guardarEstado(id, estado)
    }

    /** Actualiza la URL del tráiler guardada para un juego. */
    suspend fun guardarTrailer(id: Int, url: String?) = withContext(Dispatchers.IO) {
        dao.guardarTrailer(id, url)
    }

    /** Obtiene todas las partidas que tienen registradas coordenadas de ubicación. */
    suspend fun partidasConUbicacion(): List<Partida> = withContext(Dispatchers.IO) {
        dao.obtenerPartidasConUbicacion()
    }

    /**
     * Registra el incremento de partida de un juego y persiste una nueva entrada en el historial de partidas
     * si se disponen de coordenadas geográficas válidas.
     */
    suspend fun registrarPartida(id: Int, latitud: Double?, longitud: Double?) = withContext(Dispatchers.IO) {
        dao.registrarPartida(id, latitud, longitud)
        if (latitud != null && longitud != null) {
            dao.insertarPartida(Partida(videojuegoId = id, latitud = latitud, longitud = longitud))
        }
    }
}

/**
 * Proveedor de dependencias para crear instancias del repositorio [BibliotecaRepository].
 */
object BibliotecaDependencies {
    /**
     * Genera una instancia de [BibliotecaRepository] utilizando la base de datos Room del contexto proporcionado.
     */
    fun repository(context: Context) = BibliotecaRepository(
        VideojuegoDatabase.getDatabase(context).videojuegoDao()
    )
}

