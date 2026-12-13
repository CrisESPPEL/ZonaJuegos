package com.example.zonajuegos.ui.fragment

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.transition.TransitionManager
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.databinding.ActivityColeccionBinding
import com.example.zonajuegos.ui.BibliotecaViewModel
import com.example.zonajuegos.ui.DetalleVideojuegoActivity
import com.example.zonajuegos.ui.adapter.VideojuegoAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Fragmento de exploración y búsqueda dentro de la colección personal de videojuegos.
 */
class ColeccionFragment : Fragment() {

    private var _binding: ActivityColeccionBinding? = null
    private val binding get() = _binding!!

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

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = ActivityColeccionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViewModel()
        initViews()
        setupRecyclerView()
        setupListeners()
        observeData()
    }

    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(requireContext().applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    private fun initViews() {
        binding.btnVolverColeccion.visibility = View.GONE

        binding.etFiltroGenero.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, GENEROS)
        )
        binding.etFiltroGenero.threshold = 1

        binding.etFiltroPlataforma.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, PLATAFORMAS)
        )
        binding.etFiltroPlataforma.threshold = 1

        val modosFiltro = listOf("Modo: Cumple alguno (O)", "Modo: Cumple ambos (Y)")
        binding.spModoFiltro.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, modosFiltro)

        val opcionesOrden = listOf("Orden: Más recientes", "Orden: Nombre (A - Z)", "Orden: Nombre (Z - A)", "Orden: Más jugados")
        binding.spOrdenColeccion.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, opcionesOrden)
    }

    private fun setupRecyclerView() {
        adaptador = VideojuegoAdapter(
            onItemClick = { juego ->
                startActivity(
                    Intent(requireContext(), DetalleVideojuegoActivity::class.java)
                        .putExtra(DetalleVideojuegoActivity.EXTRA_VIDEOJUEGO_ID, juego.id)
                )
            }
        )
        binding.rvColeccion.layoutManager = LinearLayoutManager(requireContext())
        binding.rvColeccion.adapter = adaptador
    }

    private fun setupListeners() {
        binding.headerEstadisticas.setOnClickListener {
            val estaVisible = binding.contenedorDetalleEstadisticas.visibility == View.VISIBLE
            TransitionManager.beginDelayedTransition(binding.cardEstadisticas)
            if (estaVisible) {
                binding.contenedorDetalleEstadisticas.visibility = View.GONE
                binding.tvToggleEstadisticas.text = "▼ Ver detalles"
            } else {
                binding.contenedorDetalleEstadisticas.visibility = View.VISIBLE
                binding.tvToggleEstadisticas.text = "▲ Ocultar"
            }
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { ejecutarFiltrosConDebounce() }
        }

        binding.etFiltroTitulo.addTextChangedListener(watcher)
        binding.etFiltroGenero.addTextChangedListener(watcher)
        binding.etFiltroPlataforma.addTextChangedListener(watcher)

        binding.etFiltroTitulo.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                val drawableEnd = binding.etFiltroTitulo.compoundDrawables[2]
                if (drawableEnd != null && event.rawX >= (binding.etFiltroTitulo.right - drawableEnd.bounds.width())) {
                    binding.etFiltroTitulo.text.clear()
                    ejecutarFiltrosConDebounce()
                    return@setOnTouchListener true
                }
            }
            false
        }

        val listenerSpinner = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) { ejecutarFiltrosConDebounce() }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.spModoFiltro.onItemSelectedListener = listenerSpinner
        binding.spOrdenColeccion.onItemSelectedListener = listenerSpinner

        binding.btnLimpiarFiltros.setOnClickListener {
            binding.etFiltroTitulo.text.clear()
            binding.etFiltroGenero.text.clear()
            binding.etFiltroPlataforma.text.clear()
            binding.spModoFiltro.setSelection(0)
            binding.spOrdenColeccion.setSelection(0)
            ejecutarFiltrosConDebounce()
        }
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                bibliotecaViewModel.juegos.collect { juegos ->
                    todosLosJuegos.clear()
                    todosLosJuegos.addAll(juegos)
                    ejecutarFiltrosConDebounce()
                }
            }
        }
    }

    private fun ejecutarFiltrosConDebounce() {
        busquedaJob?.cancel()
        busquedaJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(200)
            val titulo = binding.etFiltroTitulo.text.toString().trim()
            val genero = binding.etFiltroGenero.text.toString().trim()
            val plataforma = binding.etFiltroPlataforma.text.toString().trim()
            val modoY = binding.spModoFiltro.selectedItemPosition == 1
            val orden = binding.spOrdenColeccion.selectedItemPosition

            val listaProcesada = withContext(Dispatchers.Default) {
                val filtrados = todosLosJuegos.filter { juego ->
                    val coincideTitulo = titulo.isBlank() || juego.titulo.contains(titulo, ignoreCase = true)
                    val coincideGenero = genero.isBlank() || juego.genero.contains(genero, ignoreCase = true)
                    val coincidePlataforma = plataforma.isBlank() || normalizarPlataforma(juego.plataforma)
                        .contains(normalizarPlataforma(plataforma), ignoreCase = true)

                    if (modoY) coincideTitulo && coincideGenero && coincidePlataforma
                    else coincideTitulo && (genero.isBlank() || coincideGenero) && (plataforma.isBlank() || coincidePlataforma)
                }

                when (orden) {
                    1 -> filtrados.sortedBy { it.titulo.lowercase() }
                    2 -> filtrados.sortedByDescending { it.titulo.lowercase() }
                    3 -> filtrados.sortedByDescending { it.vecesJugado }
                    else -> filtrados.sortedByDescending { it.creadoEn }
                }
            }

            adaptador.submitList(listaProcesada)
            actualizarEstadisticas(listaProcesada, todosLosJuegos.size)
        }
    }

    private fun actualizarEstadisticas(filtrados: List<Videojuego>, totalAbsoluto: Int) {
        val cantFiltrados = filtrados.size
        val completados = filtrados.count { it.estado == "Completado" || it.estado == "Todos los logros conseguidos" }
        val totalPartidas = filtrados.sumOf { it.vecesJugado }
        val porcentaje = if (cantFiltrados > 0) (completados * 100) / cantFiltrados else 0

        binding.tvStatTotal.text = cantFiltrados.toString()
        binding.tvStatCompletados.text = completados.toString()
        binding.tvStatPartidas.text = totalPartidas.toString()
        binding.pbProgresoColeccion.progress = porcentaje
        binding.tvStatPorcentaje.text = "$porcentaje% completado ($completados de $cantFiltrados juegos)"

        // 1. Vitrina de Trofeos con cantidades exactas requeridas (1, 5, 10 juegos)
        val unlockedGreen = Color.parseColor("#34D399")
        val unlockedGold = Color.parseColor("#F59E0B")
        val lockedColor = Color.parseColor("#64748B")

        val b1 = totalAbsoluto >= 1
        val b2 = totalAbsoluto >= 5
        val b3 = totalAbsoluto >= 10

        binding.tvInsignia1.text = if (b1) "🥉 Novato\n✨ ¡Conseguido!" else "🥉 Novato\n🔒 (1 juego)"
        binding.tvInsignia1.setTextColor(if (b1) unlockedGreen else lockedColor)

        binding.tvInsignia2.text = if (b2) "🥈 Jugador\n✨ ¡Conseguido!" else "🥈 Jugador\n🔒 (5 juegos)"
        binding.tvInsignia2.setTextColor(if (b2) unlockedGreen else lockedColor)

        binding.tvInsignia3.text = if (b3) "🏆 Leyenda\n✨ ¡Conseguido!" else "🏆 Leyenda\n🔒 (10 juegos)"
        binding.tvInsignia3.setTextColor(if (b3) unlockedGold else lockedColor)

        // 2. Resumen de Objetivos Gamer exacto
        binding.tvObjetivoGamer.text = when {
            totalAbsoluto >= 10 -> "🎯 Meta: ¡Rango Máximo Leyenda Alcanzado! ⭐"
            totalAbsoluto >= 5 -> "🎯 Siguiente Meta: Añade ${10 - totalAbsoluto} juego(s) más para alcanzar el rango Leyenda (10)"
            totalAbsoluto >= 1 -> "🎯 Siguiente Meta: Añade ${5 - totalAbsoluto} juego(s) más para alcanzar el rango Jugador (5)"
            else -> "🎯 Siguiente Meta: Añade tu primer juego para desbloquear Novato (1)"
        }

        // 3. Barra de Distribución por Plataformas Clara
        if (filtrados.isNotEmpty()) {
            val mapa = filtrados.groupingBy { normalizarPlataforma(it.plataforma) }.eachCount()
            val resumen = mapa.entries.joinToString(" • ") { (plat, cant) ->
                val pct = (cant * 100) / cantFiltrados
                "$plat ($pct%)"
            }
            binding.tvDistribucionPlataformas.text = "🕹️ Plataformas: $resumen"
        } else {
            binding.tvDistribucionPlataformas.text = "🕹️ Plataformas: Sin juegos en vista"
        }

        if (cantFiltrados == totalAbsoluto) {
            binding.tvCantidadJuegos.text = getString(R.string.cantidad_juegos, totalAbsoluto)
        } else {
            binding.tvCantidadJuegos.text = getString(R.string.cantidad_juegos_filtrados, cantFiltrados, totalAbsoluto)
        }

        if (totalAbsoluto == 0) {
            binding.tvSinResultados.text = "📚 Aún no hay juegos en tu colección.\n¡Añade tu primer juego para empezar!"
            binding.tvSinResultados.visibility = View.VISIBLE
        } else if (filtrados.isEmpty()) {
            binding.tvSinResultados.text = "🔍 No hay juegos que coincidan con la búsqueda actual."
            binding.tvSinResultados.visibility = View.VISIBLE
        } else {
            binding.tvSinResultados.visibility = View.GONE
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

    override fun onDestroyView() {
        busquedaJob?.cancel()
        busquedaJob = null
        _binding = null
        super.onDestroyView()
    }
}
