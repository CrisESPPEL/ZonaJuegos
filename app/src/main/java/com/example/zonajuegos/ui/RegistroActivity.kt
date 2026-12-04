package com.example.zonajuegos.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.zonajuegos.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Pantalla de registro de nuevos usuarios en Firebase Authentication y creación de perfil en Firestore.
 *
 * Implementa una estrategia de tolerancia a fallos conservando el perfil en memoria en caso de que la cuenta
 * se cree en Auth pero falle la persistencia del perfil en Firestore.
 */
class RegistroActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private lateinit var etNombre: EditText
    private lateinit var etCorreo: EditText
    private lateinit var etContrasena: EditText
    private lateinit var etRepetirContrasena: EditText
    private lateinit var btnCrearCuenta: Button
    private lateinit var progressRegistro: ProgressBar

    // Se conservan para reintentar el perfil si se crea la cuenta pero falla la escritura en Firestore.
    private var uidPendiente: String? = null
    private var perfilPendiente: HashMap<String, Any>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registro)

        initServices()
        initViews()
        setupListeners()
    }

    /**
     * Inicializa las instancias de Firebase.
     */
    private fun initServices() {
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
    }

    /**
     * Obtiene la referencia a los elementos de interfaz XML.
     */
    private fun initViews() {
        etNombre = findViewById(R.id.etNombreRegistro)
        etCorreo = findViewById(R.id.etCorreoRegistro)
        etContrasena = findViewById(R.id.etContrasenaRegistro)
        etRepetirContrasena = findViewById(R.id.etRepetirContrasenaRegistro)
        btnCrearCuenta = findViewById(R.id.btnCrearCuenta)
        progressRegistro = findViewById(R.id.progressRegistro)
    }

    /**
     * Define los eventos de interacción.
     */
    private fun setupListeners() {
        btnCrearCuenta.setOnClickListener {
            if (uidPendiente != null && perfilPendiente != null) {
                guardarPerfil()
            } else {
                crearCuenta()
            }
        }

        findViewById<TextView>(R.id.tvVolverALogin).setOnClickListener {
            finish()
        }
    }

    /**
     * Valida la información del formulario e inicia la creación del usuario con Corrutinas y Firebase Auth.
     */
    private fun crearCuenta() {
        val nombre = etNombre.text.toString().trim()
        val correo = etCorreo.text.toString().trim()
        val contrasena = etContrasena.text.toString()
        val repetir = etRepetirContrasena.text.toString()

        if (nombre.isBlank()) {
            etNombre.error = "Escribe tu nombre."
            etNombre.requestFocus()
            return
        }

        if (correo.isBlank()) {
            etCorreo.error = "Escribe tu correo electrónico."
            etCorreo.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            etCorreo.error = "Escribe un correo electrónico válido."
            etCorreo.requestFocus()
            return
        }

        if (contrasena.length < 6) {
            etContrasena.error = "La contraseña debe tener al menos 6 caracteres."
            etContrasena.requestFocus()
            return
        }

        if (repetir.isBlank()) {
            etRepetirContrasena.error = "Repite la contraseña."
            etRepetirContrasena.requestFocus()
            return
        }

        if (contrasena != repetir) {
            etRepetirContrasena.error = "Las contraseñas no coinciden."
            etRepetirContrasena.requestFocus()
            return
        }

        mostrarCarga(true)

        lifecycleScope.launch {
            try {
                val resultado = auth.createUserWithEmailAndPassword(correo, contrasena).await()
                val usuario = resultado.user

                if (usuario == null) {
                    mostrarCarga(false)
                    Toast.makeText(
                        this@RegistroActivity,
                        "Se creó la cuenta, pero no se pudo obtener su uid.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                uidPendiente = usuario.uid
                perfilPendiente = hashMapOf(
                    "nombre" to nombre,
                    "email" to correo,
                    "fechaRegistro" to FieldValue.serverTimestamp()
                )

                guardarPerfilCorrutina()
            } catch (error: Exception) {
                mostrarCarga(false)
                Toast.makeText(
                    this@RegistroActivity,
                    mensajeErrorRegistro(error),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    /**
     * Persiste los datos del perfil del usuario en la colección `usuarios` de Cloud Firestore.
     */
    private fun guardarPerfil() {
        lifecycleScope.launch {
            guardarPerfilCorrutina()
        }
    }

    private suspend fun guardarPerfilCorrutina() {
        val uid = uidPendiente ?: return
        val perfil = perfilPendiente ?: return

        mostrarCarga(true)

        try {
            firestore.collection("usuarios")
                .document(uid)
                .set(perfil)
                .await()
            abrirPantallaPrincipal()
        } catch (_: Exception) {
            mostrarCarga(false)
            btnCrearCuenta.text = "Reintentar guardar perfil"

            Toast.makeText(
                this,
                "La cuenta se creó, pero no se pudo guardar el perfil. " +
                        "Comprueba Internet y pulsa Reintentar.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    /**
     * Ajusta los componentes visuales durante los procesos de carga.
     */
    private fun mostrarCarga(cargando: Boolean) {
        progressRegistro.visibility = if (cargando) View.VISIBLE else View.GONE
        btnCrearCuenta.isEnabled = !cargando

        val camposEditables = !cargando && uidPendiente == null
        etNombre.isEnabled = camposEditables
        etCorreo.isEnabled = camposEditables
        etContrasena.isEnabled = camposEditables
        etRepetirContrasena.isEnabled = camposEditables
    }

    /**
     * Traduce excepciones técnicas de Firebase Auth a mensajes explicativos para el usuario.
     */
    private fun mensajeErrorRegistro(error: Exception): String {
        return when {
            error is FirebaseNetworkException ->
                "No hay conexión. Comprueba Internet e inténtalo de nuevo."

            error is FirebaseAuthUserCollisionException ||
                    (error is FirebaseAuthException &&
                            error.errorCode == "ERROR_EMAIL_ALREADY_IN_USE") ->
                "Ese correo ya tiene una cuenta."

            error is FirebaseAuthException &&
                    error.errorCode == "ERROR_INVALID_EMAIL" ->
                "Escribe un correo electrónico válido."

            error is FirebaseAuthException &&
                    error.errorCode == "ERROR_WEAK_PASSWORD" ->
                "La contraseña debe tener al menos 6 caracteres."

            error is FirebaseAuthException &&
                    error.errorCode == "ERROR_TOO_MANY_REQUESTS" ->
                "Se han realizado demasiados intentos. Prueba más tarde."

            else ->
                "No se pudo crear la cuenta. Inténtalo de nuevo."
        }
    }

    /**
     * Navega a [MainActivity] finalizando la pila de actividades de autenticación.
     */
    private fun abrirPantallaPrincipal() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }
}
