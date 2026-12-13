package com.example.zonajuegos.data.repository

import android.content.Context
import com.example.zonajuegos.data.entity.JuegoCatalogo
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.local.VideojuegoDao
import com.example.zonajuegos.data.local.VideojuegoDatabase
import com.example.zonajuegos.data.remote.FreeToGameClient
import com.example.zonajuegos.data.remote.FreeToGameDto
import com.example.zonajuegos.data.remote.FreeToGameService
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Repositorio del catálogo online que implementa el patrón Single Source of Truth (SSOT).
 *
 * Sincroniza los datos provenientes de la API remota FreeToGame con la base de datos local Room
 * para proporcionar capacidades offline transparentes mediante [Dispatchers.IO].
 *
 * @property dao Instancia del Data Access Object local.
 * @property servicio Cliente de la API remota FreeToGame.
 */
class CatalogoRepository(
    private val dao: VideojuegoDao,
    private val servicio: FreeToGameService
) {
    private val gson = Gson()

    /**
     * Observa el catálogo guardado en la base de datos local como un flujo [Flow].
     */
    fun observarCatalogo(): Flow<List<JuegoCatalogo>> = dao.observarCatalogo()

    /**
     * Realiza una petición de red para actualizar el catálogo local según los filtros de plataforma y categoría.
     *
     * @throws IOException Si ocurre un error de red o la respuesta HTTP no es exitosa.
     */
    suspend fun actualizarCatalogo(plataforma: String?, categoria: String?) = withContext(Dispatchers.IO) {
        val respuesta = servicio.listarJuegos(plataforma, categoria)
        if (!respuesta.isSuccessful) {
            throw IOException("FreeToGame respondió con HTTP ${respuesta.code()}.")
        }

        val lista = respuesta.body() ?: throw IOException("FreeToGame devolvió una lista vacía.")
        dao.guardarCatalogo(lista.mapNotNull(::convertir))
    }

    /**
     * Recupera el detalle de un juego específico.
     * Intenta primero consultar la API remota y actualizar Room; si falla por red, recurre al almacenamiento local.
     */
    suspend fun obtenerDetalle(id: Int): JuegoCatalogo = withContext(Dispatchers.IO) {
        try {
            val respuesta = servicio.obtenerJuego(id)
            if (respuesta.isSuccessful) {
                respuesta.body()?.let { dto ->
                    convertir(dto)?.let { juego ->
                        dao.guardarJuegoCatalogo(juego)
                        return@withContext juego
                    }
                }
            }
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: Exception) {
            // Respaldo offline mediante la consulta en base de datos local.
        }

        dao.obtenerJuegoCatalogo(id)
            ?: throw IOException("No hay conexión ni una ficha guardada para este juego.")
    }

    /**
     * Convierte una entrada del catálogo en un objeto [Videojuego] de la biblioteca personal del usuario.
     */
    suspend fun anadirALaColeccion(id: Int) = withContext(Dispatchers.IO) {
        val juego = dao.obtenerJuegoCatalogo(id)
            ?: throw IOException("Primero hay que cargar la ficha del juego.")

        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        dao.insertar(
            Videojuego(
                titulo = juego.titulo,
                genero = juego.genero.ifBlank { "Otros" },
                plataforma = normalizarPlataforma(juego.plataforma),
                imagenUrl = juego.miniaturaUrl,
                urlJuego = juego.urlJuego,
                userId = currentUserId
            )
        )
    }

    /**
     * Transforma un [FreeToGameDto] remoto en la entidad persistible [JuegoCatalogo].
     */
    private fun convertir(dto: FreeToGameDto): JuegoCatalogo? {
        if (dto.id <= 0 || dto.title.isBlank()) return null

        return JuegoCatalogo(
            id = dto.id,
            titulo = dto.title,
            resumen = dto.resumen.orEmpty(),
            descripcion = dto.description.orEmpty(),
            genero = dto.genre.orEmpty(),
            plataforma = dto.platform.orEmpty(),
            miniaturaUrl = dto.thumbnail,
            imagenesJson = gson.toJson(dto.screenshots.orEmpty()),
            desarrollador = dto.developer.orEmpty(),
            editor = dto.publisher.orEmpty(),
            fechaLanzamiento = dto.fechaLanzamiento.orEmpty(),
            urlJuego = dto.urlJuego ?: dto.urlPerfil.orEmpty(),
            requisitosMinimos = gson.toJson(dto.requisitos)
        )
    }

    /**
     * Normaliza los textos de plataformas proporcionados por la API a la taxonomía utilizada en la aplicación.
     */
    private fun normalizarPlataforma(plataforma: String): String = when {
        plataforma.contains("windows", ignoreCase = true) -> "PC"
        plataforma.contains("browser", ignoreCase = true) || plataforma.contains("web", ignoreCase = true) -> "Navegador"
        else -> plataforma.ifBlank { "PC" }
    }
}

/**
 * Proveedor de dependencias para la instanciación de [CatalogoRepository].
 */
object CatalogoDependencies {
    @Volatile
    private var instance: CatalogoRepository? = null

    fun repository(context: Context): CatalogoRepository = instance ?: synchronized(this) {
        instance ?: CatalogoRepository(
            dao = VideojuegoDatabase.getDatabase(context).videojuegoDao(),
            servicio = FreeToGameClient.getService(context)
        ).also { instance = it }
    }
}
