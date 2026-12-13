package com.example.zonajuegos.ui.fragment

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Publicacion
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.repository.AppDependencies
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.ui.BibliotecaViewModel
import com.example.zonajuegos.ui.ComentariosActivity
import com.example.zonajuegos.ui.PerfilOtroUsuarioActivity
import com.example.zonajuegos.ui.SocialViewModel
import com.example.zonajuegos.ui.MainActivity
import com.example.zonajuegos.ui.adapter.PublicacionAdapter
import com.example.zonajuegos.util.ImageLoader
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ComunidadFragment : Fragment() {

    private lateinit var socialViewModel: SocialViewModel
    private lateinit var bibliotecaViewModel: BibliotecaViewModel

    private lateinit var adaptador: PublicacionAdapter
    private lateinit var rvFeed: RecyclerView
    private lateinit var tvVacio: TextView

    private var bibliotecaJuegos: List<Videojuego> = emptyList()
    private var imagenUriSeleccionada: Uri? = null
    private var ivPreviewDialog: ImageView? = null

    private val elegirImagenPost =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->

            if (uri != null) {
                try {
                    requireContext().contentResolver
                        .takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                } catch (_: SecurityException) {
                    // La imagen puede seguir utilizándose durante esta sesión.
                }

                imagenUriSeleccionada = uri
                ivPreviewDialog?.visibility = View.VISIBLE
                ivPreviewDialog?.let {
                    ImageLoader.load(it, uri.toString())
                }

                Toast.makeText(
                    requireContext(),
                    "Imagen adjuntada correctamente",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_comunidad,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViewModels()
        initViews(view)
        setupRecyclerView()
        observarEstadoFeed()
        socialViewModel.observarFeed()
        cargarBibliotecaLocal()
    }

    private fun initViewModels() {
        socialViewModel = ViewModelProvider(
            this,
            SocialViewModel.Factory(
                AppDependencies.social(
                    requireContext().applicationContext
                )
            )
        )[SocialViewModel::class.java]

        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(
                BibliotecaDependencies.repository(
                    requireContext().applicationContext
                )
            )
        )[BibliotecaViewModel::class.java]
    }

    private fun initViews(view: View) {
        rvFeed = view.findViewById(R.id.rvFeed)
        tvVacio = view.findViewById(R.id.tvFeedVacio)

        view.findViewById<Button>(R.id.btnCrearPost)
            .setOnClickListener {
                mostrarDialogoCrearPublicacion()
            }

        view.findViewById<Button>(R.id.btnVerUsuarios)
            .setOnClickListener {
                (activity as? MainActivity)
                    ?.cargarFragmento(UsuariosFragment())
            }

        view.findViewById<Button>(R.id.btnVerConversaciones)
            .setOnClickListener {
                (activity as? MainActivity)
                    ?.cargarFragmento(ConversacionesFragment())
            }
    }

    private fun setupRecyclerView() {
        adaptador = PublicacionAdapter(
            currentUid = socialViewModel.uidActual,

            onBorrarClick = { post ->
                confirmarBorrarPost(post)
            },

            onAuthorClick = { uid ->
                val intent = Intent(
                    requireContext(),
                    PerfilOtroUsuarioActivity::class.java
                )
                intent.putExtra("usuario_uid", uid)
                startActivity(intent)
            },

            onLikeClick = { post ->
                socialViewModel.cambiarLike(post.id)
            },

            onComentariosClick = { post ->
                val intent = Intent(
                    requireContext(),
                    ComentariosActivity::class.java
                )
                intent.putExtra(
                    ComentariosActivity.EXTRA_POST_ID,
                    post.id
                )
                startActivity(intent)
            }
        )

        rvFeed.layoutManager = LinearLayoutManager(requireContext())
        rvFeed.adapter = adaptador
    }

    private fun observarEstadoFeed() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                socialViewModel.feed.collect { estado ->

                    adaptador.submitList(estado.publicaciones)

                    tvVacio.visibility =
                        if (!estado.cargando &&
                            estado.error == null &&
                            estado.publicaciones.isEmpty()
                        ) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }

                    estado.error?.let { error ->
                        Toast.makeText(
                            requireContext(),
                            error,
                            Toast.LENGTH_SHORT
                        ).show()

                        socialViewModel.limpiarErrorFeed()
                    }

                    estado.mensaje?.let { mensaje ->
                        Toast.makeText(
                            requireContext(),
                            mensaje,
                            Toast.LENGTH_SHORT
                        ).show()

                        socialViewModel.limpiarMensajeFeed()
                    }
                }
            }
        }
    }

    private fun cargarBibliotecaLocal() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                bibliotecaJuegos = bibliotecaViewModel.juegos.first()
            } catch (_: Exception) {
                bibliotecaJuegos = emptyList()
            }
        }
    }

    private fun mostrarDialogoCrearPublicacion() {
        val contexto = requireContext()
        val dialogView = LayoutInflater.from(contexto)
            .inflate(R.layout.dialogo_crear_publicacion, null)

        val etTexto = dialogView.findViewById<EditText>(
            R.id.etTextoCrearPost
        )

        val etJuego = dialogView.findViewById<AutoCompleteTextView>(
            R.id.etJuegoVincular
        )

        val btnFoto = dialogView.findViewById<Button>(
            R.id.btnAdjuntarFotoPost
        )

        ivPreviewDialog = dialogView.findViewById(
            R.id.ivPreviewPost
        )

        imagenUriSeleccionada = null

        val nombresJuegos = bibliotecaJuegos.map { it.titulo }

        val adapterJuegos = ArrayAdapter(
            contexto,
            android.R.layout.simple_dropdown_item_1line,
            nombresJuegos
        )

        etJuego.setAdapter(adapterJuegos)
        etJuego.threshold = 1

        etJuego.setOnItemClickListener { _, _, position, _ ->
            val seleccionado = adapterJuegos.getItem(position)

            val juego = bibliotecaJuegos.find {
                it.titulo.equals(seleccionado, ignoreCase = true)
            }

            val portada = juego?.imagenUri ?: juego?.imagenUrl

            if (!portada.isNullOrBlank()) {
                imagenUriSeleccionada = Uri.parse(portada)
                ivPreviewDialog?.visibility = View.VISIBLE

                ivPreviewDialog?.let {
                    ImageLoader.load(it, portada)
                }
            }
        }

        btnFoto.setOnClickListener {
            elegirImagenPost.launch(arrayOf("image/*"))
        }

        val dialog = android.app.AlertDialog.Builder(contexto)
            .setTitle("Crear publicación")
            .setView(dialogView)
            .setPositiveButton("Publicar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(
                android.app.AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener {

                val texto = etTexto.text.toString().trim()
                val juegoEscrito = etJuego.text.toString().trim()

                if (texto.isBlank()) {
                    etTexto.error = "Escribe algo antes de publicar."
                    return@setOnClickListener
                }

                if (texto.length > 1000) {
                    etTexto.error = "Máximo 1000 caracteres."
                    return@setOnClickListener
                }

                val juegoExistente = bibliotecaJuegos.find {
                    it.titulo.equals(juegoEscrito, ignoreCase = true)
                }

                val juegoFinal =
                    juegoExistente?.titulo ?: juegoEscrito.ifBlank { null }

                socialViewModel.crearPublicacion(
                    texto = texto,
                    juegoVinculado = juegoFinal,
                    imagenUri = imagenUriSeleccionada
                )

                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun confirmarBorrarPost(post: Publicacion) {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Borrar publicación")
            .setMessage(
                "¿Estás seguro de que deseas eliminar esta publicación?"
            )
            .setPositiveButton("Sí, borrar") { _, _ ->
                socialViewModel.borrarPublicacion(post.id)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun onDestroyView() {
        socialViewModel.detenerObservacionFeed()
        ivPreviewDialog = null
        super.onDestroyView()
    }
}