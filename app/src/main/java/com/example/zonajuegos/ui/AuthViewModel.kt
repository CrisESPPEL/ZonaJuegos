package com.example.zonajuegos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.zonajuegos.data.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val cargando: Boolean = false,
    val completado: Boolean = false,
    val cuentaEliminada: Boolean = false,
    val error: String? = null
)

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(AuthUiState())
    val estado: StateFlow<AuthUiState> = _estado.asStateFlow()

    val haySesion: Boolean
        get() = repository.haySesion

    fun iniciarSesion(correo: String, contrasena: String) {
        viewModelScope.launch {
            _estado.value = AuthUiState(cargando = true)

            try {
                repository.iniciarSesion(correo, contrasena)

                _estado.value = AuthUiState(
                    completado = true
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _estado.value = AuthUiState(
                    error = error.message
                        ?: "No se pudo iniciar sesión."
                )
            }
        }
    }

    fun registrar(
        nombre: String,
        correo: String,
        contrasena: String
    ) {
        viewModelScope.launch {
            _estado.value = AuthUiState(cargando = true)

            try {
                repository.registrar(
                    nombre,
                    correo,
                    contrasena
                )

                _estado.value = AuthUiState(
                    completado = true
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _estado.value = AuthUiState(
                    error = error.message
                        ?: "No se pudo crear la cuenta."
                )
            }
        }
    }

    fun cerrarSesion() {
        repository.cerrarSesion()
        _estado.value = AuthUiState()
    }

    fun borrarCuenta() {
        viewModelScope.launch {
            _estado.value = AuthUiState(cargando = true)

            try {
                repository.borrarCuenta()

                _estado.value = AuthUiState(
                    cuentaEliminada = true
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _estado.value = AuthUiState(
                    error = error.message
                        ?: "No se pudo eliminar la cuenta."
                )
            }
        }
    }

    fun limpiarEstado() {
        _estado.value = AuthUiState()
    }

    class Factory(
        private val repository: AuthRepository
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                return AuthViewModel(repository) as T
            }

            throw IllegalArgumentException(
                "ViewModel no reconocido: ${modelClass.name}"
            )
        }
    }
}