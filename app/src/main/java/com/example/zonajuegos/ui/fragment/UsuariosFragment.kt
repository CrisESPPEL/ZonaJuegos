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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.repository.AppDependencies
import com.example.zonajuegos.ui.MainActivity
import com.example.zonajuegos.ui.PerfilOtroUsuarioActivity
import com.example.zonajuegos.ui.SocialViewModel
import com.example.zonajuegos.ui.adapter.UsuarioComunidadAdapter
import kotlinx.coroutines.launch

class UsuariosFragment : Fragment() {

    private lateinit var socialViewModel: SocialViewModel
    private lateinit var adaptador: UsuarioComunidadAdapter

    private lateinit var rvUsuarios: RecyclerView
    private lateinit var tvVacio: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_usuarios,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        socialViewModel = ViewModelProvider(
            this,
            SocialViewModel.Factory(
                AppDependencies.social(
                    requireContext().applicationContext
                )
            )
        )[SocialViewModel::class.java]

        rvUsuarios = view.findViewById(R.id.rvUsuarios)
        tvVacio = view.findViewById(R.id.tvUsuariosVacio)

        view.findViewById<Button>(R.id.btnVolverUsuarios)
            .setOnClickListener {
                (activity as? MainActivity)
                    ?.cargarFragmento(ComunidadFragment())
            }

        adaptador = UsuarioComunidadAdapter { usuario ->
            val intent = Intent(
                requireContext(),
                PerfilOtroUsuarioActivity::class.java
            ).apply {
                putExtra(
                    PerfilOtroUsuarioActivity.EXTRA_USER_UID,
                    usuario.uid
                )
            }

            startActivity(intent)
        }

        rvUsuarios.layoutManager = LinearLayoutManager(requireContext())
        rvUsuarios.adapter = adaptador

        observarEstado()
        socialViewModel.cargarUsuarios()
    }

    private fun observarEstado() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                socialViewModel.usuarios.collect { estado ->

                    adaptador.submitList(estado.usuarios)

                    tvVacio.visibility =
                        if (!estado.cargando &&
                            estado.error == null &&
                            estado.usuarios.isEmpty()
                        ) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }

                    estado.error?.let {
                        Toast.makeText(
                            requireContext(),
                            it,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }
}