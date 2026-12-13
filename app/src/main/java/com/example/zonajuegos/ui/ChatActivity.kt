package com.example.zonajuegos.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.MensajeChat
import com.example.zonajuegos.ui.adapter.MensajeChatAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

/**
 * Pantalla de Chat privado en tiempo real entre dos usuarios de la comunidad (Requisito R8).
 * Muestra los mensajes de arriba a abajo de manera natural, como una app de mensajería real.
 */
class ChatActivity : AppCompatActivity() {

    private lateinit var adaptador: MensajeChatAdapter
    private lateinit var rvMensajes: RecyclerView
    private lateinit var etMensaje: EditText
    private lateinit var tvNombreTarget: TextView
    private var listenerMensajes: ListenerRegistration? = null

    private var targetUid: String = ""
    private var targetNombre: String = ""
    private var myUid: String = ""
    private var chatId: String = ""

    private val db = FirebaseFirestore.getInstance()

    companion object {
        const val EXTRA_TARGET_UID = "extra_target_uid"
        const val EXTRA_TARGET_NAME = "extra_target_name"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        myUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        targetUid = intent.getStringExtra(EXTRA_TARGET_UID) ?: ""
        targetNombre = intent.getStringExtra(EXTRA_TARGET_NAME) ?: "Jugador"

        if (myUid.isBlank() || targetUid.isBlank()) {
            Toast.makeText(this, "Sesión de chat no válida.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        chatId = if (myUid < targetUid) "${myUid}_${targetUid}" else "${targetUid}_${myUid}"

        initViews()
        setupRecyclerView()
        observarMensajesEnTiempoReal()
    }

    private fun initViews() {
        rvMensajes = findViewById(R.id.rvMensajesChat)
        etMensaje = findViewById(R.id.etMensajeChat)
        tvNombreTarget = findViewById(R.id.tvNombreDestinatarioChat)
        tvNombreTarget.text = "Chat con $targetNombre"

        findViewById<Button>(R.id.btnVolverChat).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnEnviarMensajeChat).setOnClickListener { enviarMensaje() }
    }

    private fun setupRecyclerView() {
        adaptador = MensajeChatAdapter()
        val layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = false
        }
        rvMensajes.layoutManager = layoutManager
        rvMensajes.adapter = adaptador
    }

    /**
     * Escucha en tiempo real la subcolección mensajes (R8) ordenados cronológicamente de arriba a abajo.
     */
    private fun observarMensajesEnTiempoReal() {
        listenerMensajes = db.collection("conversaciones")
            .document(chatId)
            .collection("mensajes")
            .orderBy("fechaServer", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Error al recibir mensajes: ${error.localizedMessage}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val lista = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(MensajeChat::class.java)?.copy(id = doc.id)
                    }.sortedBy { it.obtenerFechaLong() }

                    adaptador.submitList(lista) {
                        if (lista.isNotEmpty()) {
                            rvMensajes.scrollToPosition(lista.size - 1)
                        }
                    }
                }
            }
    }

    private fun enviarMensaje() {
        val texto = etMensaje.text.toString().trim()
        if (texto.isBlank()) return

        etMensaje.text.clear()

        val nuevoMensaje = hashMapOf(
            "emisorUid" to myUid,
            "receptorUid" to targetUid,
            "texto" to texto,
            "fechaServer" to FieldValue.serverTimestamp()
        )

        val conversacionData = hashMapOf(
            "chatId" to chatId,
            "participantes" to listOf(myUid, targetUid),
            "ultimoMensaje" to texto,
            "fechaUltimo" to FieldValue.serverTimestamp()
        )

        db.collection("conversaciones")
            .document(chatId)
            .set(conversacionData, SetOptions.merge())
            .addOnSuccessListener {
                db.collection("conversaciones")
                    .document(chatId)
                    .collection("mensajes")
                    .add(nuevoMensaje)
                    .addOnFailureListener { err ->
                        Toast.makeText(this, "Error al guardar el mensaje: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
            }
            .addOnFailureListener { err ->
                Toast.makeText(this, "Error de permisos al iniciar conversación: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
            }
    }

    override fun onDestroy() {
        super.onDestroy()
        listenerMensajes?.remove()
    }
}
