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
import com.example.zonajuegos.ui.MainActivity
import com.example.zonajuegos.util.CardStyler

/**
 * Fragmento de Inicio (Home) con las tarjetas principales del lanzador de videojuegos.
 * Reutiliza un único recurso gráfico base y aplica estilos dinámicos con [CardStyler].
 */
class HomeFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Aplicar colores y bordes dinámicos reutilizando una única forma geométrica base
        CardStyler.applyStyle(view.findViewById(R.id.btnMenuColeccion), "#172A24", "#34D399")
        CardStyler.applyStyle(view.findViewById(R.id.btnMenuCatalogo), "#142836", "#38BDF8")
        CardStyler.applyStyle(view.findViewById(R.id.btnMenuComunidad), "#2D2416", "#F59E0B")
        CardStyler.applyStyle(view.findViewById(R.id.btnMenuRecomendacion), "#241C34", "#A78BFA")
        CardStyler.applyStyle(view.findViewById(R.id.btnMenuAgregar), "#1E203C", "#818CF8")

        view.findViewById<ImageButton>(R.id.btnTopPerfil)?.setOnClickListener {
            (activity as? MainActivity)?.cargarFragmento(PerfilFragment())
        }

        view.findViewById<ImageButton>(R.id.btnTopAcercaDe)?.setOnClickListener {
            mostrarDialogoAcercaDe()
        }

        view.findViewById<Button>(R.id.btnMenuAgregar)?.setOnClickListener {
            (activity as? MainActivity)?.navegarA(AgregarJuegoFragment(), R.id.navAdd)
        }

        view.findViewById<Button>(R.id.btnMenuColeccion)?.setOnClickListener {
            (activity as? MainActivity)?.navegarA(ColeccionFragment(), R.id.navLibrary)
        }

        view.findViewById<Button>(R.id.btnMenuCatalogo)?.setOnClickListener {
            (activity as? MainActivity)?.navegarA(CatalogoFragment(), R.id.navCatalog)
        }

        view.findViewById<Button>(R.id.btnMenuComunidad)?.setOnClickListener {
            (activity as? MainActivity)?.navegarA(ComunidadFragment(), R.id.navCommunity)
        }

        view.findViewById<Button>(R.id.btnMenuRecomendacion)?.setOnClickListener {
            (activity as? MainActivity)?.navegarA(RecomendacionFragment(), R.id.navLocation)
        }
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
