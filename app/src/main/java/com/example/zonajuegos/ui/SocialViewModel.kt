package com.example.zonajuegos.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.zonajuegos.data.entity.Comentario
import com.example.zonajuegos.data.entity.ConversacionResumen
import com.example.zonajuegos.data.entity.MensajeChat
import com.example.zonajuegos.data.entity.Publicacion
import com.example.zonajuegos.data.entity.UsuarioComunidad
import com.example.zonajuegos.data.repository.SocialRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    val perfil: UsuarioComunidad? = null,
    val correo: String = "",
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
)

data class FeedUiState(
    val publicaciones: List<Publicacion> = emptyList(),
    val cargando: Boolean = false,
    val publicando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
)

data class UsuariosUiState(
    val usuarios: List<UsuarioComunidad> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)

data class PerfilAjenoUiState(
    val perfil: UsuarioComunidad? = null,
    val publicaciones: List<Publicacion> = emptyList(),
    val cargandoPerfil: Boolean = false,
    val cargandoPublicaciones: Boolean = false,
    val errorPerfil: String? = null,
    val errorPublicaciones: String? = null
)

data class ConversacionesUiState(
    val conversaciones: List<ConversacionResumen> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)

data class MensajesUiState(
    val mensajes: List<MensajeChat> = emptyList(),
    val cargando: Boolean = false,
    val enviando: Boolean = false,
    val envioCompletado: Boolean = false,
    val error: String? = null
)

data class ComentariosUiState(
    val postId: String = "",
    val comentarios: List<Comentario> = emptyList(),
    val cargando: Boolean = false,
    val enviando: Boolean = false,
    val error: String? = null
)

class SocialViewModel(
    private val repository: SocialRepository
) : ViewModel() {

    val uidActual: String
        get() = repository.uidActual

    // --------------------------------------------------
    // ESTADOS
    // --------------------------------------------------

    private val _perfil = MutableStateFlow(PerfilUiState())
    val perfil: StateFlow<PerfilUiState> = _perfil.asStateFlow()

    private val _feed = MutableStateFlow(FeedUiState())
    val feed: StateFlow<FeedUiState> = _feed.asStateFlow()

    private val _usuarios = MutableStateFlow(UsuariosUiState())
    val usuarios: StateFlow<UsuariosUiState> = _usuarios.asStateFlow()

    private val _perfilAjeno = MutableStateFlow(PerfilAjenoUiState())
    val perfilAjeno: StateFlow<PerfilAjenoUiState> = _perfilAjeno.asStateFlow()

    private val _conversaciones = MutableStateFlow(ConversacionesUiState())
    val conversaciones: StateFlow<ConversacionesUiState> =
        _conversaciones.asStateFlow()

    private val _mensajes = MutableStateFlow(MensajesUiState())
    val mensajes: StateFlow<MensajesUiState> = _mensajes.asStateFlow()

    // Los trabajos de observación se pueden cancelar al volver a iniciarlos.
    private var feedJob: Job? = null
    private var publicacionesUsuarioJob: Job? = null
    private var conversacionesJob: Job? = null
    private var mensajesJob: Job? = null

    // --------------------------------------------------
    // PERFIL PROPIO
    // --------------------------------------------------

    fun cargarMiPerfil() {
        viewModelScope.launch {
            _perfil.update {
                it.copy(cargando = true, error = null, mensaje = null)
            }

            try {
                val usuario = repository.cargarMiPerfil()

                _perfil.update {
                    it.copy(
                        perfil = usuario,
                        correo = repository.correoActual,
                        cargando = false,
                        error = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _perfil.update {
                    it.copy(
                        cargando = false,
                        error = error.message ?: "No se pudo cargar el perfil."
                    )
                }
            }
        }
    }

    fun guardarPerfil(nombre: String, descripcion: String) {
        viewModelScope.launch {
            _perfil.update {
                it.copy(guardando = true, error = null, mensaje = null)
            }

            try {
                val actualizado = repository.actualizarPerfil(
                    nombre = nombre,
                    descripcion = descripcion
                )

                _perfil.update {
                    it.copy(
                        perfil = actualizado,
                        guardando = false,
                        mensaje = "Perfil actualizado correctamente.",
                        error = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _perfil.update {
                    it.copy(
                        guardando = false,
                        error = error.message ?: "No se pudo actualizar el perfil."
                    )
                }
            }
        }
    }

    fun limpiarMensajePerfil() {
        _perfil.update { it.copy(mensaje = null) }
    }

    // --------------------------------------------------
    // FEED DE PUBLICACIONES
    // --------------------------------------------------

    fun observarFeed() {
        if (feedJob?.isActive == true) return

        feedJob = viewModelScope.launch {
            _feed.update {
                it.copy(cargando = true, error = null)
            }

            repository.observarFeed()
                .catch { error ->
                    if (error is CancellationException) throw error

                    _feed.update {
                        it.copy(
                            cargando = false,
                            error = error.message ?: "No se pudo cargar el feed."
                        )
                    }
                }
                .collect { publicaciones ->
                    _feed.update {
                        it.copy(
                            publicaciones = publicaciones,
                            cargando = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun reintentarFeed() {
        feedJob?.cancel()
        feedJob = null
        observarFeed()
    }

    fun crearPublicacion(
        texto: String,
        juegoVinculado: String?,
        imagenUri: Uri?
    ) {
        viewModelScope.launch {
            _feed.update {
                it.copy(publicando = true, error = null, mensaje = null)
            }

            try {
                repository.crearPublicacion(
                    texto = texto,
                    juegoVinculado = juegoVinculado,
                    imagenUri = imagenUri
                )

                _feed.update {
                    it.copy(
                        publicando = false,
                        mensaje = "Publicación creada correctamente.",
                        error = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _feed.update {
                    it.copy(
                        publicando = false,
                        error = error.message ?: "No se pudo crear la publicación."
                    )
                }
            }
        }
    }

    fun borrarPublicacion(postId: String) {
        viewModelScope.launch {
            _feed.update { it.copy(error = null, mensaje = null) }

            try {
                repository.borrarPublicacion(postId)
                _feed.update {
                    it.copy(mensaje = "Publicación eliminada.")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _feed.update {
                    it.copy(
                        error = error.message ?: "No se pudo eliminar la publicación."
                    )
                }
            }
        }
    }

    fun cambiarLike(postId: String) {
        viewModelScope.launch {
            try {
                repository.cambiarLike(postId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _feed.update {
                    it.copy(
                        error = error.message ?: "No se pudo actualizar el me gusta."
                    )
                }
            }
        }
    }

    fun limpiarMensajeFeed() {
        _feed.update { it.copy(mensaje = null) }
    }

    fun limpiarErrorFeed() {
        _feed.update { it.copy(error = null) }
    }

    // --------------------------------------------------
    // LISTADO DE USUARIOS
    // --------------------------------------------------

    fun cargarUsuarios() {
        viewModelScope.launch {
            _usuarios.update {
                it.copy(cargando = true, error = null)
            }

            try {
                val lista = repository.cargarUsuarios()

                _usuarios.update {
                    it.copy(
                        usuarios = lista,
                        cargando = false,
                        error = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _usuarios.update {
                    it.copy(
                        cargando = false,
                        error = error.message ?: "No se pudieron cargar los usuarios."
                    )
                }
            }
        }
    }

    // --------------------------------------------------
    // PERFIL DE OTRO USUARIO Y SUS PUBLICACIONES
    // --------------------------------------------------

    fun cargarPerfilAjeno(uid: String) {
        viewModelScope.launch {
            _perfilAjeno.update {
                it.copy(cargandoPerfil = true, errorPerfil = null)
            }

            try {
                val usuario = repository.cargarPerfil(uid)

                _perfilAjeno.update {
                    it.copy(
                        perfil = usuario,
                        cargandoPerfil = false,
                        errorPerfil = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _perfilAjeno.update {
                    it.copy(
                        cargandoPerfil = false,
                        errorPerfil = error.message ?: "No se pudo cargar el perfil."
                    )
                }
            }
        }

        publicacionesUsuarioJob?.cancel()
        publicacionesUsuarioJob = viewModelScope.launch {
            _perfilAjeno.update {
                it.copy(cargandoPublicaciones = true, errorPublicaciones = null)
            }

            repository.observarPublicacionesUsuario(uid)
                .catch { error ->
                    if (error is CancellationException) throw error

                    _perfilAjeno.update {
                        it.copy(
                            cargandoPublicaciones = false,
                            errorPublicaciones = error.message
                                ?: "No se pudieron cargar las publicaciones."
                        )
                    }
                }
                .collect { publicaciones ->
                    _perfilAjeno.update {
                        it.copy(
                            publicaciones = publicaciones,
                            cargandoPublicaciones = false,
                            errorPublicaciones = null
                        )
                    }
                }
        }
    }

    // --------------------------------------------------
    // CONVERSACIONES
    // --------------------------------------------------

    fun observarConversaciones() {
        if (conversacionesJob?.isActive == true) return

        conversacionesJob = viewModelScope.launch {
            _conversaciones.update {
                it.copy(cargando = true, error = null)
            }

            repository.observarConversaciones()
                .catch { error ->
                    if (error is CancellationException) throw error

                    _conversaciones.update {
                        it.copy(
                            cargando = false,
                            error = error.message ?: "No se pudieron cargar las conversaciones."
                        )
                    }
                }
                .collect { lista ->
                    _conversaciones.update {
                        it.copy(
                            conversaciones = lista,
                            cargando = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun reintentarConversaciones() {
        conversacionesJob?.cancel()
        conversacionesJob = null
        observarConversaciones()
    }

    // --------------------------------------------------
    // MENSAJES
    // --------------------------------------------------

    fun observarMensajes(chatId: String) {
        mensajesJob?.cancel()

        mensajesJob = viewModelScope.launch {
            _mensajes.value = MensajesUiState(cargando = true)

            repository.observarMensajes(chatId)
                .catch { error ->
                    if (error is CancellationException) throw error

                    _mensajes.update {
                        it.copy(
                            cargando = false,
                            error = error.message ?: "No se pudieron cargar los mensajes."
                        )
                    }
                }
                .collect { lista ->
                    _mensajes.update {
                        it.copy(
                            mensajes = lista,
                            cargando = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun enviarMensaje(receptorUid: String, texto: String) {
        viewModelScope.launch {
            _mensajes.update {
                it.copy(enviando = true, envioCompletado = false, error = null)
            }

            try {
                repository.enviarMensaje(receptorUid, texto)

                _mensajes.update {
                    it.copy(
                        enviando = false,
                        envioCompletado = true,
                        error = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _mensajes.update {
                    it.copy(
                        enviando = false,
                        envioCompletado = false,
                        error = error.message ?: "No se pudo enviar el mensaje."
                    )
                }
            }
        }
    }

    fun limpiarEnvioCompletado() {
        _mensajes.update {
            it.copy(envioCompletado = false)
        }
    }

    fun reintentarMensajes(chatId: String) {
        mensajesJob?.cancel()
        mensajesJob = null
        observarMensajes(chatId)
    }

    fun limpiarErrorMensajes() {
        _mensajes.update {
            it.copy(error = null)
        }
    }

    // Detener observación del feed
    fun detenerObservacionFeed() {
        feedJob?.cancel()
        feedJob = null
    }

    // Detener observación de conversaciones
    fun detenerObservacionConversaciones() {
        conversacionesJob?.cancel()
        conversacionesJob = null
    }


    private val _comentarios = MutableStateFlow(ComentariosUiState())
    val comentarios: StateFlow<ComentariosUiState> =
        _comentarios.asStateFlow()

    private var comentariosJob: Job? = null

    fun observarComentarios(postId: String) {
        comentariosJob?.cancel()

        comentariosJob = viewModelScope.launch {
            _comentarios.value = ComentariosUiState(
                postId = postId,
                cargando = true
            )

            repository.observarComentarios(postId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _comentarios.update {
                        it.copy(
                            cargando = false,
                            error = error.message
                                ?: "No se pudieron cargar los comentarios."
                        )
                    }
                }
                .collect { lista ->
                    _comentarios.update {
                        it.copy(
                            comentarios = lista,
                            cargando = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun crearComentario(postId: String, texto: String) {
        viewModelScope.launch {
            _comentarios.update {
                it.copy(enviando = true, error = null)
            }

            try {
                repository.crearComentario(postId, texto)
                _comentarios.update {
                    it.copy(enviando = false)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _comentarios.update {
                    it.copy(
                        enviando = false,
                        error = error.message
                            ?: "No se pudo publicar el comentario."
                    )
                }
            }
        }
    }

    fun borrarComentario(postId: String, comentarioId: String) {
        viewModelScope.launch {
            try {
                repository.borrarComentario(postId, comentarioId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _comentarios.update {
                    it.copy(
                        error = error.message
                            ?: "No se pudo borrar el comentario."
                    )
                }
            }
        }
    }

    fun cambiarFotoPerfil(uri: Uri) {
        viewModelScope.launch {
            _perfil.update {
                it.copy(guardando = true, error = null, mensaje = null)
            }

            try {
                val actualizado = repository.actualizarFotoPerfil(uri)
                _perfil.update {
                    it.copy(
                        perfil = actualizado,
                        guardando = false,
                        mensaje = "Foto de perfil actualizada.",
                        error = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _perfil.update {
                    it.copy(
                        guardando = false,
                        error = error.message
                            ?: "No se pudo actualizar la foto."
                    )
                }
            }
        }
    }

    fun detenerObservacionComentarios() {
        comentariosJob?.cancel()
        comentariosJob = null
    }


    // --------------------------------------------------
    // FACTORY
    // --------------------------------------------------

    class Factory(
        private val repository: SocialRepository
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SocialViewModel::class.java)) {
                return SocialViewModel(repository) as T
            }

            throw IllegalArgumentException(
                "ViewModel no reconocido: ${modelClass.name}"
            )
        }
    }
}