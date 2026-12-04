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
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Pantalla de autenticación de usuarios mediante Firebase Authentication.
 *
 * Valida los datos de entrada, gestiona las excepciones de autenticación y redirige a [MainActivity].
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var etCorreo: EditText
    private lateinit var etContrasena: EditText
    private lateinit var btnIniciarSesion: Button
    private lateinit var progressLogin: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()

        // Si ya existe un usuario autenticado activo en Firebase, se redirige inmediatamente.
        if (auth.currentUser != null) {
            abrirPantallaPrincipal()
            return
        }

        setContentView(R.layout.activity_login)
        initViews()
        setupListeners()
    }

    /**
     * Inicializa las referencias a los controles XML de la interfaz.
     */
    private fun initViews() {
        etCorreo = findViewById(R.id.etCorreoLogin)
        etContrasena = findViewById(R.id.etContrasenaLogin)
        btnIniciarSesion = findViewById(R.id.btnIniciarSesion)
        progressLogin = findViewById(R.id.progressLogin)
    }

    /**
     * Establece los escuchadores de eventos para la interacción del usuario.
     */
    private fun setupListeners() {
        btnIniciarSesion.setOnClickListener {
            iniciarSesion()
        }

        findViewById<TextView>(R.id.tvIrARegistro).setOnClickListener {
            startActivity(Intent(this, RegistroActivity::class.java))
        }
    }

    /**
     * Valida el formulario de entrada e inicia la autenticación asíncrona no bloqueante con Corrutinas y Firebase.
     */
    private fun iniciarSesion() {
        val correo = etCorreo.text.toString().trim()
        val contrasena = etContrasena.text.toString()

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

        if (contrasena.isBlank()) {
            etContrasena.error = "Escribe tu contraseña."
            etContrasena.requestFocus()
            return
        }

        mostrarCarga(true)

        lifecycleScope.launch {
            try {
                auth.signInWithEmailAndPassword(correo, contrasena).await()
                abrirPantallaPrincipal()
            } catch (error: Exception) {
                mostrarCarga(false)
                Toast.makeText(
                    this@LoginActivity,
                    mensajeErrorLogin(error),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    /**
     * Conmuta la visibilidad del componente de carga y el estado del botón.
     */
    private fun mostrarCarga(cargando: Boolean) {
        progressLogin.visibility = if (cargando) View.VISIBLE else View.GONE
        btnIniciarSesion.isEnabled = !cargando
    }

    /**
     * Mapea las excepciones de Firebase Auth a mensajes amigables y localizados en español.
     */
    private fun mensajeErrorLogin(error: Exception): String {
        return when {
            error is FirebaseNetworkException ->
                "No hay conexión. Comprueba Internet e inténtalo de nuevo."

            error is FirebaseAuthException &&
                    error.errorCode == "ERROR_TOO_MANY_REQUESTS" ->
                "Se han realizado demasiados intentos. Prueba más tarde."

            error is FirebaseAuthException ->
                "Correo o contraseña incorrectos."

            else ->
                "No se pudo iniciar sesión. Inténtalo de nuevo."
        }
    }

    /**
     * Redirige a [MainActivity] limpiando la pila de actividades anteriores.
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
