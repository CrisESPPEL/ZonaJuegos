package com.example.zonajuegos.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.example.zonajuegos.ui.ChatActivity
import com.example.zonajuegos.ui.SocialViewModel
import com.example.zonajuegos.ui.adapter.ConversacionAdapter
import kotlinx.coroutines.launch

class ConversacionesFragment : Fragment() {

    private lateinit var socialViewModel: SocialViewModel
    private lateinit var adaptador: ConversacionAdapter

    private lateinit var rvConversaciones: RecyclerView
    private lateinit var tvVacias: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_conversaciones,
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

        rvConversaciones =
            view.findViewById(R.id.rvConversaciones)

        tvVacias =
            view.findViewById(R.id.tvConversacionesVacias)

        setupRecyclerView()
        observarEstado()

        socialViewModel.observarConversaciones()
    }

    private fun setupRecyclerView() {
        adaptador = ConversacionAdapter { resumen ->

            val intent = Intent(
                requireContext(),
                ChatActivity::class.java
            ).apply {
                putExtra(
                    ChatActivity.EXTRA_TARGET_UID,
                    resumen.otroUid
                )

                putExtra(
                    ChatActivity.EXTRA_TARGET_NAME,
                    resumen.otroNombre
                )
            }

            startActivity(intent)
        }

        rvConversaciones.layoutManager =
            LinearLayoutManager(requireContext())

        rvConversaciones.adapter = adaptador
    }

    private fun observarEstado() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                socialViewModel.conversaciones.collect { estado ->

                    adaptador.submitList(estado.conversaciones)

                    tvVacias.visibility =
                        if (!estado.cargando &&
                            estado.error == null &&
                            estado.conversaciones.isEmpty()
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

    override fun onDestroyView() {
        socialViewModel.detenerObservacionConversaciones()
        super.onDestroyView()
    }
}