package com.example.zonajuegos.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.UsuarioComunidad
import com.example.zonajuegos.ui.MainActivity
import com.example.zonajuegos.ui.PerfilOtroUsuarioActivity
import com.example.zonajuegos.ui.adapter.UsuarioComunidadAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Fragmento que lista a todos los miembros registrados en la comunidad excluyendo al usuario actual (Requisito R3).
 */
class UsuariosFragment : Fragment() {

    private lateinit var adaptador: UsuarioComunidadAdapter
    private lateinit var rvUsuarios: RecyclerView
    private lateinit var tvVacio: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_usuarios, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupRecyclerView()
        cargarUsuarios()
    }

    private fun initViews(view: View) {
        rvUsuarios = view.findViewById(R.id.rvUsuarios)
        tvVacio = view.findViewById(R.id.tvUsuariosVacio)

        view.findViewById<Button>(R.id.btnVolverUsuarios).setOnClickListener {
            (activity as? MainActivity)?.cargarFragmento(ComunidadFragment())
        }
    }

    private fun setupRecyclerView() {
        adaptador = UsuarioComunidadAdapter { usuario ->
            val intent = Intent(requireContext(), PerfilOtroUsuarioActivity::class.java).apply {
                putExtra(PerfilOtroUsuarioActivity.EXTRA_USER_UID, usuario.uid)
            }
            startActivity(intent)
        }
        rvUsuarios.layoutManager = LinearLayoutManager(requireContext())
        rvUsuarios.adapter = adaptador
    }

    private fun cargarUsuarios() {
        val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        FirebaseFirestore.getInstance().collection("usuarios")
            .get()
            .addOnSuccessListener { snapshot ->
                // Filtrar para no mostrar al propio usuario en la lista de miembros a los que escribir (R3)
                val lista = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(UsuarioComunidad::class.java)?.copy(uid = doc.id)
                }.filter { it.uid != myUid }

                adaptador.submitList(lista)
                tvVacio.visibility = if (lista.isEmpty()) View.VISIBLE else View.GONE
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "No se pudieron cargar los usuarios.", Toast.LENGTH_SHORT).show()
            }
    }
}
