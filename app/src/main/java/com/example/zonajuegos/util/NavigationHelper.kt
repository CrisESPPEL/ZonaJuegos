package com.example.zonajuegos.util

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.ImageButton
import android.widget.Toast
import com.example.zonajuegos.R
import com.example.zonajuegos.ui.AgregarJuegoActivity
import com.example.zonajuegos.ui.CatalogoActivity
import com.example.zonajuegos.ui.ColeccionActivity
import com.example.zonajuegos.ui.MainActivity
import com.example.zonajuegos.ui.RecomendacionActivity

/**
 * Utilidad de navegación centralizada para gestionar la barra inferior persistente
 * en todas las pantallas principales de la aplicación con transiciones instantáneas sin parpadeo.
 */
object NavigationHelper {

    /**
     * Configura los clics, el resaltado activo y desactiva las animaciones de transición
     * para que la barra inferior actúe como un menú constante y fijo.
     */
    fun setupBottomNav(activity: Activity) {
        val navHome = activity.findViewById<View>(R.id.navHome)
        val navAdd = activity.findViewById<View>(R.id.navAdd)
        val navLibrary = activity.findViewById<View>(R.id.navLibrary)
        val navCatalog = activity.findViewById<View>(R.id.navCatalog)
        val navLocation = activity.findViewById<View>(R.id.navLocation)
        val navCommunity = activity.findViewById<View>(R.id.navCommunity)

        // Marcar con tinte activo según la Activity actual
        val activeTint = Color.parseColor("#6366F1")
        val inactiveTint = Color.parseColor("#94A3B8")

        (navHome as? ImageButton)?.setColorFilter(if (activity is MainActivity) activeTint else inactiveTint)
        (navAdd as? ImageButton)?.setColorFilter(if (activity is AgregarJuegoActivity) activeTint else inactiveTint)
        (navLibrary as? ImageButton)?.setColorFilter(if (activity is ColeccionActivity) activeTint else inactiveTint)
        (navCatalog as? ImageButton)?.setColorFilter(if (activity is CatalogoActivity) activeTint else inactiveTint)
        (navLocation as? ImageButton)?.setColorFilter(if (activity is RecomendacionActivity) activeTint else inactiveTint)

        navHome?.setOnClickListener {
            if (activity !is MainActivity) {
                val intent = Intent(activity, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                activity.startActivity(intent)
                activity.overridePendingTransition(0, 0)
                activity.finish()
            }
        }

        navAdd?.setOnClickListener {
            if (activity !is AgregarJuegoActivity) {
                activity.startActivity(Intent(activity, AgregarJuegoActivity::class.java))
                activity.overridePendingTransition(0, 0)
                if (activity !is MainActivity) activity.finish()
            }
        }

        navLibrary?.setOnClickListener {
            if (activity !is ColeccionActivity) {
                activity.startActivity(Intent(activity, ColeccionActivity::class.java))
                activity.overridePendingTransition(0, 0)
                if (activity !is MainActivity) activity.finish()
            }
        }

        navCatalog?.setOnClickListener {
            if (activity !is CatalogoActivity) {
                activity.startActivity(Intent(activity, CatalogoActivity::class.java))
                activity.overridePendingTransition(0, 0)
                if (activity !is MainActivity) activity.finish()
            }
        }

        navLocation?.setOnClickListener {
            if (activity !is RecomendacionActivity) {
                activity.startActivity(Intent(activity, RecomendacionActivity::class.java))
                activity.overridePendingTransition(0, 0)
                if (activity !is MainActivity) activity.finish()
            }
        }

        navCommunity?.setOnClickListener {
            Toast.makeText(activity, "💬 Comunidad y Chats en tiempo real (Próximamente)", Toast.LENGTH_SHORT).show()
        }
    }
}
