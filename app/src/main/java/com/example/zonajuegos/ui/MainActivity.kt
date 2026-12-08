package com.example.zonajuegos.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.zonajuegos.R
import com.google.firebase.auth.FirebaseAuth

/**
 * Pantalla de Menú Principal (Dashboard Hub) de ZonaJuegos.
 * Actúa como punto de navegación centralizado hacia el perfil de usuario,
 * el formulario de alta de juegos, la biblioteca personal, el catálogo online,
 * las recomendaciones geolocalizadas y la información de la aplicación.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val usuario = FirebaseAuth.getInstance().currentUser
        if (usuario == null) {
            volverAlLogin()
            return
        }

        setContentView(R.layout.activity_main)
        configurarMenu()
    }

    /**
     * Vincula los botones del menú principal y los iconos superiores con sus respectivas actividades y diálogos.
     */
    private fun configurarMenu() {
        // Icono superior
        findViewById<ImageButton>(R.id.btnTopAcercaDe).setOnClickListener {
            mostrarDialogoAcercaDe()
        }

        // Tarjetas centrales
        findViewById<Button>(R.id.btnMenuAgregar).setOnClickListener {
            startActivity(Intent(this, AgregarJuegoActivity::class.java))
        }

        findViewById<Button>(R.id.btnMenuColeccion).setOnClickListener {
            startActivity(Intent(this, ColeccionActivity::class.java))
        }

        findViewById<Button>(R.id.btnMenuCatalogo).setOnClickListener {
            startActivity(Intent(this, CatalogoActivity::class.java))
        }

        findViewById<Button>(R.id.btnMenuRecomendacion).setOnClickListener {
            startActivity(Intent(this, RecomendacionActivity::class.java))
        }

        // Barra de navegación inferior
        findViewById<View>(R.id.navHome).setOnClickListener { /* Ya en inicio */ }
        findViewById<View>(R.id.navAdd).setOnClickListener {
            startActivity(Intent(this, AgregarJuegoActivity::class.java))
        }
        findViewById<View>(R.id.navLibrary).setOnClickListener {
            startActivity(Intent(this, ColeccionActivity::class.java))
        }
        findViewById<View>(R.id.navCatalog).setOnClickListener {
            startActivity(Intent(this, CatalogoActivity::class.java))
        }
        findViewById<View>(R.id.navProfile).setOnClickListener {
            startActivity(Intent(this, PerfilActivity::class.java))
        }
    }

    /**
     * Muestra un diálogo modal informativo con la descripción de la app y la atribución a FreeToGame.
     */
    private fun mostrarDialogoAcercaDe() {
        AlertDialog.Builder(this)
            .setTitle("Acerca de ZonaJuegos")
            .setMessage("Aplicación de gestión de catálogo y biblioteca personal de videojuegos.\n\nAtribución de datos: FreeToGame API (freetogame.com)")
            .setPositiveButton("Ver API FreeToGame") { _, _ ->
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.freetogame.com/api-doc")))
                } catch (_: Exception) {
                    Toast.makeText(this, "No se pudo abrir el enlace de la API.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cerrar", null)
            .show()
    }

    /**
     * Redirige al flujo de inicio de sesión si la sesión ha expirado o no es válida.
     */
    private fun volverAlLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
