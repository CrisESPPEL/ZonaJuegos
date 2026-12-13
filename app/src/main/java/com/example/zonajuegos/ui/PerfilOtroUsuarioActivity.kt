package com.example.zonajuegos.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Publicacion
import com.example.zonajuegos.data.repository.AppDependencies
import com.example.zonajuegos.ui.adapter.PublicacionAdapter
import kotlinx.coroutines.launch

class PerfilOtroUsuarioActivity : AppCompatActivity() {

    private lateinit var socialViewModel: SocialViewModel

    private lateinit var tvAvatar: TextView
    private lateinit var tvNombre: TextView
    private lateinit var tvCorreo: TextView
    private lateinit var tvDescripcion: TextView
    private lateinit var rvPosts: RecyclerView
    private lateinit var tvVacio: TextView
    private lateinit var adaptador: PublicacionAdapter

    private var targetUid: String = ""
    private var targetNombre: String = "Jugador"

    companion object {
        const val EXTRA_USER_UID = "extra_user_uid"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perfil_otro_usuario)

        targetUid = intent.getStringExtra(EXTRA_USER_UID).orEmpty()

        if (targetUid.isBlank()) {
            Toast.makeText(
                this,
                "Usuario no válido.",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        socialViewModel = ViewModelProvider(
            this,
            SocialViewModel.Factory(
                AppDependencies.social(applicationContext)
            )
        )[SocialViewModel::class.java]

        initViews()
        setupRecyclerView()
        observarEstado()

        socialViewModel.cargarPerfilAjeno(targetUid)
    }

    private fun initViews() {
        tvAvatar = findViewById(R.id.tvAvatarOtro)
        tvNombre = findViewById(R.id.tvNombreOtro)
        tvCorreo = findViewById(R.id.tvCorreoOtro)
        tvDescripcion = findViewById(R.id.tvDescripcionOtro)
        rvPosts = findViewById(R.id.rvPostsUsuario)
        tvVacio = findViewById(R.id.tvPostsUsuarioVacio)

        // El correo pertenece a la cuenta privada y no al perfil público.
        tvCorreo.visibility = View.GONE

        val btnEnviar = findViewById<Button>(
            R.id.btnEnviarMensajeOtro
        )

        if (socialViewModel.uidActual == targetUid) {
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

        findViewById<Button>(R.id.btnVolverPerfilOtro)
            .setOnClickListener {
                finish()
            }
    }


    private fun setupRecyclerView() {
        adaptador = PublicacionAdapter(
            currentUid = socialViewModel.uidActual,

            onBorrarClick = { post ->
                confirmarBorrarPost(post)
            },

            onAuthorClick = { uid ->
                if (uid != targetUid) {
                    val intent = Intent(
                        this,
                        PerfilOtroUsuarioActivity::class.java
                    ).apply {
                        putExtra(EXTRA_USER_UID, uid)
                    }

                    startActivity(intent)
                }
            },

            onLikeClick = { post ->
                socialViewModel.cambiarLike(post.id)
            },

            onComentariosClick = { post ->
                val intent = Intent(
                    this,
                    ComentariosActivity::class.java
                ).apply {
                    putExtra(
                        ComentariosActivity.EXTRA_POST_ID,
                        post.id
                    )
                }

                startActivity(intent)
            }
        )

        rvPosts.layoutManager = LinearLayoutManager(this)
        rvPosts.adapter = adaptador
    }


    private fun observarEstado() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                socialViewModel.perfilAjeno.collect { estado ->

                    estado.perfil?.let { perfil ->
                        targetNombre = perfil.nombre.ifBlank {
                            "Jugador"
                        }

                        tvNombre.text = targetNombre
                        tvDescripcion.text = perfil.descripcion

                        tvAvatar.text = targetNombre
                            .firstOrNull()
                            ?.uppercaseChar()
                            ?.toString() ?: "U"
                    }

                    adaptador.submitList(estado.publicaciones)

                    tvVacio.visibility =
                        if (!estado.cargandoPublicaciones &&
                            estado.errorPublicaciones == null &&
                            estado.publicaciones.isEmpty()
                        ) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }

                    estado.errorPerfil?.let {
                        Toast.makeText(
                            this@PerfilOtroUsuarioActivity,
                            it,
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    estado.errorPublicaciones?.let {
                        Toast.makeText(
                            this@PerfilOtroUsuarioActivity,
                            it,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    private fun confirmarBorrarPost(post: Publicacion) {
        AlertDialog.Builder(this)
            .setTitle("Borrar publicación")
            .setMessage("¿Estás seguro de que deseas eliminar este post?")
            .setPositiveButton("Sí, borrar") { _, _ ->
                socialViewModel.borrarPublicacion(post.id)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}