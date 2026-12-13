package com.example.zonajuegos.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Conversacion
import com.example.zonajuegos.ui.ChatActivity
import com.example.zonajuegos.ui.adapter.ConversacionAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

/**
 * Fragmento que lista las conversaciones de chat activas del usuario (Ampliación R15).
 */
class ConversacionesFragment : Fragment() {

    private lateinit var adaptador: ConversacionAdapter
    private lateinit var rvConversaciones: RecyclerView
    private lateinit var tvVacias: TextView
    private var listenerConversaciones: ListenerRegistration? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_conversaciones, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupRecyclerView()
        observarConversacionesEnTiempoReal()
    }

    private fun initViews(view: View) {
        rvConversaciones = view.findViewById(R.id.rvConversaciones)
        tvVacias = view.findViewById(R.id.tvConversacionesVacias)
    }

    private fun setupRecyclerView() {
        adaptador = ConversacionAdapter { conversacion, targetNombre ->
            val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
            val targetUid = conversacion.participantes.find { it != myUid } ?: ""
            if (targetUid.isNotBlank()) {
                val intent = Intent(requireContext(), ChatActivity::class.java).apply {
                    putExtra(ChatActivity.EXTRA_TARGET_UID, targetUid)
                    putExtra(ChatActivity.EXTRA_TARGET_NAME, targetNombre)
                }
                startActivity(intent)
            }
        }
        rvConversaciones.layoutManager = LinearLayoutManager(requireContext())
        rvConversaciones.adapter = adaptador
    }

    private fun observarConversacionesEnTiempoReal() {
        val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        listenerConversaciones = FirebaseFirestore.getInstance()
            .collection("conversaciones")
            .whereArrayContains("participantes", myUid)
            .orderBy("fechaUltimo", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(requireContext(), "Error al cargar conversaciones.", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val lista = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Conversacion::class.java)?.copy(chatId = doc.id)
                    }
                    adaptador.submitList(lista)
                    tvVacias.visibility = if (lista.isEmpty()) View.VISIBLE else View.GONE
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        listenerConversaciones?.remove()
    }
}
