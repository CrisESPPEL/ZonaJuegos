package com.example.zonajuegos.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.util.ImageLoader
import kotlinx.coroutines.launch

private const val ESTADO_JUGADO = "Jugado"
private const val ESTADO_NO_JUGADO = "No jugado"
private const val ESTADO_JUGANDO = "Jugando"
private const val ESTADO_PENDIENTE = "Pendiente por jugar"
private const val ESTADO_COMPLETADO = "Completado"
private const val ESTADO_LOGROS = "Todos los logros conseguidos"

/**
 * Pantalla de detalle y gestión de estado de un videojuego de la biblioteca personal.
 *
 * Permite cambiar el estado de progreso, incrementar el contador de partidas registrando
 * la ubicación física aproximada mediante permisos de sistema y reproducir tráileres vinculados.
 */
class DetalleVideojuegoActivity : AppCompatActivity() {

    private lateinit var bibliotecaViewModel: BibliotecaViewModel
    private lateinit var selectorEstado: Spinner
    private var juego: Videojuego? = null

    /** Evita registrar falsas transiciones de estado durante el inflado de vistas. */
    private var preparandoSelector = false

    /** Contract de Activity Result para solicitar permisos de ubicación en tiempo de ejecución. */
    private val permisoUbicacion = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        registrarPartida(guardarUbicacion = concedido)
    }

    companion object {
        /** Clave para la transferencia del identificador del videojuego vía Intent. */
        const val EXTRA_VIDEOJUEGO_ID = "extra_videojuego_id"

        /** Tiempo máximo de antigüedad (en ms) permitido para considerar válida una ubicación en caché. */
        private const val UBICACION_RECIENTE_MS = 2 * 60 * 60 * 1000L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalle_videojuego)

        initViewModel()
        initViews()

        val id = intent.getIntExtra(EXTRA_VIDEOJUEGO_ID, 0)
        if (id <= 0) {
            Toast.makeText(this, "No se encontró el juego.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        lifecycleScope.launch { cargarJuego(id) }
    }

    /**
     * Inicializa la instancia del [BibliotecaViewModel].
     */
    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    /**
     * Vincula las vistas e interactores principales de la pantalla.
     */
    private fun initViews() {
        selectorEstado = findViewById(R.id.spEstadoJuego)
        findViewById<Button>(R.id.btnVolverDetalle).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnVerTrailer).setOnClickListener { abrirTrailer() }
    }

    /**
     * Consulta los datos del juego en Room y llena todos los controles visuales.
     */
    private suspend fun cargarJuego(id: Int) {
        val cargado = bibliotecaViewModel.obtenerPorId(id)
        if (cargado == null) {
            Toast.makeText(this, "Este juego ya no está en la colección.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        juego = cargado
        findViewById<TextView>(R.id.tvDetalleTitulo).text = cargado.titulo
        findViewById<TextView>(R.id.tvDetalleGenero).text = getString(R.string.genero_formato, cargado.genero)
        findViewById<TextView>(R.id.tvDetallePlataforma).text = getString(R.string.plataforma_formato, cargado.plataforma)
        findViewById<TextView>(R.id.tvDetalleTiempo).text = cargado.tiempoCompletar?.let {
            "Tiempo para completar: $it"
        } ?: "Tiempo para completar: sin indicar"
        findViewById<TextView>(R.id.tvDetalleLogros).text = textoLogros(cargado)
        findViewById<TextView>(R.id.tvDetallePartidas).text = textoPartidas(cargado)
        findViewById<Button>(R.id.btnVerTrailer).text = when {
            !cargado.trailerUrl.isNullOrBlank() -> "VER TRÁILER"
            !cargado.urlJuego.isNullOrBlank() -> "VER FICHA ONLINE"
            else -> "SIN ENLACE ONLINE"
        }

        mostrarPortada(cargado)
        prepararSelectorEstado(cargado)
    }

    /** Genera el texto informativo relativo a los logros del juego. */
    private fun textoLogros(videojuego: Videojuego): String = when {
        videojuego.numeroLogros != null -> "Número de logros: ${videojuego.numeroLogros}"
        videojuego.tieneLogros -> "Tiene logros; no se conoce el número."
        else -> "Logros: no hay información disponible."
    }

    /** Genera el texto informativo relativo al total de partidas jugadas. */
    private fun textoPartidas(videojuego: Videojuego): String =
        "Partidas registradas en este dispositivo: ${videojuego.vecesJugado}"

    /** Carga la imagen de portada usando la utilidad [ImageLoader]. */
    private fun mostrarPortada(videojuego: Videojuego) {
        val imagen = findViewById<ImageView>(R.id.ivPortada)
        val portada = videojuego.imagenUri ?: videojuego.imagenUrl
        if (portada.isNullOrBlank()) {
            imagen.setImageResource(android.R.drawable.ic_menu_gallery)
        } else {
            ImageLoader.load(imagen, portada)
        }
    }

    /** Configura las opciones disponibles en el desplegable de estados del juego. */
    private fun prepararSelectorEstado(videojuego: Videojuego) {
        val estados = mutableListOf(
            ESTADO_JUGADO,
            ESTADO_NO_JUGADO,
            ESTADO_JUGANDO,
            ESTADO_PENDIENTE,
            ESTADO_COMPLETADO
        )

        val tieneLogros = videojuego.tieneLogros || (videojuego.numeroLogros ?: 0) > 0
        if (tieneLogros || videojuego.estado == ESTADO_LOGROS) {
            estados.add(ESTADO_LOGROS)
        }

        selectorEstado.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            estados
        ).also { adaptador ->
            adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        preparandoSelector = true
        val indiceGuardado = estados.indexOf(videojuego.estado)
        selectorEstado.setSelection(indiceGuardado.takeIf { it >= 0 } ?: estados.indexOf(ESTADO_NO_JUGADO))
        preparandoSelector = false

        selectorEstado.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit

            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                if (!preparandoSelector) guardarEstado(estados[position])
            }
        }
    }

    /** Persiste el nuevo estado seleccionado en Room. */
    private fun guardarEstado(nuevoEstado: String) {
        val anterior = juego ?: return
        if (nuevoEstado == anterior.estado) return

        selectorEstado.isEnabled = false
        lifecycleScope.launch {
            try {
                bibliotecaViewModel.guardarEstado(anterior.id, nuevoEstado)
                val actualizado = bibliotecaViewModel.obtenerPorId(anterior.id)
                if (actualizado != null) juego = actualizado

                Toast.makeText(this@DetalleVideojuegoActivity, "Estado guardado.", Toast.LENGTH_SHORT).show()

                val pasaAEstadoJugado = !indicaQueSeHaJugado(anterior.estado) &&
                    indicaQueSeHaJugado(nuevoEstado)
                if (pasaAEstadoJugado) pedirPermisoORegistrar()
            } catch (_: Exception) {
                prepararSelectorEstado(anterior)
                Toast.makeText(this@DetalleVideojuegoActivity, "No se pudo guardar el estado.", Toast.LENGTH_LONG).show()
            } finally {
                selectorEstado.isEnabled = true
            }
        }
    }

    /** Evalúa si una cadena de estado corresponde a una categoría de juego activo. */
    private fun indicaQueSeHaJugado(estado: String): Boolean = estado in listOf(
        ESTADO_JUGADO,
        ESTADO_JUGANDO,
        ESTADO_COMPLETADO,
        ESTADO_LOGROS
    )

    /** Verifica los permisos de localización e inicia el flujo de solicitud o registro. */
    private fun pedirPermisoORegistrar() {
        val permisoConcedido = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (permisoConcedido) {
            registrarPartida(guardarUbicacion = true)
        } else {
            permisoUbicacion.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    /** Registra el incremento de la partida en el repositorio e informa al usuario. */
    private fun registrarPartida(guardarUbicacion: Boolean) {
        val actual = juego ?: return
        lifecycleScope.launch {
            val ubicacion = if (guardarUbicacion) obtenerUltimaUbicacion() else null
            bibliotecaViewModel.registrarPartida(
                actual.id,
                ubicacion?.latitude,
                ubicacion?.longitude
            )

            val actualizado = bibliotecaViewModel.obtenerPorId(actual.id)
            if (actualizado != null) {
                juego = actualizado
                findViewById<TextView>(R.id.tvDetallePartidas).text = textoPartidas(actualizado)
            }

            val mensaje = if (ubicacion == null) {
                "Partida registrada sin ubicación."
            } else {
                "Partida y ubicación aproximada guardadas en este dispositivo."
            }
            Toast.makeText(this@DetalleVideojuegoActivity, mensaje, Toast.LENGTH_LONG).show()
        }
    }

    /** Obtiene la última ubicación conocida reportada por el [LocationManager] del sistema. */
    @Suppress("MissingPermission")
    private fun obtenerUltimaUbicacion(): Location? = try {
        val gestor = getSystemService(LOCATION_SERVICE) as LocationManager
        gestor.getProviders(true)
            .mapNotNull { proveedor -> gestor.getLastKnownLocation(proveedor) }
            .maxByOrNull { it.time }
            ?.takeIf { System.currentTimeMillis() - it.time <= UBICACION_RECIENTE_MS }
    } catch (_: Exception) {
        null
    }

    /** Lanza un intent implícito para abrir el enlace externo del tráiler o ficha del videojuego. */
    private fun abrirTrailer() {
        val actual = juego ?: return
        val url = actual.trailerUrl ?: actual.urlJuego
        if (url.isNullOrBlank()) {
            Toast.makeText(this, "Este juego no tiene un enlace externo guardado.", Toast.LENGTH_LONG).show()
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: Exception) {
            Toast.makeText(this, "No hay una aplicación para abrir este enlace.", Toast.LENGTH_SHORT).show()
        }
    }
}

