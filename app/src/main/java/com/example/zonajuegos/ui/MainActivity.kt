package com.example.zonajuegos.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.zonajuegos.R
import com.example.zonajuegos.data.repository.AppDependencies
import com.example.zonajuegos.ui.fragment.AgregarJuegoFragment
import com.example.zonajuegos.ui.fragment.CatalogoFragment
import com.example.zonajuegos.ui.fragment.ColeccionFragment
import com.example.zonajuegos.ui.fragment.ComunidadFragment
import com.example.zonajuegos.ui.fragment.HomeFragment
import com.example.zonajuegos.ui.fragment.PerfilFragment
import com.example.zonajuegos.ui.fragment.RecomendacionFragment

class MainActivity : AppCompatActivity() {

    private lateinit var authViewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        authViewModel = ViewModelProvider(
            this,
            AuthViewModel.Factory(AppDependencies.auth())
        )[AuthViewModel::class.java]

        if (!authViewModel.haySesion) {
            volverAlLogin()
            return
        }

        setContentView(R.layout.activity_main)

        if (savedInstanceState == null) {
            cargarFragmento(HomeFragment())
        }

        configurarMenu()
    }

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
            cargarFragmento(ComunidadFragment())
        }
    }

    fun navegarA(fragment: Fragment, navItemId: Int) {
        val vistaNav = findViewById<View>(navItemId)
        marcarNavActivo(vistaNav)
        cargarFragmento(fragment)
    }

    fun cargarFragmento(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.navHostContainer, fragment)
            .commit()
    }

    private fun marcarNavActivo(vistaActiva: View?) {
        val activeColor = Color.parseColor("#6366F1")
        val inactiveColor = Color.parseColor("#94A3B8")

        listOf(
            R.id.navHome,
            R.id.navAdd,
            R.id.navLibrary,
            R.id.navCatalog,
            R.id.navLocation,
            R.id.navCommunity
        ).forEach { id ->

            val boton = findViewById<View>(id) as? ImageButton

            boton?.setColorFilter(
                if (id == vistaActiva?.id) activeColor
                else inactiveColor
            )
        }
    }

    private fun volverAlLogin() {
        val intent = Intent(
            this,
            LoginActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }
}