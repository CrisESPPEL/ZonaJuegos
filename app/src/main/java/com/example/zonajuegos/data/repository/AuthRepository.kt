package com.example.zonajuegos.data.repository

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.io.IOException

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    val uidActual: String
        get() = auth.currentUser?.uid.orEmpty()

    val correoActual: String
        get() = auth.currentUser?.email.orEmpty()

    val haySesion: Boolean
        get() = auth.currentUser != null

    suspend fun iniciarSesion(
        correo: String,
        contrasena: String
    ) {
        try {
            auth.signInWithEmailAndPassword(
                correo.trim(),
                contrasena
            ).await()
        } catch (error: Exception) {
            throw traducirError(error)
        }
    }

    suspend fun registrar(
        nombre: String,
        correo: String,
        contrasena: String
    ) {
        val nombreValidado = nombre.trim()
        val correoValidado = correo.trim()

        require(nombreValidado.length in 2..30) {
            "El nombre debe tener entre 2 y 30 caracteres."
        }

        val resultado = try {
            auth.createUserWithEmailAndPassword(
                correoValidado,
                contrasena
            ).await()
        } catch (error: Exception) {
            throw traducirError(error)
        }

        val usuario = resultado.user
            ?: throw IOException("No se pudo crear el usuario.")

        val perfil = hashMapOf(
            "nombre" to nombreValidado,
            "descripcion" to "",
            "fotoUrl" to "",
            "fechaRegistro" to FieldValue.serverTimestamp()
        )

        try {
            db.collection("usuarios")
                .document(usuario.uid)
                .set(perfil)
                .await()
        } catch (error: Exception) {
            try {
                usuario.delete().await()
            } catch (_: Exception) {
                // Se conserva el error original.
            }

            throw traducirError(error)
        }
    }

    fun cerrarSesion() {
        auth.signOut()
    }

    suspend fun borrarCuenta() {
        val usuario = auth.currentUser
            ?: throw IllegalStateException("No hay una sesión activa.")

        try {
            db.collection("usuarios")
                .document(usuario.uid)
                .delete()
                .await()

            usuario.delete().await()
        } catch (error: Exception) {
            throw traducirError(error)
        }
    }

    private fun traducirError(error: Exception): Exception {
        if (error is FirebaseNetworkException) {
            return IOException(
                "No hay conexión. Comprueba Internet e inténtalo de nuevo.",
                error
            )
        }

        val codigo =
            (error as? FirebaseAuthException)?.errorCode

        val mensaje = when (codigo) {
            "ERROR_INVALID_EMAIL" ->
                "El correo electrónico no es válido."

            "ERROR_EMAIL_ALREADY_IN_USE" ->
                "Ese correo ya tiene una cuenta."

            "ERROR_WEAK_PASSWORD" ->
                "La contraseña no es suficientemente segura."

            "ERROR_WRONG_PASSWORD",
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_USER_NOT_FOUND" ->
                "El correo o la contraseña no son correctos."

            "ERROR_TOO_MANY_REQUESTS" ->
                "Demasiados intentos. Prueba más tarde."

            "ERROR_REQUIRES_RECENT_LOGIN" ->
                "Por seguridad, vuelve a iniciar sesión antes de borrar la cuenta."

            else -> null
        }

        return if (mensaje != null) {
            IOException(mensaje, error)
        } else {
            error
        }
    }
}