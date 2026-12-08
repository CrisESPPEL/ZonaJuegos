package com.example.zonajuegos.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.zonajuegos.R
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.util.NavigationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Pantalla de Perfil de Usuario y Ajustes de Cuenta.
 * Muestra la información personal obtenida de Firebase Auth y Firestore,
 * estadísticas resumidas de la biblioteca personal, ajustes de usuario y gestión de cuenta
 * (cambiar de cuenta, cerrar sesión y borrado permanente).
 */
class PerfilActivity : AppCompatActivity() {

    private lateinit var bibliotecaViewModel: BibliotecaViewModel
    private lateinit var tvAvatar: TextView
    private lateinit var tvNombre: TextView
    private lateinit var tvCorreo: TextView
    private lateinit var tvTotalJuegos: TextView
    private lateinit var tvCompletados: TextView
    private lateinit var switchNotificaciones: Switch
    private lateinit var switchVibracion: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perfil)

        initViewModel()
        initViews()
        cargarDatosUsuario()
        cargarEstadisticas()
        NavigationHelper.setupBottomNav(this)
    }

    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    private fun initViews() {
        tvAvatar = findViewById(R.id.tvAvatarPerfil)
        tvNombre = findViewById(R.id.tvNombrePerfil)
        tvCorreo = findViewById(R.id.tvCorreoPerfil)
        tvTotalJuegos = findViewById(R.id.tvPerfilTotalJuegos)
        tvCompletados = findViewById(R.id.tvPerfilCompletados)
        switchNotificaciones = findViewById(R.id.switchNotificaciones)
        switchVibracion = findViewById(R.id.switchVibracion)

        // Cargar preferencias guardadas en SharedPreferences
        val prefs = getSharedPreferences("ajustes_usuario", MODE_PRIVATE)
        switchNotificaciones.isChecked = prefs.getBoolean("notificaciones", true)
        switchVibracion.isChecked = prefs.getBoolean("vibracion", true)

        switchNotificaciones.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("notificaciones", isChecked).apply()
            Toast.makeText(this, if (isChecked) "Notificaciones activadas" else "Notificaciones desactivadas", Toast.LENGTH_SHORT).show()
        }

        switchVibracion.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("vibracion", isChecked).apply()
            Toast.makeText(this, if (isChecked) "Vibración activada" else "Vibración desactivada", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnVolverPerfil).setOnClickListener { finish() }

        findViewById<Button>(R.id.btnCambiarCuentaPerfil).setOnClickListener {
            confirmarCambiarCuenta()
        }

        findViewById<Button>(R.id.btnCerrarSesionPerfil).setOnClickListener {
            confirmarCierreSesion()
        }

        findViewById<Button>(R.id.btnBorrarCuentaPerfil).setOnClickListener {
            confirmarBorrarCuenta()
        }
    }

    private fun cargarDatosUsuario() {
        val usuario = FirebaseAuth.getInstance().currentUser
        if (usuario == null) {
            volverAlLogin()
            return
        }

        val correo = usuario.email ?: "usuario@zonajuegos.com"
        tvCorreo.text = correo
        val inicial = correo.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
        tvAvatar.text = inicial
        tvNombre.text = correo.substringBefore("@")

        FirebaseFirestore.getInstance()
            .collection("usuarios")
            .document(usuario.uid)
            .get()
            .addOnSuccessListener { documento ->
                if (documento.exists()) {
                    val nombre = documento.getString("nombre")
                        ?.takeIf { it.isNotBlank() }
                        ?: correo.substringBefore("@")
                    tvNombre.text = nombre
                    tvAvatar.text = nombre.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
                }
            }
    }

    private fun cargarEstadisticas() {
        lifecycleScope.launch {
            try {
                val listaJuegos = bibliotecaViewModel.juegos.first()
                val total = listaJuegos.size
                val completados = listaJuegos.count { it.estado == "Completado" || it.estado == "Todos los logros conseguidos" }
                tvTotalJuegos.text = total.toString()
                tvCompletados.text = completados.toString()
            } catch (_: Exception) {
                tvTotalJuegos.text = "0"
                tvCompletados.text = "0"
            }
        }
    }

    private fun confirmarCambiarCuenta() {
        AlertDialog.Builder(this)
            .setTitle("Cambiar de cuenta")
            .setMessage("¿Deseas cerrar la sesión actual para iniciar sesión con otra cuenta?")
            .setPositiveButton("Sí, cambiar") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                volverAlLogin()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmarCierreSesion() {
        AlertDialog.Builder(this)
            .setTitle("Cerrar sesión")
            .setMessage("¿Estás seguro de que deseas cerrar sesión de tu cuenta?")
            .setPositiveButton("Sí, salir") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                volverAlLogin()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmarBorrarCuenta() {
        AlertDialog.Builder(this)
            .setTitle("Borrar cuenta permanentemente")
            .setMessage("Esta acción eliminará tu perfil de Firestore y tu cuenta de usuario de forma irreversible. ¿Estás completamente seguro?")
            .setPositiveButton("Sí, borrar cuenta") { _, _ ->
                borrarCuentaDefinitiva()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun borrarCuentaDefinitiva() {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return
        val uid = usuario.uid

        // Borrar perfil en Firestore
        FirebaseFirestore.getInstance().collection("usuarios").document(uid).delete()
            .addOnSuccessListener {
                // Borrar usuario en Auth
                usuario.delete().addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(this, "Cuenta eliminada correctamente.", Toast.LENGTH_LONG).show()
                        volverAlLogin()
                    } else {
                        Toast.makeText(this, "No se pudo eliminar la cuenta. Es posible que debas iniciar sesión de nuevo por seguridad.", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al eliminar el perfil en Firestore.", Toast.LENGTH_LONG).show()
            }
    }

    private fun volverAlLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
