package com.example.zonajuegos.ui.fragment

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.zonajuegos.BuildConfig
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.local.VideojuegoDatabase
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.ui.BibliotecaViewModel
import com.example.zonajuegos.ui.DetalleVideojuegoActivity
import com.example.zonajuegos.util.ImageLoader
import com.example.zonajuegos.util.TonePlayer
import kotlinx.coroutines.launch
import java.io.File

/**
 * Fragmento dedicado a la creación y alta de un nuevo videojuego en la colección personal (Room).
 * Soporta múltiples plataformas separadas por comas y detección automática de carátulas del catálogo online.
 */
class AgregarJuegoFragment : Fragment() {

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
            Toast.makeText(requireContext(), "No se guardó ninguna foto.", Toast.LENGTH_SHORT).show()
        }
    }

    private val elegirCaratula = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                requireContext().contentResolver.takePersistableUriPermission(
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

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.activity_agregar_juego, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViewModel()
        conectarVistas(view)
        prepararSugerencias()
        observeData()
    }

    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(requireContext().applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    private fun conectarVistas(view: View) {
        view.findViewById<Button>(R.id.btnVolverAgregar)?.visibility = View.GONE
        etTitulo = view.findViewById(R.id.etTitulo)
        etGenero = view.findViewById(R.id.etGenero)
        etPlataforma = view.findViewById(R.id.etPlataforma)
        etTiempo = view.findViewById(R.id.etTiempoCompletar)
        cbTieneLogros = view.findViewById(R.id.cbTieneLogros)
        tvCaratula = view.findViewById(R.id.tvEstadoCaratula)
        ivUltimoJuego = view.findViewById(R.id.ivUltimoJuego)
        tvIconoUltimo = view.findViewById(R.id.tvIconoUltimoJuego)
        tvUltimoJuego = view.findViewById(R.id.tvUltimoJuego)
        tvDetalleUltimo = view.findViewById(R.id.tvDetalleUltimoJuego)

        view.findViewById<Button>(R.id.btnAgregar).setOnClickListener { agregarJuego() }
        view.findViewById<Button>(R.id.btnFotoCamara).setOnClickListener { abrirCamara() }
        view.findViewById<Button>(R.id.btnElegirGaleria).setOnClickListener {
            elegirCaratula.launch(arrayOf("image/*"))
        }
        view.findViewById<View>(R.id.cardUltimoJuego).setOnClickListener {
            ultimoId?.let { id ->
                startActivity(Intent(requireContext(), DetalleVideojuegoActivity::class.java).putExtra(DetalleVideojuegoActivity.EXTRA_VIDEOJUEGO_ID, id))
            }
        }
    }

    private fun prepararSugerencias() {
        etGenero.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, GENEROS))
        etGenero.threshold = 1
        etPlataforma.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, PLATAFORMAS))
        etPlataforma.threshold = 1
    }

    private fun abrirCamara() {
        val carpetaBase = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: requireContext().filesDir
        val carpeta = File(carpetaBase, "covers")
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            Toast.makeText(requireContext(), "No se pudo preparar la carpeta de carátulas.", Toast.LENGTH_SHORT).show()
            return
        }
        val archivo = File(carpeta, "caratula_${System.currentTimeMillis()}.jpg")
        val uriFoto = FileProvider.getUriForFile(
            requireContext(),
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

        // Permitir múltiples plataformas separadas por comas (ej. "PC, Xbox, PlayStation")
        val plataformasList = plataformaIngresada.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val tiempoEscrito = etTiempo.text.toString().trim()
        val tiempoFormateado = if (tiempoEscrito.isNotBlank()) {
            if (tiempoEscrito.endsWith("h", ignoreCase = true)) tiempoEscrito else "$tiempoEscrito h"
        } else null

        val logrosMarcados = cbTieneLogros.isChecked
        val imagenSeleccionada = caratulaSeleccionada?.toString()

        cambiarEstadoFormulario(habilitado = false)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Comprobar si el título coincide con el catálogo online para extraer carátula automática
                val dao = VideojuegoDatabase.getDatabase(requireContext()).videojuegoDao()
                val juegoCatalogo = dao.buscarPorTitulo("%$titulo%")
                val urlCatalogo = juegoCatalogo?.miniaturaUrl

                for (plat in plataformasList) {
                    val juego = Videojuego(
                        titulo = titulo,
                        genero = genero,
                        plataforma = plat,
                        imagenUri = imagenSeleccionada,
                        imagenUrl = urlCatalogo,
                        tiempoCompletar = tiempoFormateado,
                        tieneLogros = logrosMarcados
                    )
                    bibliotecaViewModel.insertar(juego)
                }

                TonePlayer.reproducirSonido(normalizarPlataforma(plataformasList.firstOrNull() ?: ""))
                limpiarFormulario()
                Toast.makeText(
                    requireContext(),
                    "Juego añadido con éxito (${plataformasList.size} plataforma(s) registrada(s)).",
                    Toast.LENGTH_LONG
                ).show()
            } catch (_: Exception) {
                Toast.makeText(requireContext(), "No se pudo guardar el juego.", Toast.LENGTH_LONG).show()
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
        view?.findViewById<Button>(R.id.btnFotoCamara)?.isEnabled = habilitado
        view?.findViewById<Button>(R.id.btnElegirGaleria)?.isEnabled = habilitado
        view?.findViewById<Button>(R.id.btnAgregar)?.isEnabled = habilitado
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
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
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
