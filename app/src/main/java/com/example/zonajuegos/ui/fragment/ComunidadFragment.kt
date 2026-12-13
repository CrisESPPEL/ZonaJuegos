package com.example.zonajuegos.ui.fragment

import android.app.AlertDialog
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
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Publicacion
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.ui.BibliotecaViewModel
import com.example.zonajuegos.ui.MainActivity
import com.example.zonajuegos.ui.PerfilOtroUsuarioActivity
import com.example.zonajuegos.ui.adapter.PublicacionAdapter
import com.example.zonajuegos.util.CloudinaryHelper
import com.example.zonajuegos.util.ImageLoader
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Fragmento de la Comunidad que muestra el Feed de publicaciones en tiempo real (R4, R5, R6)
 * con integración de Cloudinary (R7), vinculación de juegos de Room (R10) y Me gusta (R17).
 */
class ComunidadFragment : Fragment() {

    private lateinit var adaptador: PublicacionAdapter
    private lateinit var rvFeed: RecyclerView
    private lateinit var tvVacio: TextView
    private lateinit var bibliotecaViewModel: BibliotecaViewModel
    private var listenerPosts: ListenerRegistration? = null

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var bibliotecaJuegos: List<Videojuego> = emptyList()

    private var imagenUriSeleccionada: Uri? = null
    private var ivPreviewDialog: ImageView? = null

    private val elegirImagenPost = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                requireContext().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {}
            imagenUriSeleccionada = uri
            ivPreviewDialog?.visibility = View.VISIBLE
            ivPreviewDialog?.let { ImageLoader.load(it, uri.toString()) }
            Toast.makeText(requireContext(), "Imagen adjuntada correctamente", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_comunidad, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViewModel()
        initViews(view)
        setupRecyclerView()
        observarFeedEnTiempoReal()
        cargarBibliotecaLocal()
    }

    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(requireContext().applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    private fun initViews(view: View) {
        rvFeed = view.findViewById(R.id.rvFeed)
        tvVacio = view.findViewById(R.id.tvFeedVacio)

        view.findViewById<Button>(R.id.btnCrearPost).setOnClickListener {
            mostrarDialogoCrearPublicacionAvanzado()
        }

        view.findViewById<Button>(R.id.btnVerUsuarios).setOnClickListener {
            (activity as? MainActivity)?.cargarFragmento(UsuariosFragment())
        }

        view.findViewById<Button>(R.id.btnVerConversaciones).setOnClickListener {
            (activity as? MainActivity)?.cargarFragmento(ConversacionesFragment())
        }
    }

    private fun setupRecyclerView() {
        adaptador = PublicacionAdapter(
            onBorrarClick = { post -> confirmarBorrarPost(post) },
            onAuthorClick = { autorUid ->
                val intent = Intent(requireContext(), PerfilOtroUsuarioActivity::class.java).apply {
                    putExtra(PerfilOtroUsuarioActivity.EXTRA_USER_UID, autorUid)
                }
                startActivity(intent)
            },
            onLikeClick = { post -> toggleLike(post) }
        )
        rvFeed.layoutManager = LinearLayoutManager(requireContext())
        rvFeed.adapter = adaptador
    }

    private fun toggleLike(post: Publicacion) {
        val myUid = auth.currentUser?.uid ?: return
        val likes = post.likesArray.toMutableList()
        val nuevoCount: Long

        if (likes.contains(myUid)) {
            likes.remove(myUid)
            nuevoCount = (post.likesCount - 1).coerceAtLeast(0L)
        } else {
            likes.add(myUid)
            nuevoCount = post.likesCount + 1L
        }

        db.collection("posts").document(post.id)
            .update(
                mapOf(
                    "likesCount" to nuevoCount,
                    "likesArray" to likes
                )
            )
    }

    private fun cargarBibliotecaLocal() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                bibliotecaJuegos = bibliotecaViewModel.juegos.first()
            } catch (_: Exception) {}
        }
    }

    private fun observarFeedEnTiempoReal() {
        listenerPosts = db.collection("posts")
            .orderBy("fechaServer", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(requireContext(), "Error al cargar el feed.", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val lista = snapshot.documents.mapNotNull { doc ->
                        val post = doc.toObject(Publicacion::class.java)
                        post?.copy(id = doc.id)
                    }
                    adaptador.submitList(lista)
                    tvVacio.visibility = if (lista.isEmpty()) View.VISIBLE else View.GONE
                }
            }
    }

    private fun mostrarDialogoCrearPublicacionAvanzado() {
        val contexto = requireContext()
        val inflater = LayoutInflater.from(contexto)
        val dialogView = inflater.inflate(R.layout.dialogo_crear_publicacion, null)

        val etTexto = dialogView.findViewById<EditText>(R.id.etTextoCrearPost)
        val etJuego = dialogView.findViewById<AutoCompleteTextView>(R.id.etJuegoVincular)
        val btnFoto = dialogView.findViewById<Button>(R.id.btnAdjuntarFotoPost)
        ivPreviewDialog = dialogView.findViewById(R.id.ivPreviewPost)

        imagenUriSeleccionada = null

        val nombresJuegos = bibliotecaJuegos.map { it.titulo }
        val adapterJuegos = ArrayAdapter(contexto, android.R.layout.simple_dropdown_item_1line, nombresJuegos)
        etJuego.setAdapter(adapterJuegos)
        etJuego.threshold = 1

        etJuego.setOnItemClickListener { _, _, position, _ ->
            val seleccionado = adapterJuegos.getItem(position)
            val juegoEncontrado = bibliotecaJuegos.find { it.titulo.equals(seleccionado, ignoreCase = true) }
            if (juegoEncontrado != null) {
                val portada = juegoEncontrado.imagenUri ?: juegoEncontrado.imagenUrl
                if (!portada.isNullOrBlank()) {
                    imagenUriSeleccionada = Uri.parse(portada)
                    ivPreviewDialog?.visibility = View.VISIBLE
                    ivPreviewDialog?.let { ImageLoader.load(it, portada) }
                    Toast.makeText(contexto, "Carátula del juego vinculada automáticamente.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        btnFoto.setOnClickListener {
            elegirImagenPost.launch(arrayOf("image/*"))
        }

        AlertDialog.Builder(contexto)
            .setTitle("Crear publicación")
            .setView(dialogView)
            .setPositiveButton("Publicar") { _, _ ->
                val texto = etTexto.text.toString().trim()
                val juegoEscrito = etJuego.text.toString().trim()

                if (texto.isBlank()) {
                    Toast.makeText(contexto, "El texto de la publicación no puede estar vacío.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val juegoExistente = bibliotecaJuegos.find { it.titulo.equals(juegoEscrito, ignoreCase = true) }
                val juegoVinculadoFinal = juegoExistente?.titulo ?: juegoEscrito.ifBlank { null }

                publicarPostAvanzado(texto, juegoVinculadoFinal, imagenUriSeleccionada)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun publicarPostAvanzado(texto: String, juegoVinculado: String?, uriImagen: Uri?) {
        val usuario = auth.currentUser ?: return
        val uid = usuario.uid
        val correo = usuario.email ?: "Jugador"
        val nombre = correo.substringBefore("@")

        Toast.makeText(requireContext(), "Subiendo publicación...", Toast.LENGTH_SHORT).show()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                var urlImagenFinal: String? = null
                if (uriImagen != null) {
                    val uriString = uriImagen.toString()
                    if (uriString.startsWith("http")) {
                        urlImagenFinal = uriString
                    } else {
                        urlImagenFinal = CloudinaryHelper.subirImagen(requireContext(), uriImagen)
                    }
                }

                val nuevoPost = hashMapOf(
                    "autorUid" to uid,
                    "autorNombre" to nombre,
                    "autorFotoUrl" to "",
                    "texto" to texto,
                    "imagenUrl" to (urlImagenFinal ?: ""),
                    "juegoVinculado" to (juegoVinculado ?: ""),
                    "fechaServer" to FieldValue.serverTimestamp(),
                    "likesCount" to 0,
                    "likesArray" to emptyList<String>()
                )

                db.collection("posts")
                    .add(nuevoPost)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "¡Publicado con éxito!", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "No se pudo guardar la publicación.", Toast.LENGTH_SHORT).show()
                    }
            } catch (_: Exception) {
                Toast.makeText(requireContext(), "Error al procesar la imagen o publicación.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun confirmarBorrarPost(post: Publicacion) {
        AlertDialog.Builder(requireContext())
            .setTitle("Borrar publicación")
            .setMessage("¿Estás seguro de que deseas eliminar este post?")
            .setPositiveButton("Sí, borrar") { _, _ ->
                db.collection("posts").document(post.id)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Publicación eliminada.", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "No se pudo borrar (solo puedes borrar tus posts).", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        listenerPosts?.remove()
    }
}
