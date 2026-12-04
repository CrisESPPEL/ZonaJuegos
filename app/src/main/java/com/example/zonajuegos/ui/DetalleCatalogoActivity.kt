package com.example.zonajuegos.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.zonajuegos.R
import com.example.zonajuegos.data.repository.CatalogoDependencies
import com.example.zonajuegos.util.ImageLoader
import kotlinx.coroutines.launch

import androidx.core.net.toUri

/**
 * Pantalla que muestra el detalle completo de un juego del catálogo remoto FreeToGame.
 *
 * Permite visualizar metadatos extensos, abrir su sitio web oficial y añadir el juego a la colección.
 */
class DetalleCatalogoActivity : AppCompatActivity() {

    private lateinit var viewModel: CatalogoViewModel

    companion object {
        /** Clave para la transferencia del identificador del juego a través del Intent. */
        const val EXTRA_JUEGO_ID = "extra_juego_catalogo_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalle_catalogo)

        val id = intent.getIntExtra(EXTRA_JUEGO_ID, 0)
        if (id <= 0) {
            finish()
            return
        }

        initViewModel()
        setupListeners(id)
        observeState()

        viewModel.cargarDetalle(id)
    }

    /**
     * Inicializa la instancia del [CatalogoViewModel].
     */
    private fun initViewModel() {
        val repository = CatalogoDependencies.repository(applicationContext)
        viewModel = ViewModelProvider(this, CatalogoViewModel.Factory(repository))[CatalogoViewModel::class.java]
    }

    /**
     * Configura los escuchadores de los botones de la interfaz.
     */
    private fun setupListeners(id: Int) {
        findViewById<Button>(R.id.btnVolverDetalleCatalogo).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnAnadirBiblioteca).setOnClickListener {
            viewModel.anadirALaColeccion(id)
        }
    }

    /**
     * Suscribe la vista al estado expuesto por [CatalogoViewModel.detalle].
     */
    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.detalle.collect { estado -> mostrarEstado(estado) }
            }
        }
    }

    /**
     * Actualiza las vistas de la interfaz en función del estado [DetalleCatalogoUiState].
     */
    private fun mostrarEstado(estado: DetalleCatalogoUiState) {
        findViewById<ProgressBar>(R.id.pbDetalleCatalogo).visibility =
            if (estado.cargando) View.VISIBLE else View.GONE
        val aviso = findViewById<TextView>(R.id.tvAvisoDetalleCatalogo)
        aviso.text = when {
            estado.error != null -> estado.error
            estado.anadido -> "Añadido a tu colección."
            else -> ""
        }

        val juego = estado.juego ?: return
        findViewById<ImageView>(R.id.ivDetalleCatalogo).let { ImageLoader.load(it, juego.miniaturaUrl) }
        findViewById<TextView>(R.id.tvTituloDetalleCatalogo).text = juego.titulo
        findViewById<TextView>(R.id.tvGeneroDetalleCatalogo).text = getString(R.string.genero_formato, juego.genero.ifBlank { getString(R.string.sin_indicar) })
        findViewById<TextView>(R.id.tvPlataformaDetalleCatalogo).text = getString(R.string.plataforma_formato, juego.plataforma.ifBlank { getString(R.string.sin_indicar) })
        findViewById<TextView>(R.id.tvDescripcionDetalleCatalogo).text =
            juego.descripcion.ifBlank { juego.resumen.ifBlank { "FreeToGame no ofrece una descripción para este juego." } }
        findViewById<TextView>(R.id.tvDesarrolladorDetalleCatalogo).text = getString(R.string.desarrollador_formato, juego.desarrollador.ifBlank { getString(R.string.sin_indicar) })
        findViewById<TextView>(R.id.tvLanzamientoDetalleCatalogo).text = getString(R.string.lanzamiento_formato, juego.fechaLanzamiento.ifBlank { getString(R.string.sin_indicar) })

        findViewById<Button>(R.id.btnFichaFreeToGame).setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, juego.urlJuego.toUri()))
            } catch (_: Exception) {
                Toast.makeText(this, "No se pudo abrir la página del juego.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

