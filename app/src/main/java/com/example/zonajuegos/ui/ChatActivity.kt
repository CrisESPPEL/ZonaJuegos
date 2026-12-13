package com.example.zonajuegos.ui

import android.os.Bundle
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
import com.example.zonajuegos.ui.adapter.MensajeChatAdapter
import kotlinx.coroutines.launch

class ChatActivity : AppCompatActivity() {

    private lateinit var socialViewModel: SocialViewModel

    private lateinit var adaptador: MensajeChatAdapter
    private lateinit var rvMensajes: RecyclerView
    private lateinit var etMensaje: EditText
    private lateinit var tvNombreTarget: TextView
    private lateinit var btnEnviar: Button

    private var targetUid: String = ""
    private var targetNombre: String = ""
    private var myUid: String = ""
    private var chatId: String = ""

    companion object {
        const val EXTRA_TARGET_UID = "extra_target_uid"
        const val EXTRA_TARGET_NAME = "extra_target_name"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        socialViewModel = ViewModelProvider(
            this,
            SocialViewModel.Factory(
                AppDependencies.social(applicationContext)
            )
        )[SocialViewModel::class.java]

        myUid = socialViewModel.uidActual
        targetUid = intent.getStringExtra(EXTRA_TARGET_UID).orEmpty()
        targetNombre = intent.getStringExtra(EXTRA_TARGET_NAME)
            ?: "Jugador"

        if (myUid.isBlank() ||
            targetUid.isBlank() ||
            myUid == targetUid
        ) {
            Toast.makeText(
                this,
                "Sesión de chat no válida.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        chatId = if (myUid < targetUid) {
            "${myUid}_${targetUid}"
        } else {
            "${targetUid}_${myUid}"
        }

        initViews()
        setupRecyclerView()
        observarMensajes()

        socialViewModel.observarMensajes(chatId)
    }

    private fun initViews() {
        rvMensajes = findViewById(R.id.rvMensajesChat)
        etMensaje = findViewById(R.id.etMensajeChat)
        tvNombreTarget =
            findViewById(R.id.tvNombreDestinatarioChat)

        btnEnviar =
            findViewById(R.id.btnEnviarMensajeChat)

        tvNombreTarget.text = "Chat con $targetNombre"

        findViewById<Button>(R.id.btnVolverChat)
            .setOnClickListener {
                finish()
            }

        btnEnviar.setOnClickListener {
            enviarMensaje()
        }
    }

    private fun setupRecyclerView() {
        adaptador = MensajeChatAdapter(
            currentUid = myUid
        )

        val layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = false
        }

        rvMensajes.layoutManager = layoutManager
        rvMensajes.adapter = adaptador
    }

    private fun observarMensajes() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                socialViewModel.mensajes.collect { estado ->

                    adaptador.submitList(estado.mensajes) {
                        if (estado.mensajes.isNotEmpty()) {
                            rvMensajes.scrollToPosition(
                                estado.mensajes.lastIndex
                            )
                        }
                    }

                    btnEnviar.isEnabled = !estado.enviando
                    etMensaje.isEnabled = !estado.enviando

                    if (estado.envioCompletado) {
                        etMensaje.text.clear()
                        socialViewModel.limpiarEnvioCompletado()
                    }

                    estado.error?.let {
                        Toast.makeText(
                            this@ChatActivity,
                            it,
                            Toast.LENGTH_LONG
                        ).show()

                        socialViewModel.limpiarErrorMensajes()
                    }
                }
            }
        }
    }

    private fun enviarMensaje() {
        val texto = etMensaje.text.toString().trim()

        if (texto.isBlank()) {
            etMensaje.error = "Escribe un mensaje."
            return
        }

        if (texto.length > 2000) {
            etMensaje.error = "Máximo 2000 caracteres."
            return
        }

        socialViewModel.enviarMensaje(
            receptorUid = targetUid,
            texto = texto
        )
    }
}