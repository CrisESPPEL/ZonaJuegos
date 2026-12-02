package com.example.zonajuegos.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.MotionEvent
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.ui.adapter.VideojuegoAdapter
import kotlinx.coroutines.launch

/**
 * Pantalla de exploración y búsqueda avanzada dentro de la colección personal de videojuegos.
 *
 * Ofrece filtrado dinámico en tiempo real por título, género y plataforma con barra de progreso,
 * botón de borrado rápido, modo lógico (Y/O) y ordenación configurable sobre los datos de Room.
 */
class ColeccionActivity : AppCompatActivity() {

    private lateinit var bibliotecaViewModel: BibliotecaViewModel
    private lateinit var adaptador: VideojuegoAdapter
    private lateinit var filtroTitulo: EditText
    private lateinit var filtroGenero: AutoCompleteTextView
    private lateinit var filtroPlataforma: AutoCompleteTextView
    private lateinit var selectorModoFiltro: Spinner
    private lateinit var selectorOrden: Spinner
    private lateinit var cantidad: TextView
    private lateinit var sinResultados: TextView
    private lateinit var tvStatTotal: TextView
    private lateinit var tvStatCompletados: TextView
    private lateinit var tvStatPartidas: TextView
    private lateinit var pbProgresoColeccion: ProgressBar
    private lateinit var tvStatPorcentaje: TextView
    private lateinit var btnLimpiarFiltros: Button
    private val todosLosJuegos = mutableListOf<Videojuego>()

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
        setContentView(R.layout.activity_coleccion)

        initViewModel()
        initViews()
        setupRecyclerView()
        setupListeners()
        observeData()
    }

    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    private fun initViews() {
        filtroTitulo = findViewById(R.id.etFiltroTitulo)
        filtroGenero = findViewById(R.id.etFiltroGenero)
        filtroPlataforma = findViewById(R.id.etFiltroPlataforma)
        selectorModoFiltro = findViewById(R.id.spModoFiltro)
        selectorOrden = findViewById(R.id.spOrdenColeccion)
        cantidad = findViewById(R.id.tvCantidadJuegos)
        sinResultados = findViewById(R.id.tvSinResultados)
        tvStatTotal = findViewById(R.id.tvStatTotal)
        tvStatCompletados = findViewById(R.id.tvStatCompletados)
        tvStatPartidas = findViewById(R.id.tvStatPartidas)
        pbProgresoColeccion = findViewById(R.id.pbProgresoColeccion)
        tvStatPorcentaje = findViewById(R.id.tvStatPorcentaje)
        btnLimpiarFiltros = findViewById(R.id.btnLimpiarFiltros)

        // Configurar adaptadores de autocompletado para géneros y plataformas con threshold = 1
        filtroGenero.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, GENEROS))
        filtroGenero.threshold = 1
        filtroPlataforma.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, PLATAFORMAS))
        filtroPlataforma.threshold = 1

        // Spinner para el modo de combinación de filtros (Cumple alguno vs Cumple ambos)
        val modosFiltro = listOf(
            "Modo: Cumple alguno (O)",
            "Modo: Cumple ambos (Y)"
        )
        selectorModoFiltro.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            modosFiltro
        )

        // Opciones de ordenación para el Spinner de la colección
        val opcionesOrden = listOf(
            "Orden: Más recientes",
            "Orden: Nombre (A - Z)",
            "Orden: Nombre (Z - A)",
            "Orden: Más jugados"
        )
        selectorOrden.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            opcionesOrden
        )
    }

    private fun setupRecyclerView() {
        adaptador = VideojuegoAdapter(mutableListOf()) { juego ->
            val intent = Intent(this, DetalleVideojuegoActivity::class.java)
                .putExtra(DetalleVideojuegoActivity.EXTRA_VIDEOJUEGO_ID, juego.id)
            startActivity(intent)
        }
        findViewById<RecyclerView>(R.id.rvColeccion).apply {
            layoutManager = LinearLayoutManager(this@ColeccionActivity)
            adapter = adaptador
        }
    }

    private fun setupListeners() {
        findViewById<Button>(R.id.btnVolverColeccion).setOnClickListener { finish() }
        instalarFiltro(filtroTitulo)
        instalarFiltro(filtroGenero)
        instalarFiltro(filtroPlataforma)

        // Botón de borrado rápido (X) dentro del campo de título (Mejora 5)
        filtroTitulo.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                val drawableEnd = filtroTitulo.compoundDrawablesRelative[2]
                    ?: filtroTitulo.compoundDrawables[2]
                if (drawableEnd != null) {
                    val clickAreaStart = filtroTitulo.width - filtroTitulo.paddingEnd - drawableEnd.intrinsicWidth
                    if (event.x >= clickAreaStart) {
                        v.performClick()
                        filtroTitulo.text.clear()
                        filtroTitulo.clearFocus()
                        return@setOnTouchListener true
                    }
                }
            }
            false
        }

        btnLimpiarFiltros.setOnClickListener {
            filtroTitulo.text.clear()
            filtroGenero.text.clear()
            filtroPlataforma.text.clear()
            selectorModoFiltro.setSelection(0)
            selectorOrden.setSelection(0)
            aplicarFiltros()
        }

        selectorModoFiltro.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                aplicarFiltros()
            }
        }

        selectorOrden.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                aplicarFiltros()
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
                    aplicarFiltros()
                }
            }
        }
    }

    /**
     * Actualiza los contadores de la Stats Bar y la barra de porcentaje de completado (Mejora 1).
     */
    private fun actualizarStatsBar() {
        val total = todosLosJuegos.size
        val completados = todosLosJuegos.count { it.estado == "Completado" || it.estado == "Todos los logros conseguidos" }
        val partidas = todosLosJuegos.sumOf { it.vecesJugado }
        tvStatTotal.text = total.toString()
        tvStatCompletados.text = completados.toString()
        tvStatPartidas.text = partidas.toString()

        val porcentaje = if (total > 0) (completados * 100) / total else 0
        pbProgresoColeccion.progress = porcentaje
        tvStatPorcentaje.text = "$porcentaje% completado"
    }

    private fun instalarFiltro(campo: EditText) {
        campo.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = aplicarFiltros()
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    /**
     * Aplica los filtros combinados por título, género y plataforma según el modo lógico seleccionado (Cumple alguno vs Cumple ambos),
     * y posteriormente ordena los resultados.
     */
    private fun aplicarFiltros() {
        val titulo = filtroTitulo.text.toString().trim()
        val genero = filtroGenero.text.toString().trim()
        val plataformaFiltro = filtroPlataforma.text.toString().trim()

        val hayFiltroTitulo = titulo.isNotBlank()
        val hayFiltroGenero = genero.isNotBlank()
        val hayFiltroPlataforma = plataformaFiltro.isNotBlank()

        if (!hayFiltroTitulo && !hayFiltroGenero && !hayFiltroPlataforma) {
            val listaOrdenada = ordenarLista(todosLosJuegos)
            adaptador.actualizarLista(listaOrdenada)
            cantidad.text = "${todosLosJuegos.size} juegos"
            sinResultados.visibility = View.GONE
            return
        }

        val cumpleAmbos = selectorModoFiltro.selectedItemPosition == 1

        val coincidencias = todosLosJuegos.filter { juego ->
            val coincideTitulo = !hayFiltroTitulo || juego.titulo.contains(titulo, ignoreCase = true)
            val grupoJuego = obtenerGrupoPlataforma(juego.plataforma)

            val coincideGenero = !hayFiltroGenero || coincideConFiltro(genero, juego.genero)
            val coincidePlataforma = !hayFiltroPlataforma || coincideConFiltro(plataformaFiltro, juego.plataforma, grupoJuego)

            if (cumpleAmbos) {
                // Cumple ambos (AND): deben cumplirse todas las condiciones de los filtros activos rellenados
                val checks = mutableListOf<Boolean>()
                if (hayFiltroTitulo) checks.add(coincideTitulo)
                if (hayFiltroGenero) checks.add(coincideGenero)
                if (hayFiltroPlataforma) checks.add(coincidePlataforma)
                checks.all { it }
            } else {
                // Cumple alguno (OR): basta con que se cumpla al menos una de las condiciones activas rellenadas
                (hayFiltroTitulo && coincideTitulo) ||
                (hayFiltroGenero && coincideGenero) ||
                (hayFiltroPlataforma && coincidePlataforma)
            }
        }

        val listaOrdenada = ordenarLista(coincidencias)
        adaptador.actualizarLista(listaOrdenada)
        cantidad.text = "${listaOrdenada.size} de ${todosLosJuegos.size} juegos"
        sinResultados.visibility = if (listaOrdenada.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun ordenarLista(lista: List<Videojuego>): List<Videojuego> {
        return when (selectorOrden.selectedItemPosition) {
            1 -> lista.sortedBy { it.titulo.lowercase() }
            2 -> lista.sortedByDescending { it.titulo.lowercase() }
            3 -> lista.sortedByDescending { it.vecesJugado }
            else -> lista.sortedByDescending { it.creadoEn }
        }
    }

    /**
     * Evalúa si un texto de consulta coincide con el valor evaluado, permitiendo operadores lógicos
     * de unión ("y", "&") y alternancia ("o", "/", ",").
     */
    private fun coincideConFiltro(query: String, targetText: String, grupoPlataforma: String = ""): Boolean {
        val textoLimpio = query.trim()
        if (textoLimpio.isBlank()) return true

        // Comprobar operador OR (" o ", " O ", "/", ",")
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

        // Comprobar operador AND (" y ", " Y ", "&")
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

        // Búsqueda simple por subcadena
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
