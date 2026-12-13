package com.example.zonajuegos.data.remote

import android.content.Context
import com.google.gson.annotations.SerializedName
import okhttp3.Cache
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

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
 * Interceptor de OkHttp que implementa reintentos automáticos con backoff exponencial (1s, 2s, 4s).
 */
private class RetryInterceptor(private val maxRetries: Int = 3) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        var attempt = 0
        var backoffMs = 1000L
        var lastException: Exception? = null

        while (attempt < maxRetries) {
            try {
                val response = chain.proceed(chain.request())
                if (response.isSuccessful || response.code < 500) {
                    return response
                }
                response.close()
            } catch (e: Exception) {
                lastException = e
            }
            attempt++
            if (attempt < maxRetries) {
                try { Thread.sleep(backoffMs) } catch (_: InterruptedException) {}
                backoffMs *= 2
            }
        }
        throw lastException ?: IOException("Fallo tras $maxRetries reintentos con backoff exponencial.")
    }
}

/**
 * Singleton que gestiona la instancia optimizada del cliente Retrofit con OkHttp HTTP Cache,
 * reintentos con backoff exponencial e interceptor de User-Agent.
 */
object FreeToGameClient {
    private const val BASE_URL = "https://www.freetogame.com/api/"

    @Volatile
    private var instance: FreeToGameService? = null

    /**
     * Obtiene la instancia Singleton del servicio [FreeToGameService], configurando un cliente [OkHttpClient]
     * con User-Agent de navegador, reintentos exponenciales y caché HTTP de 10 MB.
     */
    fun getService(context: Context): FreeToGameService = instance ?: synchronized(this) {
        instance ?: run {
            val cacheSize = 10 * 1024 * 1024L // 10 MB de caché HTTP
            val okHttpClient = OkHttpClient.Builder()
                .cache(Cache(File(context.applicationContext.cacheDir, "freetogame_http_cache"), cacheSize))
                .addInterceptor(RetryInterceptor(3))
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        .build()
                    chain.proceed(request)
                }
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()

            Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(FreeToGameService::class.java)
        }.also { instance = it }
    }

    /** Respaldo estático con User-Agent y reintentos para retrocompatibilidad sin contexto. */
    val service: FreeToGameService
        get() = instance ?: run {
            val okHttpClient = OkHttpClient.Builder()
                .addInterceptor(RetryInterceptor(3))
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        .build()
                    chain.proceed(request)
                }
                .build()
            Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(FreeToGameService::class.java).also { instance = it }
        }
}
