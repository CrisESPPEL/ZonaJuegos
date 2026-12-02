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
import androidx.appcompat.app.AlertDialog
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.io.File

/**
 * Pantalla principal (Dashboard) de la aplicación ZonaJuegos.
 *
 * Responsable de la bienvenida al usuario autenticado mediante Firebase/Firestore,
 * el formulario rápido de alta de videojuegos en Room con soporte para foto de cámara o galería,
 * reproducción de tonos de confirmación según plataforma y acceso navegacional a las distintas secciones.
 */
class MainActivity : AppCompatActivity() {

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

    /** Contract para captura de foto mediante la cámara del dispositivo. */
    private val tomarFoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { guardada ->
        if (guardada && uriFotoPendiente != null) {
            caratulaSeleccionada = uriFotoPendiente
            mostrarCaratulaSeleccionada("Foto de carátula preparada")
        } else {
            Toast.makeText(this, "No se guardó ninguna foto.", Toast.LENGTH_SHORT).show()
        }
    }

    /** Contract para la selección de imágenes desde el almacenamiento/galería local. */
    private val elegirCaratula = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Permiso temporal otorgado por algunos proveedores de contenido.
            }
            caratulaSeleccionada = uri
            mostrarCaratulaSeleccionada("Carátula de la galería preparada")
        }
    }

    companion object {
        /** Lista extensa de géneros de videojuegos para autocompletado */
        private val GENEROS = listOf(
            "Acción", "Aventura", "Arcade", "Batalla Campal", "Carreras", "Deportes",
            "Estrategia", "Estrategia en Tiempo Real", "Estrategia por Turnos",
            "Hack and Slash", "Lucha", "MMORPG", "Mundo Abierto", "Música / Ritmo",
            "Novela Visual", "Plataformas", "Puzles", "Rol (RPG)", "Roguelike",
            "Roguelite", "Sandbox", "Simulación", "Simulación de Vuelo", "Survival Horror",
            "Shooter (FPS)", "Shooter (TPS)", "Terror", "Táctico", "MOBA", "Card Game"
        )

        /** Lista extensa de plataformas de videojuegos para autocompletado */
        private val PLATAFORMAS = listOf(
            "PC (Windows)", "PC (Steam)", "PC (Mac)", "Linux",
            "PlayStation 5", "PlayStation 4", "PlayStation 3", "PlayStation 2", "PlayStation 1",
            "PlayStation Portable (PSP)", "PlayStation Vita",
            "Xbox Series X/S", "Xbox One", "Xbox 360", "Xbox Original",
            "Nintendo Switch", "Nintendo Wii U", "Nintendo Wii", "Nintendo GameCube",
            "Nintendo 64", "Super Nintendo (SNES)", "Nintendo (NES)",
            "Nintendo 3DS", "Nintendo DS", "Game Boy Advance", "Game Boy",
            "Sega Genesis / Mega Drive", "Sega Dreamcast", "Atari 2600", "Arcade / Recreativa", "Android / iOS"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val usuario = FirebaseAuth.getInstance().currentUser

        if (usuario == null) {
            volverAlLogin()
            return
        }

        setContentView(R.layout.activity_main)

        initViewModel()
        conectarVistas()
        cargarSaludo(usuario.uid, usuario.email)
        prepararSugerencias()
        prepararNavegacion()
        observeData()
    }

    /**
     * Inicializa la instancia del ViewModel de la biblioteca.
     */
    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    /**
     * Consulta el perfil de usuario en Firestore y actualiza el encabezado de bienvenida.
     */
    private fun cargarSaludo(uid: String, correo: String?) {
        val tvSaludo = findViewById<TextView>(R.id.tvSaludoUsuario)
        tvSaludo.text = "Hola, ${correo ?: "jugador"}"

        FirebaseFirestore.getInstance()
            .collection("usuarios")
            .document(uid)
            .get()
            .addOnSuccessListener(this) { documento ->
                if (documento.exists()) {
                    val nombre = documento.getString("nombre")
                        ?.takeIf { it.isNotBlank() }
                        ?: "jugador"

                    tvSaludo.text = "Hola, $nombre"
                } else {
                    Toast.makeText(
                        this,
                        "No se encontró el perfil en Firestore.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .addOnFailureListener(this) {
                Toast.makeText(
                    this,
                    "No se pudo cargar el perfil. Comprueba la conexión.",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    /**
     * Cierra la sesión activa y redirige al flujo de Login.
     */
    private fun volverAlLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    /**
     * Obtiene referencias a las vistas XML e inicializa sus escuchadores.
     */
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

        findViewById<Button>(R.id.btnAgregar).setOnClickListener { agregarJuego() }
        findViewById<Button>(R.id.btnFotoCamara).setOnClickListener { abrirCamara() }
        findViewById<Button>(R.id.btnElegirGaleria).setOnClickListener {
            elegirCaratula.launch(arrayOf("image/*"))
        }
        findViewById<View>(R.id.cardUltimoJuego).setOnClickListener {
            ultimoId?.let(::abrirDetalle)
        }
        findViewById<Button>(R.id.btnCerrarSesion).setOnClickListener {
            confirmarCierreSesion()
        }
    }

    /**
     * Muestra un diálogo de confirmación antes de cerrar la sesión de usuario.
     */
    private fun confirmarCierreSesion() {
        AlertDialog.Builder(this)
            .setTitle("Cerrar sesión")
            .setMessage("¿Estás seguro de que deseas cerrar sesión?")
            .setPositiveButton("Sí, salir") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                volverAlLogin()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    /**
     * Configura los sugeridores de autocompletar para géneros y plataformas.
     */
    private fun prepararSugerencias() {
        etGenero.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, GENEROS))
        etGenero.threshold = 1
        etPlataforma.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, PLATAFORMAS))
        etPlataforma.threshold = 1
    }

    /**
     * Configura las acciones de navegación del menú principal.
     */
    private fun prepararNavegacion() {
        findViewById<Button>(R.id.btnColeccion).setOnClickListener {
            startActivity(Intent(this, ColeccionActivity::class.java))
        }
        findViewById<Button>(R.id.btnCatalogoOnline).setOnClickListener {
            startActivity(Intent(this, CatalogoActivity::class.java))
        }
        findViewById<Button>(R.id.btnRecomendacion).setOnClickListener {
            startActivity(Intent(this, RecomendacionActivity::class.java))
        }
        findViewById<Button>(R.id.btnAcercaDe).setOnClickListener {
            mostrarDialogoAcercaDe()
        }
    }

    /**
     * Muestra un diálogo modal informativo con la descripción de la app y la atribución a FreeToGame.
     */
    private fun mostrarDialogoAcercaDe() {
        AlertDialog.Builder(this)
            .setTitle("Acerca de ZonaJuegos")
            .setMessage("Aplicación de gestión de catálogo y biblioteca personal de videojuegos.\n\nAtribución de datos: FreeToGame API (freetogame.com)")
            .setPositiveButton("Ver API FreeToGame") { _, _ ->
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.freetogame.com/api-doc")))
                } catch (_: Exception) {
                    Toast.makeText(this, "No se pudo abrir el enlace de la API.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cerrar", null)
            .show()
    }

    /**
     * Inicia el proceso de captura fotográfica usando [FileProvider].
     */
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

    /**
     * Muestra el estado o nombre de la carátula elegida en la interfaz.
     */
    private fun mostrarCaratulaSeleccionada(mensaje: String) {
        tvCaratula.text = mensaje
        tvCaratula.contentDescription = "Carátula seleccionada para el próximo juego"
    }

    /**
     * Valida y guarda un nuevo videojuego en la base de datos de Room.
     */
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
                    this@MainActivity,
                    if (imagenSeleccionada != null) {
                        "Juego añadido con su carátula."
                    } else {
                        "Juego añadido. También puedes explorar el catálogo online."
                    },
                    Toast.LENGTH_LONG
                ).show()
            } catch (_: Exception) {
                Toast.makeText(this@MainActivity, "No se pudo guardar el juego. Comprueba el almacenamiento e inténtalo otra vez.", Toast.LENGTH_LONG).show()
            } finally {
                cambiarEstadoFormulario(habilitado = true)
            }
        }
    }

    /**
     * Habilita o deshabilita los controles del formulario durante escrituras asíncronas.
     */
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

    /**
     * Restablece el formulario a su estado inicial tras un guardado exitoso.
     */
    private fun limpiarFormulario() {
        etTitulo.text.clear()
        etGenero.text.clear()
        etPlataforma.text.clear()
        etTiempo.text.clear()
        cbTieneLogros.isChecked = false
        caratulaSeleccionada = null
        tvCaratula.text = "Portada automática al añadir desde el catálogo online"
    }

    /**
     * Suscribe la pantalla a los cambios en la colección de Room.
     */
    private fun observeData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                bibliotecaViewModel.juegos.collect { juegos -> mostrarUltimo(juegos.firstOrNull()) }
            }
        }
    }

    /**
     * Muestra la tarjeta con la información del último videojuego registrado.
     */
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

    /**
     * Navega a la pantalla de detalle del juego.
     */
    private fun abrirDetalle(id: Int) {
        startActivity(Intent(this, DetalleVideojuegoActivity::class.java)
            .putExtra(DetalleVideojuegoActivity.EXTRA_VIDEOJUEGO_ID, id))
    }

    /**
     * Emite secuencias de audio utilizando [ToneGenerator] adaptadas a la plataforma introducida.
     */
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

    /**
     * Normaliza los textos introducidos a los 5 grupos de plataforma principales.
     */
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


