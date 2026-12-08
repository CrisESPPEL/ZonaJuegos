package com.example.zonajuegos.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.MotionEvent
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.databinding.ActivityColeccionBinding
import com.example.zonajuegos.ui.adapter.VideojuegoAdapter
import com.example.zonajuegos.util.EdgeToEdgeHelper
import com.example.zonajuegos.util.NavigationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pantalla de exploración y búsqueda avanzada dentro de la colección personal de videojuegos.
 *
 * Incorpora ViewBinding, filtrado reactivo desacoplado en segundo plano ([Dispatchers.Default]) con debounce anti-rebote,
 * cálculo asíncrono de estadísticas de la Stats Bar y adaptador [VideojuegoAdapter] con [DiffUtil].
 */
class ColeccionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityColeccionBinding
    private lateinit var bibliotecaViewModel: BibliotecaViewModel
    private lateinit var adaptador: VideojuegoAdapter

    private val todosLosJuegos = mutableListOf<Videojuego>()
    private var busquedaJob: Job? = null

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
        binding = ActivityColeccionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.applyInsets(binding.root)

        initViewModel()
        initViews()
        setupRecyclerView()
        setupListeners()
        observeData()
        NavigationHelper.setupBottomNav(this)
    }

    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    private fun initViews() {
        // Configurar adaptadores de autocompletado para géneros y plataformas
        binding.etFiltroGenero.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, GENEROS))
        binding.etFiltroGenero.threshold = 1
        binding.etFiltroPlataforma.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, PLATAFORMAS))
        binding.etFiltroPlataforma.threshold = 1

        // Spinner para modo de combinación de filtros (Cumple alguno vs Cumple ambos)
        val modosFiltro = listOf(
            "Modo: Cumple alguno (O)",
            "Modo: Cumple ambos (Y)"
        )
        binding.spModoFiltro.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            modosFiltro
        )

        // Opciones de ordenación para el Spinner
        val opcionesOrden = listOf(
            "Orden: Más recientes",
            "Orden: Nombre (A - Z)",
            "Orden: Nombre (Z - A)",
            "Orden: Más jugados"
        )
        binding.spOrdenColeccion.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            opcionesOrden
        )
    }

    private fun setupRecyclerView() {
        adaptador = VideojuegoAdapter { juego ->
            val intent = Intent(this, DetalleVideojuegoActivity::class.java)
                .putExtra(DetalleVideojuegoActivity.EXTRA_VIDEOJUEGO_ID, juego.id)
            startActivity(intent)
        }
        binding.rvColeccion.apply {
            layoutManager = LinearLayoutManager(this@ColeccionActivity)
            adapter = adaptador
        }
    }

    private fun setupListeners() {
        binding.btnVolverColeccion.setOnClickListener { finish() }
        instalarFiltro(binding.etFiltroTitulo)
        instalarFiltro(binding.etFiltroGenero)
        instalarFiltro(binding.etFiltroPlataforma)

        // Botón de borrado rápido (X) en título
        binding.etFiltroTitulo.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                val drawableEnd = binding.etFiltroTitulo.compoundDrawablesRelative[2]
                    ?: binding.etFiltroTitulo.compoundDrawables[2]
                if (drawableEnd != null) {
                    val clickAreaStart = binding.etFiltroTitulo.width - binding.etFiltroTitulo.paddingEnd - drawableEnd.intrinsicWidth
                    if (event.x >= clickAreaStart) {
                        v.performClick()
                        binding.etFiltroTitulo.text.clear()
                        binding.etFiltroTitulo.clearFocus()
                        solicitarFiltrado(inmediato = true)
                        return@setOnTouchListener true
                    }
                }
            }
            false
        }

        binding.btnLimpiarFiltros.setOnClickListener {
            binding.etFiltroTitulo.text.clear()
            binding.etFiltroGenero.text.clear()
            binding.etFiltroPlataforma.text.clear()
            binding.spModoFiltro.setSelection(0)
            binding.spOrdenColeccion.setSelection(0)
            solicitarFiltrado(inmediato = true)
        }

        binding.spModoFiltro.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                solicitarFiltrado(inmediato = true)
            }
        }

        binding.spOrdenColeccion.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                solicitarFiltrado(inmediato = true)
            }
        }
    }

    private fun observeData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                bibliotecaViewModel.juegos.collect { juegos ->
                    todosLosJuegos.clear()
                    todosLosJuegos.addAll(juegos)
                    actualizarStatsBar()
                    solicitarFiltrado(inmediato = true)
                }
            }
        }
    }

    /**
     * Actualiza los contadores de la Stats Bar y la barra de porcentaje de completado en segundo plano.
     */
    private fun actualizarStatsBar() {
        val juegosCopia = ArrayList(todosLosJuegos)
        lifecycleScope.launch(Dispatchers.Default) {
            val total = juegosCopia.size
            val completados = juegosCopia.count { it.estado == "Completado" || it.estado == "Todos los logros conseguidos" }
            val partidas = juegosCopia.sumOf { it.vecesJugado }
            val porcentaje = if (total > 0) (completados * 100) / total else 0

            withContext(Dispatchers.Main) {
                binding.tvStatTotal.text = total.toString()
                binding.tvStatCompletados.text = completados.toString()
                binding.tvStatPartidas.text = partidas.toString()
                binding.pbProgresoColeccion.progress = porcentaje
                binding.tvStatPorcentaje.text = getString(R.string.porcentaje_completado, porcentaje)
            }
        }
    }

    private fun instalarFiltro(campo: EditText) {
        campo.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = solicitarFiltrado(inmediato = false)
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    /**
     * Solicita el filtrado ejecutando un debounce de 200 ms para evitar procesamiento excesivo en el hilo principal mientras el usuario teclea.
     */
    private fun solicitarFiltrado(inmediato: Boolean) {
        busquedaJob?.cancel()
        busquedaJob = lifecycleScope.launch {
            if (!inmediato) delay(200L)
            ejecutarFiltradoEnSegundoPlano()
        }
    }

    /**
     * Aplica los filtros combinados evaluando las condiciones en [Dispatchers.Default] para no bloquear la interfaz de usuario.
     */
    private suspend fun ejecutarFiltradoEnSegundoPlano() {
        val titulo = binding.etFiltroTitulo.text.toString().trim()
        val genero = binding.etFiltroGenero.text.toString().trim()
        val plataformaFiltro = binding.etFiltroPlataforma.text.toString().trim()
        val modoIndex = binding.spModoFiltro.selectedItemPosition
        val ordenIndex = binding.spOrdenColeccion.selectedItemPosition
        val listaBase = ArrayList(todosLosJuegos)

        val (listaResultado, totalOriginal) = withContext(Dispatchers.Default) {
            val hayFiltroTitulo = titulo.isNotBlank()
            val hayFiltroGenero = genero.isNotBlank()
            val hayFiltroPlataforma = plataformaFiltro.isNotBlank()

            val ordenadas = if (!hayFiltroTitulo && !hayFiltroGenero && !hayFiltroPlataforma) {
                ordenarLista(listaBase, ordenIndex)
            } else {
                val cumpleAmbos = modoIndex == 1
                val coincidencias = listaBase.filter { juego ->
                    val coincideTitulo = !hayFiltroTitulo || juego.titulo.contains(titulo, ignoreCase = true)
                    val grupoJuego = if (hayFiltroPlataforma) obtenerGrupoPlataforma(juego.plataforma) else ""

                    val coincideGenero = !hayFiltroGenero || coincideConFiltro(genero, juego.genero)
                    val coincidePlataforma = !hayFiltroPlataforma || coincideConFiltro(plataformaFiltro, juego.plataforma, grupoJuego)

                    if (cumpleAmbos) {
                        (!hayFiltroTitulo || coincideTitulo) &&
                        (!hayFiltroGenero || coincideGenero) &&
                        (!hayFiltroPlataforma || coincidePlataforma)
                    } else {
                        (hayFiltroTitulo && coincideTitulo) ||
                        (hayFiltroGenero && coincideGenero) ||
                        (hayFiltroPlataforma && coincidePlataforma)
                    }
                }
                ordenarLista(coincidencias, ordenIndex)
            }
            Pair(ordenadas, listaBase.size)
        }

        adaptador.actualizarLista(listaResultado)
        if (titulo.isBlank() && genero.isBlank() && plataformaFiltro.isBlank()) {
            binding.tvCantidadJuegos.text = getString(R.string.cantidad_juegos, totalOriginal)
        } else {
            binding.tvCantidadJuegos.text = getString(R.string.cantidad_juegos_filtrados, listaResultado.size, totalOriginal)
        }
        binding.tvSinResultados.visibility = if (listaResultado.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun ordenarLista(lista: List<Videojuego>, opcion: Int): List<Videojuego> {
        return when (opcion) {
            1 -> lista.sortedBy { it.titulo.lowercase() }
            2 -> lista.sortedByDescending { it.titulo.lowercase() }
            3 -> lista.sortedByDescending { it.vecesJugado }
            else -> lista.sortedByDescending { it.creadoEn }
        }
    }

    private fun coincideConFiltro(query: String, targetText: String, grupoPlataforma: String = ""): Boolean {
        val textoLimpio = query.trim()
        if (textoLimpio.isBlank()) return true

        val separadoresOr = listOf(" o ", " O ", "/", ",")
        for (sep in separadoresOr) {
            if (textoLimpio.contains(sep)) {
                val partes = textoLimpio.split(sep)
                return partes.any { parte ->
                    val termino = parte.trim()
                    termino.isNotBlank() && (
                        targetText.contains(termino, ignoreCase = true) ||
                        grupoPlataforma.equals(termino, ignoreCase = true)
                    )
                }
            }
        }

        val separadoresAnd = listOf(" y ", " Y ", "&")
        for (sep in separadoresAnd) {
            if (textoLimpio.contains(sep)) {
                val partes = textoLimpio.split(sep)
                return partes.all { parte ->
                    val termino = parte.trim()
                    termino.isBlank() || (
                        targetText.contains(termino, ignoreCase = true) ||
                        grupoPlataforma.equals(termino, ignoreCase = true)
                    )
                }
            }
        }

        return targetText.contains(textoLimpio, ignoreCase = true) ||
               grupoPlataforma.contains(textoLimpio, ignoreCase = true)
    }

    private fun obtenerGrupoPlataforma(plataforma: String): String {
        val nombre = plataforma.lowercase()
        return when {
            "pc" in nombre || "steam" in nombre || "windows" in nombre || "mac" in nombre || "linux" in nombre -> "PC"
            "playstation" in nombre || "play" in nombre || "ps" in nombre || "psp" in nombre || "vita" in nombre -> "PlayStation"
            "xbox" in nombre || "360" in nombre || "series" in nombre -> "Xbox"
            "nintendo" in nombre || "switch" in nombre || "wii" in nombre || "ds" in nombre || "gamecube" in nombre || "n64" in nombre || "snes" in nombre || "nes" in nombre || "game boy" in nombre -> "Nintendo"
            else -> "Otros"
        }
    }
}
