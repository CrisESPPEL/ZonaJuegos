package com.example.zonajuegos.ui

import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.zonajuegos.BuildConfig
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.util.ImageLoader
import com.example.zonajuegos.util.NavigationHelper
import kotlinx.coroutines.launch
import java.io.File

/**
 * Pantalla dedicada a la creación y alta de un nuevo videojuego en la colección personal (Room).
 * Permite rellenar metadatos, adjuntar carátula mediante cámara o galería y visualizar el último juego añadido.
 */
class AgregarJuegoActivity : AppCompatActivity() {

    private lateinit var bibliotecaViewModel: BibliotecaViewModel
    private lateinit var etTitulo: EditText
    private lateinit var etGenero: AutoCompleteTextView
    private lateinit var etPlataforma: AutoCompleteTextView
    private lateinit var etTiempo: EditText
    private lateinit var cbTieneLogros: CheckBox
    private lateinit var tvCaratula: TextView
    private lateinit var ivUltimoJuego: ImageView
    private lateinit var tvIconoUltimo: TextView
    private lateinit var tvUltimoJuego: TextView
    private lateinit var tvDetalleUltimo: TextView

    private var caratulaSeleccionada: Uri? = null
    private var ultimoId: Int? = null
    private var uriFotoPendiente: Uri? = null

    private val tomarFoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { guardada ->
        if (guardada && uriFotoPendiente != null) {
            caratulaSeleccionada = uriFotoPendiente
            mostrarCaratulaSeleccionada("Foto de carátula preparada")
        } else {
            Toast.makeText(this, "No se guardó ninguna foto.", Toast.LENGTH_SHORT).show()
        }
    }

    private val elegirCaratula = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Permiso temporal otorgado
            }
            caratulaSeleccionada = uri
            mostrarCaratulaSeleccionada("Carátula de la galería preparada")
        }
    }

    companion object {
        private val GENEROS = listOf(
            "Acción", "Aventura", "Arcade", "Batalla Campal", "Carreras", "Deportes",
            "Estrategia", "Estrategia en Tiempo Real", "Estrategia por Turnos",
            "Hack and Slash", "Lucha", "MMORPG", "Mundo Abierto", "Música / Ritmo",
            "Novela Visual", "Plataformas", "Puzles", "Rol (RPG)", "Roguelike",
            "Roguelite", "Sandbox", "Simulación", "Simulación de Vuelo", "Survival Horror",
            "Shooter (FPS)", "Shooter (TPS)", "Terror", "Táctico", "MOBA", "Card Game"
        )

        private val PLATAFORMAS = listOf(
            "PC (Windows)", "PC (Steam)", "PC (Mac)", "Linux",
            "PlayStation 5", "PlayStation 4", "PlayStation 3", "PlayStation 2", "PlayStation 1",
            "PlayStation Portable (PSP)", "PlayStation Vita",
            "Xbox Series X/S", "Xbox One", "Xbox 360", "Xbox Original",
            "Nintendo Switch", "Nintendo Wii U", "Nintendo Wii", "Nintendo GameCube",
            "Nintendo 64", "Super Nintendo (SNES)", "Nintendo (NES)",
            "Nintendo 3DS", "Nintendo DS", "Game Boy Advance", "Game Boy",
            "Sega Genesis / Mega Drive", "Sega Dreamcast", "Atari 2600", "Arcade / Recreativa", "Android / iOS",
            "PC", "PlayStation", "Xbox", "Nintendo"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_agregar_juego)

        initViewModel()
        conectarVistas()
        prepararSugerencias()
        observeData()
        NavigationHelper.setupBottomNav(this)
    }

    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    private fun conectarVistas() {
        etTitulo = findViewById(R.id.etTitulo)
        etGenero = findViewById(R.id.etGenero)
        etPlataforma = findViewById(R.id.etPlataforma)
        etTiempo = findViewById(R.id.etTiempoCompletar)
        cbTieneLogros = findViewById(R.id.cbTieneLogros)
        tvCaratula = findViewById(R.id.tvEstadoCaratula)
        ivUltimoJuego = findViewById(R.id.ivUltimoJuego)
        tvIconoUltimo = findViewById(R.id.tvIconoUltimoJuego)
        tvUltimoJuego = findViewById(R.id.tvUltimoJuego)
        tvDetalleUltimo = findViewById(R.id.tvDetalleUltimoJuego)

        findViewById<Button>(R.id.btnVolverAgregar).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnAgregar).setOnClickListener { agregarJuego() }
        findViewById<Button>(R.id.btnFotoCamara).setOnClickListener { abrirCamara() }
        findViewById<Button>(R.id.btnElegirGaleria).setOnClickListener {
            elegirCaratula.launch(arrayOf("image/*"))
        }
        findViewById<View>(R.id.cardUltimoJuego).setOnClickListener {
            ultimoId?.let { id ->
                startActivity(Intent(this, DetalleVideojuegoActivity::class.java).putExtra(DetalleVideojuegoActivity.EXTRA_VIDEOJUEGO_ID, id))
            }
        }
    }

    private fun prepararSugerencias() {
        etGenero.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, GENEROS))
        etGenero.threshold = 1
        etPlataforma.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, PLATAFORMAS))
        etPlataforma.threshold = 1
    }

    private fun abrirCamara() {
        val carpetaBase = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: filesDir
        val carpeta = File(carpetaBase, "covers")
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            Toast.makeText(this, "No se pudo preparar la carpeta de carátulas.", Toast.LENGTH_SHORT).show()
            return
        }
        val archivo = File(carpeta, "caratula_${System.currentTimeMillis()}.jpg")
        val uriFoto = FileProvider.getUriForFile(
            this,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            archivo
        )
        uriFotoPendiente = uriFoto
        tomarFoto.launch(uriFoto)
    }

    private fun mostrarCaratulaSeleccionada(mensaje: String) {
        tvCaratula.text = mensaje
    }

    private fun agregarJuego() {
        val titulo = etTitulo.text.toString().trim()
        val genero = etGenero.text.toString().trim().ifBlank { "Otros" }
        val plataformaIngresada = etPlataforma.text.toString().trim()

        if (titulo.isBlank()) {
            etTitulo.error = "Escribe el nombre del juego."
            etTitulo.requestFocus()
            return
        }
        if (plataformaIngresada.isBlank()) {
            etPlataforma.error = "Elige o escribe una plataforma."
            etPlataforma.requestFocus()
            return
        }

        val tiempoEscrito = etTiempo.text.toString().trim()
        val tiempoFormateado = if (tiempoEscrito.isNotBlank()) {
            if (tiempoEscrito.endsWith("h", ignoreCase = true)) tiempoEscrito else "$tiempoEscrito h"
        } else null

        val logrosMarcados = cbTieneLogros.isChecked
        val imagenSeleccionada = caratulaSeleccionada?.toString()
        cambiarEstadoFormulario(habilitado = false)
        lifecycleScope.launch {
            try {
                val juego = Videojuego(
                    titulo = titulo,
                    genero = genero,
                    plataforma = plataformaIngresada,
                    imagenUri = imagenSeleccionada,
                    tiempoCompletar = tiempoFormateado,
                    tieneLogros = logrosMarcados
                )

                bibliotecaViewModel.insertar(juego)
                reproducirSonido(normalizarPlataforma(plataformaIngresada))
                limpiarFormulario()
                Toast.makeText(
                    this@AgregarJuegoActivity,
                    if (imagenSeleccionada != null) {
                        "Juego añadido con su carátula."
                    } else {
                        "Juego añadido con éxito."
                    },
                    Toast.LENGTH_LONG
                ).show()
                finish()
            } catch (_: Exception) {
                Toast.makeText(this@AgregarJuegoActivity, "No se pudo guardar el juego.", Toast.LENGTH_LONG).show()
            } finally {
                cambiarEstadoFormulario(habilitado = true)
            }
        }
    }

    private fun cambiarEstadoFormulario(habilitado: Boolean) {
        etTitulo.isEnabled = habilitado
        etGenero.isEnabled = habilitado
        etPlataforma.isEnabled = habilitado
        etTiempo.isEnabled = habilitado
        cbTieneLogros.isEnabled = habilitado
        findViewById<Button>(R.id.btnFotoCamara).isEnabled = habilitado
        findViewById<Button>(R.id.btnElegirGaleria).isEnabled = habilitado
        findViewById<Button>(R.id.btnAgregar).isEnabled = habilitado
    }

    private fun limpiarFormulario() {
        etTitulo.text.clear()
        etGenero.text.clear()
        etPlataforma.text.clear()
        etTiempo.text.clear()
        cbTieneLogros.isChecked = false
        caratulaSeleccionada = null
        tvCaratula.text = "Portada automática al añadir desde el catálogo online"
    }

    private fun observeData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                bibliotecaViewModel.juegos.collect { juegos -> mostrarUltimo(juegos.firstOrNull()) }
            }
        }
    }

    private fun mostrarUltimo(juego: Videojuego?) {
        ultimoId = juego?.id
        if (juego == null) {
            tvUltimoJuego.text = "Aún no has añadido ningún juego"
            tvDetalleUltimo.text = "Tus nuevas incorporaciones aparecerán aquí"
            ivUltimoJuego.visibility = ImageView.GONE
            tvIconoUltimo.visibility = TextView.VISIBLE
            return
        }

        tvUltimoJuego.text = juego.titulo
        tvDetalleUltimo.text = "${juego.genero} · ${juego.plataforma}"
        val portada = juego.imagenUri ?: juego.imagenUrl
        if (portada.isNullOrBlank()) {
            ivUltimoJuego.visibility = ImageView.GONE
            tvIconoUltimo.visibility = TextView.VISIBLE
            tvIconoUltimo.text = "🎮"
        } else {
            ivUltimoJuego.visibility = ImageView.VISIBLE
            tvIconoUltimo.visibility = TextView.GONE
            ImageLoader.load(ivUltimoJuego, portada)
        }
    }

    private fun reproducirSonido(plataforma: String) {
        val tonos = when {
            "pc" in plataforma.lowercase() -> listOf(ToneGenerator.TONE_PROP_ACK)
            "play" in plataforma.lowercase() -> listOf(ToneGenerator.TONE_PROP_BEEP, ToneGenerator.TONE_PROP_ACK)
            "xbox" in plataforma.lowercase() -> listOf(ToneGenerator.TONE_PROP_NACK)
            "nintendo" in plataforma.lowercase() || "switch" in plataforma.lowercase() ->
                listOf(ToneGenerator.TONE_PROP_BEEP2, ToneGenerator.TONE_PROP_BEEP)
            else -> listOf(ToneGenerator.TONE_PROP_BEEP)
        }
        val generador = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
        val handler = Handler(Looper.getMainLooper())
        fun siguiente(indice: Int) {
            if (indice >= tonos.size) {
                generador.release()
            } else {
                generador.startTone(tonos[indice], 120)
                handler.postDelayed({ siguiente(indice + 1) }, 160)
            }
        }
        siguiente(0)
    }

    private fun normalizarPlataforma(texto: String): String {
        val nombre = texto.lowercase()
        return when {
            "pc" in nombre || "steam" in nombre || "windows" in nombre || "mac" in nombre || "linux" in nombre -> "PC"
            "playstation" in nombre || "play" in nombre || "ps" in nombre || "psp" in nombre || "vita" in nombre -> "PlayStation"
            "xbox" in nombre || "360" in nombre || "series" in nombre -> "Xbox"
            "nintendo" in nombre || "switch" in nombre || "wii" in nombre || "ds" in nombre || "gamecube" in nombre || "n64" in nombre || "snes" in nombre || "nes" in nombre || "game boy" in nombre -> "Nintendo"
            else -> "Otros"
        }
    }
}
