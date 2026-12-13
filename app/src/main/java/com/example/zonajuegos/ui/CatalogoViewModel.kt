package com.example.zonajuegos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.zonajuegos.data.entity.JuegoCatalogo
import com.example.zonajuegos.data.repository.CatalogoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

import kotlinx.coroutines.Dispatchers
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Encapsula el estado de la interfaz de usuario para el listado del catálogo de juegos.
 *
 * @property juegos Lista de juegos filtrados a mostrar.
 * @property cargando Indica si hay una operación asíncrona de carga en curso.
 * @property error Mensaje descriptivo de error en caso de fallo.
 */
data class CatalogoUiState(
    val juegos: List<JuegoCatalogo> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)

/**
 * Encapsula el estado de la interfaz de usuario para el detalle de un juego del catálogo.
 *
 * @property juego Instancia del juego consultado.
 * @property cargando Estado de carga del detalle.
 * @property error Mensaje de error si la consulta falla.
 * @property anadido Flag que indica si el juego fue añadido exitosamente a la biblioteca personal.
 */
data class DetalleCatalogoUiState(
    val juego: JuegoCatalogo? = null,
    val cargando: Boolean = false,
    val error: String? = null,
    val anadido: Boolean = false
)

/**
 * [ViewModel] encargado de gestionar la lógica de presentación y el estado para la exploración del catálogo online.
 *
 * @property repository Instancia del repositorio [CatalogoRepository].
 */
class CatalogoViewModel(private val repository: CatalogoRepository) : ViewModel() {

    private val _catalogo = MutableStateFlow(CatalogoUiState())
    val catalogo: StateFlow<CatalogoUiState> = _catalogo.asStateFlow()

    private val _detalle = MutableStateFlow(DetalleCatalogoUiState())
    val detalle: StateFlow<DetalleCatalogoUiState> = _detalle.asStateFlow()

    private var juegosGuardados: List<JuegoCatalogo> = emptyList()
    private var plataforma = ""
    private var categoria = ""

    init {
        viewModelScope.launch {
            repository.observarCatalogo().collect { juegos ->
                val estabaVacio = juegosGuardados.isEmpty()
                juegosGuardados = juegos
                publicarCoincidencias()
                if (estabaVacio && juegos.isEmpty() && !_catalogo.value.cargando) {
                    actualizarCatalogo()
                }
            }
        }
    }

    /**
     * Aplica los filtros seleccionados de plataforma y categoría y desencadena la consulta remota.
     */
    fun buscar(plataformaElegida: String, categoriaElegida: String) {
        plataforma = plataformaElegida
        categoria = categoriaElegida.trim().lowercase(Locale.ROOT)
        publicarCoincidencias()
        actualizarCatalogo()
    }

    /**
     * Filtra la lista en memoria en segundo plano ([Dispatchers.Default]) y actualiza el [StateFlow].
     */
    private fun publicarCoincidencias() {
        viewModelScope.launch(Dispatchers.Default) {
            val coincidencias = juegosGuardados.filter { juego ->
                coincidePlataforma(juego.plataforma) &&
                    (categoria.isBlank() || juego.genero.contains(categoria, ignoreCase = true))
            }
            _catalogo.update { it.copy(juegos = coincidencias) }
        }
    }

    /**
     * Verifica la correspondencia de nombres entre las plataformas seleccionadas y las devueltas por la API.
     */
    private fun coincidePlataforma(nombre: String): Boolean = when (plataforma.lowercase()) {
        "", "all" -> true
        "windows", "pc" -> nombre.contains("windows", ignoreCase = true) ||
            nombre.contains("pc", ignoreCase = true)
        "browser", "web", "navegador" -> nombre.contains("browser", ignoreCase = true) ||
            nombre.contains("web", ignoreCase = true)
        else -> nombre.contains(plataforma, ignoreCase = true)
    }

    /**
     * Ejecuta la sincronización remota del catálogo con el repositorio en una corrutina.
     */
    private fun actualizarCatalogo() {
        viewModelScope.launch {
            _catalogo.update { it.copy(cargando = true, error = null) }
            try {
                repository.actualizarCatalogo(
                    plataforma = plataforma.ifBlank { null },
                    categoria = categoria.ifBlank { null }
                )
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (e: Exception) {
                val tieneCache = juegosGuardados.isNotEmpty()
                val mensajeError = when {
                    e is UnknownHostException || e is ConnectException || e is SocketTimeoutException ->
                        if (tieneCache) "⚠️ Sin conexión a Internet. Mostrando datos guardados en caché local."
                        else "❌ Sin conexión a Internet. Comprueba tu red e inténtalo de nuevo."
                    else ->
                        if (tieneCache) "⚠️ FreeToGame no responde o hay problemas de servidor. Mostrando caché."
                        else "❌ No se pudo conectar con FreeToGame. Servidor no disponible."
                }
                _catalogo.update { it.copy(error = mensajeError) }
            } finally {
                _catalogo.update { it.copy(cargando = false) }
            }
        }
    }

    /**
     * Carga la información detallada de un juego determinado por su identificador.
     */
    fun cargarDetalle(id: Int) {
        viewModelScope.launch {
            _detalle.value = DetalleCatalogoUiState(cargando = true)
            try {
                _detalle.value = DetalleCatalogoUiState(juego = repository.obtenerDetalle(id))
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                _detalle.value = DetalleCatalogoUiState(error = error.message ?: "No se pudo abrir el juego.")
            }
        }
    }

    /**
     * Añade un juego del catálogo explorado a la biblioteca personal local.
     */
    fun anadirALaColeccion(id: Int) {
        viewModelScope.launch {
            try {
                repository.anadirALaColeccion(id)
                _detalle.update { it.copy(anadido = true, error = null) }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                _detalle.update { it.copy(error = error.message ?: "No se pudo guardar el juego.") }
            }
        }
    }

    /**
     * Vuelve a intentar la solicitud remota del catálogo.
     */
    fun reintentar() = actualizarCatalogo()

    /**
     * Factory de la clase [CatalogoViewModel].
     */
    class Factory(private val repository: CatalogoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CatalogoViewModel::class.java)) {
                return CatalogoViewModel(repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}

