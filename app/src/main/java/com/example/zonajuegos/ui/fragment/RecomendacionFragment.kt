package com.example.zonajuegos.ui.fragment

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.ui.BibliotecaViewModel
import com.example.zonajuegos.util.ImageLoader
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Fragmento que genera una recomendación de juego basada en la proximidad geográfica de partidas anteriores.
 */
class RecomendacionFragment : Fragment() {

    private lateinit var bibliotecaViewModel: BibliotecaViewModel
    private lateinit var botonBuscar: Button
    private lateinit var imagen: ImageView
    private lateinit var titulo: TextView
    private lateinit var motivo: TextView
    private lateinit var ubicacionTexto: TextView

    private val permisoUbicacion = registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        buscarRecomendacion(usandoUbicacion = concedido)
    }

    companion object {
        private const val RADIO_ZONA_METROS = 5_000f
        private const val UBICACION_RECIENTE_MS = 2 * 60 * 1000L
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.activity_recomendacion, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViewModel()
        initViews(view)
        setupListeners()
    }

    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(requireContext().applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    private fun initViews(view: View) {
        view.findViewById<Button>(R.id.btnVolverRecomendacion)?.visibility = View.GONE
        botonBuscar = view.findViewById(R.id.btnBuscarJuegoZona)
        imagen = view.findViewById(R.id.ivRecomendacion)
        titulo = view.findViewById(R.id.tvJuegoRecomendado)
        motivo = view.findViewById(R.id.tvMotivoRecomendacion)
        ubicacionTexto = view.findViewById(R.id.tvUbicacionRecomendacion)
    }

    private fun setupListeners() {
        botonBuscar.setOnClickListener {
            solicitarRecomendacion()
        }
    }

    private fun solicitarRecomendacion() {
        val contexto = requireContext()
        val permisoConcedido = ContextCompat.checkSelfPermission(
            contexto,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (permisoConcedido) {
            buscarRecomendacion(usandoUbicacion = true)
        } else {
            permisoUbicacion.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    private fun buscarRecomendacion(usandoUbicacion: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            botonBuscar.isEnabled = false
            ubicacionTexto.text = "Consultando recomendaciones..."

            try {
                val biblioteca = bibliotecaViewModel.juegos.first()
                if (biblioteca.isEmpty()) {
                    mostrarResultado(null, "No tienes juegos guardados en tu biblioteca.")
                    return@launch
                }

                if (!usandoUbicacion) {
                    val aleatorio = biblioteca.random()
                    mostrarResultado(
                        aleatorio,
                        "Te recomendamos un juego al azar de tu biblioteca."
                    )
                    return@launch
                }

                val ubicacionActual = obtenerUbicacionActual()
                val partidasConCoordenadas = bibliotecaViewModel.partidasConUbicacionDto()

                if (ubicacionActual == null) {
                    val aleatorio = biblioteca.random()
                    mostrarResultado(
                        aleatorio,
                        "Sugerencia aleatoria: No se pudo obtener la señal GPS actual. Comprueba la ubicación del dispositivo.",
                        "📍 Ubicación no disponible"
                    )
                    return@launch
                }

                val coordTexto = "📍 Coordenadas aproximadas: ${"%.3f".format(ubicacionActual.latitude)}, ${"%.3f".format(ubicacionActual.longitude)}"

                if (partidasConCoordenadas.isEmpty()) {
                    val aleatorio = biblioteca.random()
                    mostrarResultado(
                        aleatorio,
                        "Sugerencia aleatoria: Aún no has registrado partidas con ubicación previa en tu biblioteca.",
                        coordTexto
                    )
                    return@launch
                }

                val partidasCercanas = partidasConCoordenadas.filter { partida ->
                    calcularDistanciaMetros(
                        ubicacionActual.latitude,
                        ubicacionActual.longitude,
                        partida.latitud,
                        partida.longitud
                    ) <= RADIO_ZONA_METROS
                }

                if (partidasCercanas.isNotEmpty()) {
                    val masJugado = partidasCercanas.groupingBy { it.videojuegoId }.eachCount().maxByOrNull { it.value }
                    val juegoRecomendado = biblioteca.find { it.id == masJugado?.key } ?: biblioteca.random()
                    val cantPartidas = masJugado?.value ?: 1
                    mostrarResultado(
                        juegoRecomendado,
                        "🎯 Recomendación en zona: Has registrado $cantPartidas partida(s) de este juego a menos de 5 km de tu posición actual.",
                        coordTexto
                    )
                } else {
                    val aleatorio = biblioteca.random()
                    mostrarResultado(
                        aleatorio,
                        "Sugerencia aleatoria: No hay partidas registradas a menos de 5 km en esta zona.",
                        coordTexto
                    )
                }
            } catch (_: Exception) {
                Toast.makeText(requireContext(), "Error al calcular la recomendación.", Toast.LENGTH_SHORT).show()
            } finally {
                botonBuscar.isEnabled = true
            }
        }
    }

    private fun mostrarResultado(juego: Videojuego?, textoMotivo: String, textoUbicacion: String = "") {
        if (juego == null) {
            imagen.visibility = View.GONE
            titulo.text = "Biblioteca vacía"
            motivo.text = textoMotivo
            ubicacionTexto.text = textoUbicacion
            return
        }

        titulo.text = juego.titulo
        motivo.text = textoMotivo
        ubicacionTexto.text = textoUbicacion.ifBlank { "Ubicación comprobada." }

        val portada = juego.imagenUri ?: juego.imagenUrl
        if (!portada.isNullOrBlank()) {
            imagen.visibility = View.VISIBLE
            ImageLoader.load(imagen, portada)
        } else {
            imagen.visibility = View.GONE
        }
    }

    private suspend fun obtenerUbicacionActual(): Location? {
        val contexto = requireContext()
        val locationManager = contexto.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val ultimaCoordinada = ContextCompat.checkSelfPermission(
            contexto,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!ultimaCoordinada) return null

        val ultimaCache = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)

        if (ultimaCache != null && (System.currentTimeMillis() - ultimaCache.time) < UBICACION_RECIENTE_MS) {
            return ultimaCache
        }

        return withTimeoutOrNull(3_000L) {
            suspendCancellableCoroutine { continuation ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        locationManager.removeUpdates(this)
                        if (continuation.isActive) continuation.resume(location)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(p: String?, s: Int, b: Bundle?) {}
                }

                try {
                    locationManager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, listener, Looper.getMainLooper())
                } catch (_: SecurityException) {
                    if (continuation.isActive) continuation.resume(null)
                }

                continuation.invokeOnCancellation {
                    try { locationManager.removeUpdates(listener) } catch (_: Exception) {}
                }
            }
        }
    }

    private fun calcularDistanciaMetros(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val resultados = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, resultados)
        return resultados[0]
    }
}
