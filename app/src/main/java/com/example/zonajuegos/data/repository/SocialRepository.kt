package com.example.zonajuegos.data.repository

import android.content.Context
import android.net.Uri
import com.example.zonajuegos.data.entity.Conversacion
import com.example.zonajuegos.data.entity.ConversacionResumen
import com.example.zonajuegos.data.entity.MensajeChat
import com.example.zonajuegos.data.entity.Publicacion
import com.example.zonajuegos.data.entity.UsuarioComunidad
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.IOException
import com.example.zonajuegos.data.remote.CloudinaryDataSource
import com.example.zonajuegos.data.entity.Comentario

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SocialRepository(
    context: Context,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private val appContext = context.applicationContext

    private val cloudinaryDataSource =
        CloudinaryDataSource(appContext)

    val uidActual: String
        get() = auth.currentUser?.uid.orEmpty()

    val correoActual: String
        get() = auth.currentUser?.email.orEmpty()

    // --------------------------------------------------
    // PERFIL
    // --------------------------------------------------

    suspend fun cargarMiPerfil(): UsuarioComunidad {
        val uid = uidActual
        if (uid.isBlank()) throw IllegalStateException("No hay una sesión activa.")

        return cargarPerfil(uid).copy(correo = correoActual)
    }

    suspend fun cargarPerfil(uid: String): UsuarioComunidad {
        require(uid.isNotBlank()) { "El usuario solicitado no es válido." }

        val documento = db.collection("usuarios")
            .document(uid)
            .get()
            .await()

        if (!documento.exists()) {
            throw IOException("No se encontró el perfil del usuario.")
        }

        return documento.toObject(UsuarioComunidad::class.java)
            ?.copy(uid = uid)
            ?: throw IOException("No se pudieron interpretar los datos del perfil.")
    }

    suspend fun actualizarPerfil(
        nombre: String,
        descripcion: String
    ): UsuarioComunidad {
        val uid = uidActual
        if (uid.isBlank()) throw IllegalStateException("No hay una sesión activa.")

        val nombreValidado = nombre.trim()
        val descripcionValidada = descripcion.trim()

        require(nombreValidado.length in 2..30) {
            "El nombre debe tener entre 2 y 30 caracteres."
        }
        require(descripcionValidada.length <= 160) {
            "La descripción no puede superar los 160 caracteres."
        }

        db.collection("usuarios")
            .document(uid)
            .update(
                mapOf(
                    "nombre" to nombreValidado,
                    "descripcion" to descripcionValidada
                )
            )
            .await()

        return cargarMiPerfil()
    }


    // --------------------------------------------------
    // FOTO DE PERFIL
    // --------------------------------------------------

    suspend fun actualizarFotoPerfil(uri: Uri): UsuarioComunidad {
        val uid = uidActual
        if (uid.isBlank()) {
            throw IllegalStateException("No hay una sesión activa.")
        }

        val mime = appContext.contentResolver.getType(uri).orEmpty()
        require(mime.startsWith("image/")) {
            "Selecciona un archivo de imagen válido."
        }

        val url = cloudinaryDataSource.subirImagen(uri)

        db.collection("usuarios")
            .document(uid)
            .update("fotoUrl", url)
            .await()

        return cargarMiPerfil()
    }

    // --------------------------------------------------
    // COMENTARIOS
    // --------------------------------------------------

    fun observarComentarios(postId: String): Flow<List<Comentario>> =
        callbackFlow {
            require(postId.isNotBlank()) {
                "La publicación no es válida."
            }

            val listener = db.collection("posts")
                .document(postId)
                .collection("comentarios")
                .orderBy("fechaServer", Query.Direction.ASCENDING)
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        val comentarios = snapshot.documents.mapNotNull { doc ->
                            doc.toObject(Comentario::class.java)
                                ?.copy(id = doc.id, postId = postId)
                        }
                        trySend(comentarios)
                    }
                }

            awaitClose { listener.remove() }
        }


    suspend fun crearComentario(postId: String, texto: String) {
        val uid = uidActual
        if (uid.isBlank()) {
            throw IllegalStateException("No hay una sesión activa.")
        }

        val textoValidado = texto.trim()

        require(postId.isNotBlank()) {
            "La publicación no es válida."
        }
        require(textoValidado.isNotEmpty()) {
            "Escribe un comentario."
        }
        require(textoValidado.length <= 500) {
            "El comentario no puede superar los 500 caracteres."
        }

        val perfil = cargarMiPerfil()

        val comentario = hashMapOf(
            "postId" to postId,
            "autorUid" to uid,
            "autorNombre" to perfil.nombre,
            "autorFotoUrl" to (perfil.fotoUrl ?: ""),
            "texto" to textoValidado,
            "fechaServer" to FieldValue.serverTimestamp()
        )

        db.collection("posts")
            .document(postId)
            .collection("comentarios")
            .add(comentario)
            .await()
    }



    suspend fun borrarComentario(postId: String, comentarioId: String) {
        val uid = uidActual
        if (uid.isBlank()) {
            throw IllegalStateException("No hay una sesión activa.")
        }

        val comentarioRef = db.collection("posts")
            .document(postId)
            .collection("comentarios")
            .document(comentarioId)

        val comentario = comentarioRef.get().await()

        if (!comentario.exists()) {
            throw IOException("El comentario ya no existe.")
        }

        if (comentario.getString("autorUid") != uid) {
            throw SecurityException(
                "Solo puedes borrar tus propios comentarios."
            )
        }

        comentarioRef.delete().await()
    }



    // --------------------------------------------------
    // PUBLICACIONES
    // --------------------------------------------------

    fun observarFeed(): Flow<List<Publicacion>> = callbackFlow {
        val listener = db.collection("posts")
            .orderBy("fechaServer", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    trySend(convertirPublicaciones(snapshot))
                }
            }

        awaitClose {
            listener.remove()
        }
    }

    fun observarPublicacionesUsuario(uid: String): Flow<List<Publicacion>> =
        callbackFlow {

            val listener = db.collection("posts")
                .whereEqualTo("autorUid", uid)
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        val publicaciones = convertirPublicaciones(snapshot)
                            .sortedByDescending { it.obtenerFechaLong() }

                        trySend(publicaciones)
                    }
                }

            awaitClose {
                listener.remove()
            }
        }

    private fun convertirPublicaciones(
        snapshot: QuerySnapshot
    ): List<Publicacion> {
        return snapshot.documents.mapNotNull { documento ->
            documento.toObject(Publicacion::class.java)
                ?.copy(id = documento.id)
        }
    }

    suspend fun crearPublicacion(
        texto: String,
        juegoVinculado: String?,
        imagenUri: Uri?
    ) {
        val uid = uidActual
        if (uid.isBlank()) throw IllegalStateException("No hay una sesión activa.")

        val textoValidado = texto.trim()
        require(textoValidado.isNotEmpty()) {
            "El texto de la publicación no puede estar vacío."
        }
        require(textoValidado.length <= 1000) {
            "La publicación no puede superar los 1000 caracteres."
        }

        // Los datos públicos del autor se obtienen aquí, no en el Fragment.
        val perfil = cargarMiPerfil()

        val urlImagen = subirImagenSiEsNecesario(imagenUri)

        val datos = hashMapOf(
            "autorUid" to uid,
            "autorNombre" to perfil.nombre,
            "autorFotoUrl" to (perfil.fotoUrl ?: ""),
            "texto" to textoValidado,
            "imagenUrl" to (urlImagen ?: ""),
            "juegoVinculado" to (juegoVinculado ?: ""),
            "fechaServer" to FieldValue.serverTimestamp(),
            "likesCount" to 0,
            "likesArray" to emptyList<String>()
        )

        db.collection("posts")
            .add(datos)
            .await()
    }

    private suspend fun subirImagenSiEsNecesario(uri: Uri?): String? {
        if (uri == null) return null

        val uriTexto = uri.toString()

        if (uriTexto.startsWith("https://") ||
            uriTexto.startsWith("http://")
        ) {
            return uriTexto
        }

        return cloudinaryDataSource.subirImagen(uri)
    }

    suspend fun borrarPublicacion(postId: String) {
        require(postId.isNotBlank()) { "La publicación no es válida." }

        db.collection("posts")
            .document(postId)
            .delete()
            .await()
    }

    suspend fun cambiarLike(postId: String) {
        val uid = uidActual
        if (uid.isBlank()) throw IllegalStateException("No hay una sesión activa.")

        val referencia = db.collection("posts").document(postId)

        db.runTransaction { transaccion ->
            val documento = transaccion.get(referencia)

            if (!documento.exists()) {
                throw IOException("La publicación ya no existe.")
            }

            val likes = (documento.get("likesArray") as? List<*>)
                ?.filterIsInstance<String>()
                ?.toMutableList()
                ?: mutableListOf()

            if (likes.contains(uid)) {
                likes.remove(uid)
            } else {
                likes.add(uid)
            }

            transaccion.update(
                referencia,
                mapOf(
                    "likesArray" to likes,
                    "likesCount" to likes.size
                )
            )
        }.await()
    }

    // --------------------------------------------------
    // USUARIOS
    // --------------------------------------------------

    suspend fun cargarUsuarios(): List<UsuarioComunidad> {
        val uidActual = uidActual
        if (uidActual.isBlank()) throw IllegalStateException("No hay una sesión activa.")

        val snapshot = db.collection("usuarios")
            .get()
            .await()

        return snapshot.documents.mapNotNull { documento ->
            documento.toObject(UsuarioComunidad::class.java)
                ?.copy(uid = documento.id)
        }.filter { it.uid != uidActual }
    }

    // --------------------------------------------------
    // CONVERSACIONES
    // --------------------------------------------------

    fun observarConversaciones(): Flow<List<ConversacionResumen>> =
        callbackFlow {

            val uid = uidActual
            if (uid.isBlank()) {
                close(IllegalStateException("No hay una sesión activa."))
                return@callbackFlow
            }

            val listener = db.collection("conversaciones")
                .whereArrayContains("participantes", uid)
                .orderBy("fechaUltimo", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }

                    if (snapshot == null) return@addSnapshotListener

                    // El nombre del otro usuario se obtiene en el repositorio.
                    launch {
                        try {
                            val lista = snapshot.documents.mapNotNull { documento ->
                                val conversacion = documento
                                    .toObject(Conversacion::class.java)
                                    ?.copy(chatId = documento.id)
                                    ?: return@mapNotNull null

                                val otroUid = conversacion.participantes
                                    .firstOrNull { it != uid }
                                    ?: return@mapNotNull null

                                val perfil = db.collection("usuarios")
                                    .document(otroUid)
                                    .get()
                                    .await()

                                ConversacionResumen(
                                    conversacion = conversacion,
                                    otroUid = otroUid,
                                    otroNombre = perfil.getString("nombre")
                                        ?: "Jugador",
                                    otroFotoUrl = perfil.getString("fotoUrl")
                                )
                            }

                            trySend(lista)
                        } catch (errorCarga: Exception) {
                            close(errorCarga)
                        }
                    }
                }

            awaitClose {
                listener.remove()
            }
        }

    // --------------------------------------------------
    // MENSAJES
    // --------------------------------------------------

    fun observarMensajes(chatId: String): Flow<List<MensajeChat>> =
        callbackFlow {

            val listener = db.collection("conversaciones")
                .document(chatId)
                .collection("mensajes")
                .orderBy("fechaServer", Query.Direction.ASCENDING)
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        val mensajes = snapshot.documents.mapNotNull { documento ->
                            documento.toObject(MensajeChat::class.java)
                                ?.copy(id = documento.id)
                        }

                        trySend(mensajes)
                    }
                }

            awaitClose {
                listener.remove()
            }
        }

    suspend fun enviarMensaje(
        receptorUid: String,
        texto: String
    ) {
        val emisorUid = uidActual
        if (emisorUid.isBlank()) throw IllegalStateException("No hay una sesión activa.")
        require(receptorUid.isNotBlank() && receptorUid != emisorUid) {
            "El destinatario no es válido."
        }

        val textoValidado = texto.trim()
        require(textoValidado.isNotEmpty()) {
            "El mensaje no puede estar vacío."
        }
        require(textoValidado.length <= 2000) {
            "El mensaje es demasiado largo."
        }

        val chatId = if (emisorUid < receptorUid) {
            "${emisorUid}_${receptorUid}"
        } else {
            "${receptorUid}_${emisorUid}"
        }

        val referenciaChat = db.collection("conversaciones")
            .document(chatId)

        val referenciaMensaje = referenciaChat
            .collection("mensajes")
            .document()

        val datosConversacion = hashMapOf(
            "chatId" to chatId,
            "participantes" to listOf(emisorUid, receptorUid),
            "ultimoMensaje" to textoValidado,
            "fechaUltimo" to FieldValue.serverTimestamp()
        )

        val datosMensaje = hashMapOf(
            "emisorUid" to emisorUid,
            "receptorUid" to receptorUid,
            "texto" to textoValidado,
            "fechaServer" to FieldValue.serverTimestamp()
        )

        // Las dos escrituras se confirman juntas.
        db.batch().apply {

            // Primero se crea o actualiza la conversación.
            referenciaChat
                .set(datosConversacion, SetOptions.merge())
                .await()

            // Después se guarda el mensaje en su subcolección.
            referenciaMensaje
                .set(datosMensaje)
                .await()

        }.commit().await()
    }
}