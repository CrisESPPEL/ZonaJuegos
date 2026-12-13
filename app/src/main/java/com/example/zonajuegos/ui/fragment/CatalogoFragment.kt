package com.example.zonajuegos.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.repository.CatalogoDependencies
import com.example.zonajuegos.ui.CatalogoViewModel
import com.example.zonajuegos.ui.DetalleCatalogoActivity
import com.example.zonajuegos.ui.adapter.CatalogoAdapter
import kotlinx.coroutines.launch

/**
 * Fragmento que permite explorar y buscar en el catálogo online de juegos free-to-play.
 */
class CatalogoFragment : Fragment() {

    private lateinit var viewModel: CatalogoViewModel
    private lateinit var adaptador: CatalogoAdapter
    private lateinit var progreso: ProgressBar
    private lateinit var mensaje: TextView

    private var plataformaSeleccionada = ""
    private var categoriaSeleccionada = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.activity_catalogo, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViewModel()
        initViews(view)
        observeData()
    }

    private fun initViewModel() {
        val repository = CatalogoDependencies.repository(requireContext().applicationContext)
        viewModel = ViewModelProvider(this, CatalogoViewModel.Factory(repository))[CatalogoViewModel::class.java]
    }

    private fun initViews(view: View) {
        view.findViewById<Button>(R.id.btnVolverCatalogo)?.visibility = View.GONE
        progreso = view.findViewById(R.id.pbCatalogo)
        mensaje = view.findViewById(R.id.tvEstadoCatalogo)

        val spinner = view.findViewById<Spinner>(R.id.spPlataformaCatalogo)
        val campoCategoria = view.findViewById<EditText>(R.id.etCategoriaCatalogo)
        val botonBuscar = view.findViewById<Button>(R.id.btnBuscarCatalogo)
        val recycler = view.findViewById<RecyclerView>(R.id.rvCatalogo)

        val plataformas = listOf("Todas las plataformas", "PC (Windows)", "Navegador Web")
        val adapterSpinner = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, plataformas)
        spinner.adapter = adapterSpinner

        adaptador = CatalogoAdapter { juego ->
            startActivity(
                Intent(requireContext(), DetalleCatalogoActivity::class.java)
                    .putExtra(DetalleCatalogoActivity.EXTRA_JUEGO_ID, juego.id)
            )
        }
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adaptador

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                plataformaSeleccionada = when (position) {
                    1 -> "pc"
                    2 -> "browser"
                    else -> ""
                }
                viewModel.buscar(plataformaSeleccionada, categoriaSeleccionada)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        botonBuscar.setOnClickListener {
            categoriaSeleccionada = campoCategoria.text.toString().trim()
            viewModel.buscar(plataformaSeleccionada, categoriaSeleccionada)
        }
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.catalogo.collect { estado ->
                    progreso.visibility = if (estado.cargando) View.VISIBLE else View.GONE
                    adaptador.submitList(estado.juegos)

                    if (estado.error != null) {
                        mensaje.text = "${estado.error}\n👉 Pulsa aquí para reintentar."
                        mensaje.setOnClickListener { viewModel.reintentar() }
                    } else {
                        mensaje.text = if (estado.cargando) {
                            "Conectando con FreeToGame…"
                        } else {
                            "${estado.juegos.size} juegos encontrados"
                        }
                        mensaje.setOnClickListener(null)
                    }
                }
            }
        }
    }
}
