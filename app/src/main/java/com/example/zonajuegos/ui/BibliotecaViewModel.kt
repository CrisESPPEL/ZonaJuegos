package com.example.zonajuegos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.repository.BibliotecaRepository
import kotlinx.coroutines.flow.Flow

/**
 * [ViewModel] encargado de exponer el estado de la biblioteca de juegos y delegar las operaciones de datos al [BibliotecaRepository].
 *
 * Mantiene la separación de preocupaciones de la capa de vista y sobrevive a los cambios de configuración.
 *
 * @property repository Instancia del repositorio de la biblioteca.
 */
class BibliotecaViewModel(private val repository: BibliotecaRepository) : ViewModel() {

    /**
     * Flujo reactivo público que emite la lista completa de videojuegos guardados en Room.
     */
    val juegos: Flow<List<Videojuego>> = repository.observarJuegos()

    suspend fun insertar(juego: Videojuego) = repository.insertar(juego)
    suspend fun obtenerPorId(id: Int): Videojuego? = repository.obtenerPorId(id)
    suspend fun guardarEstado(id: Int, estado: String) = repository.guardarEstado(id, estado)
    suspend fun guardarTrailer(id: Int, url: String?) = repository.guardarTrailer(id, url)
    suspend fun partidasConUbicacion() = repository.partidasConUbicacion()
    suspend fun partidasConUbicacionDto() = repository.partidasConUbicacionDto()
    suspend fun registrarPartida(id: Int, latitud: Double?, longitud: Double?) =
        repository.registrarPartida(id, latitud, longitud)

    /**
     * Factory para la instanciación parametrizada de [BibliotecaViewModel].
     */
    class Factory(private val repository: BibliotecaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(BibliotecaViewModel::class.java)) {
                return BibliotecaViewModel(repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}

