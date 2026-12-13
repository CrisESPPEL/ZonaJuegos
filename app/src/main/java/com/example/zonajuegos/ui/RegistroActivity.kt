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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.zonajuegos.R
import com.example.zonajuegos.data.repository.AppDependencies
import kotlinx.coroutines.launch

class RegistroActivity : AppCompatActivity() {

    private lateinit var authViewModel: AuthViewModel

    private lateinit var etNombre: EditText
    private lateinit var etCorreo: EditText
    private lateinit var etContrasena: EditText
    private lateinit var etRepetirContrasena: EditText
    private lateinit var btnCrearCuenta: Button
    private lateinit var progressRegistro: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registro)

        authViewModel = ViewModelProvider(
            this,
            AuthViewModel.Factory(AppDependencies.auth())
        )[AuthViewModel::class.java]

        initViews()
        setupListeners()
        observarEstado()
    }

    private fun initViews() {
        etNombre = findViewById(R.id.etNombreRegistro)
        etCorreo = findViewById(R.id.etCorreoRegistro)
        etContrasena = findViewById(R.id.etContrasenaRegistro)
        etRepetirContrasena =
            findViewById(R.id.etRepetirContrasenaRegistro)

        btnCrearCuenta = findViewById(R.id.btnCrearCuenta)
        progressRegistro = findViewById(R.id.progressRegistro)
    }

    private fun setupListeners() {
        btnCrearCuenta.setOnClickListener {
            crearCuenta()
        }

        findViewById<TextView>(R.id.tvVolverALogin)
            .setOnClickListener {
                finish()
            }
    }

    private fun crearCuenta() {
        val nombre = etNombre.text.toString().trim()
        val correo = etCorreo.text.toString().trim()
        val contrasena = etContrasena.text.toString()
        val repetir = etRepetirContrasena.text.toString()

        if (nombre.length !in 2..30) {
            etNombre.error = "El nombre debe tener entre 2 y 30 caracteres."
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
            etContrasena.error =
                "La contraseña debe tener al menos 6 caracteres."
            etContrasena.requestFocus()
            return
        }

        if (repetir.isBlank()) {
            etRepetirContrasena.error = "Repite la contraseña."
            etRepetirContrasena.requestFocus()
            return
        }

        if (contrasena != repetir) {
            etRepetirContrasena.error =
                "Las contraseñas no coinciden."
            etRepetirContrasena.requestFocus()
            return
        }

        authViewModel.registrar(
            nombre = nombre,
            correo = correo,
            contrasena = contrasena
        )
    }

    private fun observarEstado() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                authViewModel.estado.collect { estado ->

                    progressRegistro.visibility =
                        if (estado.cargando) View.VISIBLE
                        else View.GONE

                    btnCrearCuenta.isEnabled = !estado.cargando

                    val habilitarCampos = !estado.cargando

                    etNombre.isEnabled = habilitarCampos
                    etCorreo.isEnabled = habilitarCampos
                    etContrasena.isEnabled = habilitarCampos
                    etRepetirContrasena.isEnabled = habilitarCampos

                    if (estado.completado) {
                        abrirPantallaPrincipal()
                    }

                    estado.error?.let {
                        Toast.makeText(
                            this@RegistroActivity,
                            it,
                            Toast.LENGTH_LONG
                        ).show()

                        authViewModel.limpiarEstado()
                    }
                }
            }
        }
    }

    private fun abrirPantallaPrincipal() {
        val intent = Intent(
            this,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }
}