package com.example.zonajuegos.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Publicacion
import com.example.zonajuegos.ui.adapter.PublicacionAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Pantalla de visualización de perfil de otro usuario de la comunidad (Requisito R3, R8),
 * incluyendo la lista de publicaciones realizadas por dicho usuario.
 */
class PerfilOtroUsuarioActivity : AppCompatActivity() {

    private lateinit var tvAvatar: TextView
    private lateinit var tvNombre: TextView
    private lateinit var tvCorreo: TextView
    private lateinit var tvDescripcion: TextView
    private lateinit var rvPosts: RecyclerView
    private lateinit var tvVacio: TextView
    private lateinit var adaptador: PublicacionAdapter

    private var targetUid: String = ""
    private var targetNombre: String = "Jugador"
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    companion object {
        const val EXTRA_USER_UID = "extra_user_uid"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perfil_otro_usuario)

        targetUid = intent.getStringExtra(EXTRA_USER_UID) ?: ""
        if (targetUid.isBlank()) {
            Toast.makeText(this, "Usuario no válido.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        initViews()
        setupRecyclerView()
        cargarDatosUsuario(targetUid)
        cargarPublicacionesUsuario(targetUid)
    }

    private fun initViews() {
        tvAvatar = findViewById(R.id.tvAvatarOtro)
        tvNombre = findViewById(R.id.tvNombreOtro)
        tvCorreo = findViewById(R.id.tvCorreoOtro)
        tvDescripcion = findViewById(R.id.tvDescripcionOtro)
        rvPosts = findViewById(R.id.rvPostsUsuario)
        tvVacio = findViewById(R.id.tvPostsUsuarioVacio)

        val btnEnviar = findViewById<Button>(R.id.btnEnviarMensajeOtro)
        val myUid = auth.currentUser?.uid

        if (myUid != null && myUid == targetUid) {
            btnEnviar.isEnabled = false
            btnEnviar.text = "Este es tu propio perfil"
        } else {
            btnEnviar.setOnClickListener {
                val intent = Intent(this, ChatActivity::class.java).apply {
                    putExtra(ChatActivity.EXTRA_TARGET_UID, targetUid)
                    putExtra(ChatActivity.EXTRA_TARGET_NAME, targetNombre)
                }
                startActivity(intent)
            }
        }

        findViewById<Button>(R.id.btnVolverPerfilOtro).setOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        adaptador = PublicacionAdapter(
            onBorrarClick = { post -> confirmarBorrarPost(post) },
            onAuthorClick = { uid ->
                if (uid != targetUid) {
                    val intent = Intent(this, PerfilOtroUsuarioActivity::class.java).apply {
                        putExtra(EXTRA_USER_UID, uid)
                    }
                    startActivity(intent)
                }
            },
            onLikeClick = { post -> toggleLike(post) }
        )
        rvPosts.layoutManager = LinearLayoutManager(this)
        rvPosts.adapter = adaptador
    }

    private fun cargarDatosUsuario(uid: String) {
        db.collection("usuarios")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    targetNombre = doc.getString("nombre") ?: "Jugador"
                    val correo = doc.getString("correo") ?: "correo@ejemplo.com"
                    val desc = doc.getString("descripcion") ?: "Jugador de ZonaJuegos"

                    tvNombre.text = targetNombre
                    tvCorreo.text = correo
                    tvDescripcion.text = desc
                    tvAvatar.text = targetNombre.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
                } else {
                    Toast.makeText(this, "No se encontró el perfil del usuario.", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar el perfil.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun cargarPublicacionesUsuario(uid: String) {
        db.collection("posts")
            .whereEqualTo("autorUid", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val lista = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Publicacion::class.java)?.copy(id = doc.id)
                    }.sortedByDescending { it.obtenerFechaLong() }

                    adaptador.submitList(lista)
                    tvVacio.visibility = if (lista.isEmpty()) View.VISIBLE else View.GONE
                }
            }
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

    private fun confirmarBorrarPost(post: Publicacion) {
        AlertDialog.Builder(this)
            .setTitle("Borrar publicación")
            .setMessage("¿Estás seguro de que deseas eliminar este post?")
            .setPositiveButton("Sí, borrar") { _, _ ->
                db.collection("posts").document(post.id)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(this, "Publicación eliminada.", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "No se pudo borrar.", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
