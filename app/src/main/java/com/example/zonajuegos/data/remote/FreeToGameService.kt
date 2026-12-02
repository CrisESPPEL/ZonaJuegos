package com.example.zonajuegos.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Data Transfer Object (DTO) que mapea los atributos JSON recibidos de la API FreeToGame.
 */
data class FreeToGameDto(
    val id: Int,
    val title: String,
    @SerializedName("short_description") val resumen: String? = null,
    val description: String? = null,
    val genre: String? = null,
    val platform: String? = null,
    val thumbnail: String? = null,
    @SerializedName("game_url") val urlJuego: String? = null,
    @SerializedName("freetogame_profile_url") val urlPerfil: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    @SerializedName("release_date") val fechaLanzamiento: String? = null,
    val screenshots: List<FreeToGameScreenshotDto>? = null,
    @SerializedName("minimum_system_requirements") val requisitos: FreeToGameRequirementsDto? = null
)

/**
 * DTO para capturas de pantalla individuales asociadas a un videojuego.
 */
data class FreeToGameScreenshotDto(
    val id: Int? = null,
    val image: String? = null
)

/**
 * DTO con las especificaciones técnicas y requisitos mínimos del sistema.
 */
data class FreeToGameRequirementsDto(
    val os: String? = null,
    val processor: String? = null,
    val memory: String? = null,
    val graphics: String? = null,
    val storage: String? = null
)

/**
 * Interfaz de servicio de Retrofit que define los endpoints HTTP para comunicarse con la API de FreeToGame.
 */
interface FreeToGameService {

    /**
     * Consulta el catálogo general de videojuegos filtrando opcionalmente por plataforma o categoría.
     */
    @GET("games")
    suspend fun listarJuegos(
        @Query("platform") plataforma: String? = null,
        @Query("category") categoria: String? = null
    ): Response<List<FreeToGameDto>>

    /**
     * Consulta la información detallada de un juego específico a través de su identificador.
     */
    @GET("game")
    suspend fun obtenerJuego(@Query("id") id: Int): Response<FreeToGameDto>
}

/**
 * Singleton que gestiona la instancia del cliente Retrofit para la API de FreeToGame.
 */
object FreeToGameClient {
    private const val BASE_URL = "https://www.freetogame.com/api/"

    /**
     * Instancia perezosa (`lazy`) del servicio [FreeToGameService] configurada con conversor Gson.
     */
    val service: FreeToGameService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FreeToGameService::class.java)
    }
}

