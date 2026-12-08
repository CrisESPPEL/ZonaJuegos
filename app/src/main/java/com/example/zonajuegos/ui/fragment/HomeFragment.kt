package com.example.zonajuegos.ui.fragment

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.zonajuegos.R
import com.example.zonajuegos.ui.AgregarJuegoActivity
import com.example.zonajuegos.ui.CatalogoActivity
import com.example.zonajuegos.ui.ColeccionActivity
import com.example.zonajuegos.ui.RecomendacionActivity

/**
 * Fragmento de Inicio (Home) con las tarjetas principales del lanzador de videojuegos.
 */
class HomeFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        view.findViewById<ImageButton>(R.id.btnTopAcercaDe)?.setOnClickListener {
            mostrarDialogoAcercaDe()
        }

        view.findViewById<Button>(R.id.btnMenuAgregar)?.setOnClickListener {
            startActivity(Intent(requireContext(), AgregarJuegoActivity::class.java))
        }

        view.findViewById<Button>(R.id.btnMenuColeccion)?.setOnClickListener {
            startActivity(Intent(requireContext(), ColeccionActivity::class.java))
        }

        view.findViewById<Button>(R.id.btnMenuCatalogo)?.setOnClickListener {
            startActivity(Intent(requireContext(), CatalogoActivity::class.java))
        }

        view.findViewById<Button>(R.id.btnMenuRecomendacion)?.setOnClickListener {
            startActivity(Intent(requireContext(), RecomendacionActivity::class.java))
        }

        return view
    }

    private fun mostrarDialogoAcercaDe() {
        AlertDialog.Builder(requireContext())
            .setTitle("Acerca de ZonaJuegos")
            .setMessage("Aplicación de gestión de catálogo y biblioteca personal de videojuegos.\n\nAtribución de datos: FreeToGame API (freetogame.com)")
            .setPositiveButton("Ver API FreeToGame") { _, _ ->
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.freetogame.com/api-doc")))
                } catch (_: Exception) {
                    Toast.makeText(requireContext(), "No se pudo abrir el enlace de la API.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cerrar", null)
            .show()
    }
}
