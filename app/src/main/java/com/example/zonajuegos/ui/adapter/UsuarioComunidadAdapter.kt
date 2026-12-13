package com.example.zonajuegos.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.UsuarioComunidad

/**
 * Adaptador de [RecyclerView] para listar a los miembros de la comunidad (R3).
 */
class UsuarioComunidadAdapter(
    private val onUsuarioClick: (UsuarioComunidad) -> Unit
) : ListAdapter<UsuarioComunidad, UsuarioComunidadAdapter.UsuarioViewHolder>(UsuarioDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UsuarioViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_usuario, parent, false)
        return UsuarioViewHolder(vista)
    }

    override fun onBindViewHolder(holder: UsuarioViewHolder, position: Int) {
        val usuario = getItem(position)
        holder.bind(usuario, onUsuarioClick)
    }

    class UsuarioViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvAvatar: TextView = itemView.findViewById(R.id.tvAvatarUsuarioItem)
        private val tvNombre: TextView = itemView.findViewById(R.id.tvNombreUsuarioItem)
        private val tvDescripcion: TextView = itemView.findViewById(R.id.tvDescripcionUsuarioItem)

        fun bind(usuario: UsuarioComunidad, onUsuarioClick: (UsuarioComunidad) -> Unit) {
            tvNombre.text = usuario.nombre.ifBlank { usuario.correo.substringBefore("@") }
            tvAvatar.text = usuario.nombre.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
            tvDescripcion.text = usuario.descripcion.ifBlank { "Jugador de ZonaJuegos" }

            itemView.setOnClickListener { onUsuarioClick(usuario) }
        }
    }

    class UsuarioDiffCallback : DiffUtil.ItemCallback<UsuarioComunidad>() {
        override fun areItemsTheSame(oldItem: UsuarioComunidad, newItem: UsuarioComunidad): Boolean = oldItem.uid == newItem.uid
        override fun areContentsTheSame(oldItem: UsuarioComunidad, newItem: UsuarioComunidad): Boolean = oldItem == newItem
    }
}
