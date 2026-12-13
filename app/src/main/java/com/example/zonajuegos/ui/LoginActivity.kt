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

class LoginActivity : AppCompatActivity() {

    private lateinit var authViewModel: AuthViewModel

    private lateinit var etCorreo: EditText
    private lateinit var etContrasena: EditText
    private lateinit var btnIniciarSesion: Button
    private lateinit var progressLogin: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        authViewModel = ViewModelProvider(
            this,
            AuthViewModel.Factory(AppDependencies.auth())
        )[AuthViewModel::class.java]

        if (authViewModel.haySesion) {
            abrirPantallaPrincipal()
            return
        }

        setContentView(R.layout.activity_login)

        initViews()
        setupListeners()
        observarEstado()
    }

    private fun initViews() {
        etCorreo = findViewById(R.id.etCorreoLogin)
        etContrasena = findViewById(R.id.etContrasenaLogin)
        btnIniciarSesion = findViewById(R.id.btnIniciarSesion)
        progressLogin = findViewById(R.id.progressLogin)
    }

    private fun setupListeners() {
        btnIniciarSesion.setOnClickListener {
            iniciarSesion()
        }

        findViewById<TextView>(R.id.tvIrARegistro)
            .setOnClickListener {
                startActivity(
                    Intent(this, RegistroActivity::class.java)
                )
            }
    }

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

        authViewModel.iniciarSesion(correo, contrasena)
    }

    private fun observarEstado() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                authViewModel.estado.collect { estado ->

                    progressLogin.visibility =
                        if (estado.cargando) View.VISIBLE
                        else View.GONE

                    btnIniciarSesion.isEnabled = !estado.cargando
                    etCorreo.isEnabled = !estado.cargando
                    etContrasena.isEnabled = !estado.cargando

                    if (estado.completado) {
                        abrirPantallaPrincipal()
                    }

                    estado.error?.let {
                        Toast.makeText(
                            this@LoginActivity,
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