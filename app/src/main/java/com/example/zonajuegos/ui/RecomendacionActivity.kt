package com.example.zonajuegos.ui

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.util.ImageLoader
import com.example.zonajuegos.util.NavigationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.random.Random

/**
 * Pantalla que genera una recomendación de juego basada en la proximidad geográfica de partidas anteriores.
 *
 * Utiliza el sensor o proveedor de ubicación del dispositivo para calcular distancias según la fórmula de Haversine.
 */
class RecomendacionActivity : AppCompatActivity() {

    private lateinit var bibliotecaViewModel: BibliotecaViewModel
    private lateinit var botonBuscar: Button
    private lateinit var imagen: ImageView
    private lateinit var titulo: TextView
    private lateinit var motivo: TextView
    private lateinit var ubicacionTexto: TextView

    /** RegisterForActivityResult para la solicitud del permiso de ubicación. */
    private val permisoUbicacion = registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        buscarRecomendacion(usandoUbicacion = concedido)
    }

    companion object {
        /** Radio de búsqueda predeterminado en metros (5 km). */
        private const val RADIO_ZONA_METROS = 5_000f

        /** Umbral de validez de ubicación reciente en caché (2 minutos). */
        private const val UBICACION_RECIENTE_MS = 2 * 60 * 1000L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recomendacion)

        initViewModel()
        initViews()
        setupListeners()
        NavigationHelper.setupBottomNav(this)
    }

    /**
     * Inicializa el [BibliotecaViewModel].
     */
    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    /**
     * Enlaza los elementos gráficos.
     */
    private fun initViews() {
        botonBuscar = findViewById(R.id.btnBuscarJuegoZona)
        imagen = findViewById(R.id.ivRecomendacion)
        titulo = findViewById(R.id.tvJuegoRecomendado)
        motivo = findViewById(R.id.tvMotivoRecomendacion)
        ubicacionTexto = findViewById(R.id.tvUbicacionRecomendacion)
    }

    /**
     * Configura los eventos de clic.
     */
    private fun setupListeners() {
        findViewById<Button>(R.id.btnVolverRecomendacion).setOnClickListener { finish() }
        botonBuscar.setOnClickListener {
            val permisoConcedido = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (permisoConcedido) buscarRecomendacion(usandoUbicacion = true)
            else permisoUbicacion.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    /**
     * Algoritmo principal de selección: calcula el juego con mayor número de partidas dentro del radio de 5km,
     * o selecciona un juego aleatorio si faltan datos o ubicación.
     */
    private fun buscarRecomendacion(usandoUbicacion: Boolean) {
        botonBuscar.isEnabled = false
        lifecycleScope.launch {
            try {
                val juegos = bibliotecaViewModel.juegos.first()
                if (juegos.isEmpty()) {
                    titulo.text = "Aún no hay juegos en tu colección"
                    motivo.text = "Añade un juego desde Inicio para recibir una recomendación."
                    imagen.visibility = View.GONE
                    return@launch
                }

                val ubicacionActual = if (usandoUbicacion) obtenerUbicacionActual() else null
                ubicacionTexto.text = ubicacionActual?.let {
                    "Ubicación aproximada: ${"%.3f".format(it.latitude)}, ${"%.3f".format(it.longitude)}"
                } ?: "Ubicación no disponible; se recomendará un juego al azar."

                val partidas = bibliotecaViewModel.partidasConUbicacionDto()
                val partidasPorJuegoCerca = if (ubicacionActual != null) {
                    partidas.filter { partida ->
                        distanciaEnMetros(
                            ubicacionActual.latitude,
                            ubicacionActual.longitude,
                            partida.latitud,
                            partida.longitud
                        ) <= RADIO_ZONA_METROS
                    }
                        .groupingBy { it.videojuegoId }
                        .eachCount()
                } else {
                    emptyMap()
                }

                val masJugadoEnZona = partidasPorJuegoCerca.maxByOrNull { it.value }
                val recomendado = masJugadoEnZona?.key?.let { id -> juegos.firstOrNull { it.id == id } }
                    ?: juegos[Random.nextInt(juegos.size)]

                titulo.text = recomendado.titulo
                motivo.text = if (masJugadoEnZona != null) {
                    "El más jugado entre los registros guardados a menos de 5 km (${masJugadoEnZona.value} partidas en esta zona)."
                } else when {
                    !usandoUbicacion -> "Sugerencia aleatoria: no se concedió acceso a la ubicación."
                    ubicacionActual == null -> "Sugerencia aleatoria: no se pudo obtener una ubicación actual. Comprueba que la ubicación esté activada."
                    else -> "Sugerencia aleatoria: todavía no hay partidas registradas cerca de esta zona."
                }

                mostrarPortada(recomendado)
            } catch (_: Exception) {
                titulo.text = "No se pudo consultar la colección"
                motivo.text = "Vuelve a intentarlo. Si no hay ubicación o registros, se elegirá un juego al azar."
                imagen.visibility = View.GONE
            } finally {
                botonBuscar.isEnabled = true
            }
        }
    }

    /**
     * Muestra la portada o la oculta si no está disponible.
     */
    private fun mostrarPortada(juego: Videojuego) {
        val portada = juego.imagenUri ?: juego.imagenUrl
        if (portada.isNullOrBlank()) {
            imagen.visibility = View.GONE
        } else {
            imagen.visibility = View.VISIBLE
            ImageLoader.load(imagen, portada)
        }
    }

    /**
     * Obtiene la posición actual de forma asíncrona mediante suspendCancellableCoroutine.
     */
    @Suppress("MissingPermission")
    private suspend fun obtenerUbicacionActual(): Location? {
        return try {
            val manager = getSystemService(LOCATION_SERVICE) as LocationManager
            val reciente = manager.getProviders(true)
                .mapNotNull { proveedor -> manager.getLastKnownLocation(proveedor) }
                .maxByOrNull { it.time }
                ?.takeIf { System.currentTimeMillis() - it.time <= UBICACION_RECIENTE_MS }
            if (reciente != null) return reciente

            val proveedor = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                .firstOrNull { manager.isProviderEnabled(it) } ?: return null

            withTimeoutOrNull(15_000L) {
                suspendCancellableCoroutine { continuacion ->
                    val listener = android.location.LocationListener { ubicacion ->
                        if (continuacion.isActive) continuacion.resume(ubicacion)
                    }
                    manager.requestSingleUpdate(proveedor, listener, Looper.getMainLooper())
                    continuacion.invokeOnCancellation { manager.removeUpdates(listener) }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Calcula la distancia métrica entre dos puntos geográficos sin realizar asignaciones de memoria adicionales.
     */
    private fun distanciaEnMetros(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val resultado = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, resultado)
        return resultado[0]
    }
}

