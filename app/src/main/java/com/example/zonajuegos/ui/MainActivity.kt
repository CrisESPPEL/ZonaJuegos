package com.example.zonajuegos.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.zonajuegos.R
import com.example.zonajuegos.ui.fragment.AgregarJuegoFragment
import com.example.zonajuegos.ui.fragment.CatalogoFragment
import com.example.zonajuegos.ui.fragment.ColeccionFragment
import com.example.zonajuegos.ui.fragment.HomeFragment
import com.example.zonajuegos.ui.fragment.PerfilFragment
import com.example.zonajuegos.ui.fragment.RecomendacionFragment
import com.google.firebase.auth.FirebaseAuth

/**
 * Pantalla de Menú Principal (Dashboard Hub) de ZonaJuegos.
 * Actúa como contenedor Single-Activity con barra inferior permanente e inmóvil.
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

        if (savedInstanceState == null) {
            cargarFragmento(HomeFragment())
        }

        configurarMenu()
    }

    /**
     * Vincula los botones de la barra de navegación inferior permanente para intercambiar fragmentos de forma segura.
     */
    private fun configurarMenu() {
        val navHome = findViewById<View>(R.id.navHome)
        val navAdd = findViewById<View>(R.id.navAdd)
        val navLibrary = findViewById<View>(R.id.navLibrary)
        val navCatalog = findViewById<View>(R.id.navCatalog)
        val navLocation = findViewById<View>(R.id.navLocation)
        val navCommunity = findViewById<View>(R.id.navCommunity)

        navHome?.setOnClickListener {
            marcarNavActivo(navHome)
            cargarFragmento(HomeFragment())
        }

        navAdd?.setOnClickListener {
            marcarNavActivo(navAdd)
            cargarFragmento(AgregarJuegoFragment())
        }

        navLibrary?.setOnClickListener {
            marcarNavActivo(navLibrary)
            cargarFragmento(ColeccionFragment())
        }

        navCatalog?.setOnClickListener {
            marcarNavActivo(navCatalog)
            cargarFragmento(CatalogoFragment())
        }

        navLocation?.setOnClickListener {
            marcarNavActivo(navLocation)
            cargarFragmento(RecomendacionFragment())
        }

        navCommunity?.setOnClickListener {
            marcarNavActivo(navCommunity)
            Toast.makeText(this, "💬 Comunidad y Chats en tiempo real (Próximamente)", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Navega a un fragmento específico desde tarjetas o eventos externos de la UI,
     * actualizando el estado del icono correspondiente en la barra de navegación inferior.
     */
    fun navegarA(fragment: Fragment, navItemId: Int) {
        val vistaNav = findViewById<View>(navItemId)
        marcarNavActivo(vistaNav)
        cargarFragmento(fragment)
    }

    /**
     * Carga de forma fluida un fragmento dentro del contenedor principal.
     */
    fun cargarFragmento(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.navHostContainer, fragment)
            .commit()
    }

    /**
     * Resalta el icono activo en la barra inferior permanente.
     */
    private fun marcarNavActivo(vistaActiva: View?) {
        val activeColor = Color.parseColor("#6366F1")
        val inactiveColor = Color.parseColor("#94A3B8")

        listOf(R.id.navHome, R.id.navAdd, R.id.navLibrary, R.id.navCatalog, R.id.navLocation, R.id.navCommunity).forEach { id ->
            val btn = findViewById<View>(id) as? ImageButton
            btn?.setColorFilter(if (id == vistaActiva?.id) activeColor else inactiveColor)
        }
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
