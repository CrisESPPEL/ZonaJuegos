
package com.example.zonajuegos.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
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
import com.example.zonajuegos.data.repository.AppDependencies
import com.example.zonajuegos.ui.adapter.ComentarioAdapter
import kotlinx.coroutines.launch

class ComentariosActivity : AppCompatActivity() {

    private lateinit var viewModel: SocialViewModel
    private lateinit var adapter: ComentarioAdapter
    private lateinit var etComentario: EditText
    private lateinit var btnEnviar: Button
    private lateinit var tvEstado: TextView

    private lateinit var postId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_comentarios)

        postId = intent.getStringExtra(EXTRA_POST_ID).orEmpty()
        if (postId.isBlank()) {
            Toast.makeText(this, "Publicación no válida", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        viewModel = ViewModelProvider(
            this,
            SocialViewModel.Factory(
                AppDependencies.social(applicationContext)
            )
        )[SocialViewModel::class.java]

        etComentario = findViewById(R.id.etNuevoComentario)
        btnEnviar = findViewById(R.id.btnEnviarComentario)
        tvEstado = findViewById(R.id.tvEstadoComentarios)

        adapter = ComentarioAdapter(
            currentUid = viewModel.uidActual,
            onBorrar = { comentario ->
                viewModel.borrarComentario(postId, comentario.id)
            }
        )

        findViewById<RecyclerView>(R.id.rvComentarios).apply {
            layoutManager = LinearLayoutManager(this@ComentariosActivity)
            adapter = this@ComentariosActivity.adapter
        }

        findViewById<Button>(R.id.btnVolverComentarios)
            .setOnClickListener { finish() }

        btnEnviar.setOnClickListener {
            val texto = etComentario.text.toString().trim()

            if (texto.isBlank()) {
                etComentario.error = "Escribe un comentario."
                return@setOnClickListener
            }

            viewModel.crearComentario(postId, texto)
        }

        observarEstado()
        viewModel.observarComentarios(postId)
    }

    private fun observarEstado() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.comentarios.collect { estado ->
                    adapter.submitList(estado.comentarios)

                    tvEstado.text = estado.error.orEmpty()
                    tvEstado.visibility =
                        if (estado.error.isNullOrBlank()) View.GONE else View.VISIBLE

                    btnEnviar.isEnabled = !estado.enviando

                    if (!estado.enviando && estado.error == null) {
                        etComentario.setText("")
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        viewModel.detenerObservacionComentarios()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_POST_ID = "post_id"
    }
}
