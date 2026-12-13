package com.example.zonajuegos.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Publicacion
import com.example.zonajuegos.util.ImageLoader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PublicacionAdapter(
    private val currentUid: String,
    private val onBorrarClick: (Publicacion) -> Unit,
    private val onAuthorClick: (String) -> Unit,
    private val onLikeClick: (Publicacion) -> Unit
) : ListAdapter<Publicacion, PublicacionAdapter.PublicacionViewHolder>(
    PublicacionDiffCallback()
) {

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): PublicacionViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_publicacion, parent, false)

        return PublicacionViewHolder(vista)
    }

    override fun onBindViewHolder(
        holder: PublicacionViewHolder,
        position: Int
    ) {
        holder.bind(
            getItem(position),
            currentUid,
            onBorrarClick,
            onAuthorClick,
            onLikeClick
        )
    }

    class PublicacionViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        private val layoutAutor: View =
            itemView.findViewById(R.id.layoutAutorPost)

        private val tvAvatar: TextView =
            itemView.findViewById(R.id.tvAvatarAutor)

        private val tvNombre: TextView =
            itemView.findViewById(R.id.tvNombreAutor)

        private val tvFecha: TextView =
            itemView.findViewById(R.id.tvFechaPost)

        private val tvTexto: TextView =
            itemView.findViewById(R.id.tvTextoPost)

        private val tvJuegoVinculado: TextView =
            itemView.findViewById(R.id.tvJuegoVinculadoPost)

        private val ivImagen: ImageView =
            itemView.findViewById(R.id.ivImagenPost)

        private val btnBorrar: ImageButton =
            itemView.findViewById(R.id.btnBorrarPost)

        private val btnLike: Button =
            itemView.findViewById(R.id.btnLikePost)

        private val tvLikesCount: TextView =
            itemView.findViewById(R.id.tvLikesCount)

        fun bind(
            post: Publicacion,
            currentUid: String,
            onBorrarClick: (Publicacion) -> Unit,
            onAuthorClick: (String) -> Unit,
            onLikeClick: (Publicacion) -> Unit
        ) {
            tvNombre.text = post.autorNombre.ifBlank { "Jugador" }

            tvAvatar.text = post.autorNombre
                .firstOrNull()
                ?.uppercaseChar()
                ?.toString() ?: "U"

            tvTexto.text = post.texto

            tvFecha.text = SimpleDateFormat(
                "dd MMM yyyy, HH:mm",
                Locale.getDefault()
            ).format(Date(post.obtenerFechaLong()))

            if (!post.juegoVinculado.isNullOrBlank()) {
                tvJuegoVinculado.visibility = View.VISIBLE
                tvJuegoVinculado.text = "🎮 Juego: ${post.juegoVinculado}"
            } else {
                tvJuegoVinculado.visibility = View.GONE
            }

            if (!post.imagenUrl.isNullOrBlank()) {
                ivImagen.visibility = View.VISIBLE
                ImageLoader.load(ivImagen, post.imagenUrl)
            } else {
                ivImagen.visibility = View.GONE
            }

            layoutAutor.setOnClickListener {
                if (post.autorUid.isNotBlank()) {
                    onAuthorClick(post.autorUid)
                }
            }

            tvLikesCount.text = "${post.likesCount} me gusta"

            val yaDioLike = currentUid.isNotBlank() &&
                    post.likesArray.contains(currentUid)

            btnLike.text = if (yaDioLike) {
                "❤️ Te gusta"
            } else {
                "🤍 Me gusta"
            }

            btnLike.setOnClickListener {
                onLikeClick(post)
            }

            // Solo sirve para mostrar u ocultar el botón.
            // La seguridad real la aplican las reglas de Firestore.
            val esPropio = currentUid.isNotBlank() &&
                    currentUid == post.autorUid

            btnBorrar.visibility = if (esPropio) {
                View.VISIBLE
            } else {
                View.GONE
            }

            btnBorrar.setOnClickListener {
                if (esPropio) onBorrarClick(post)
            }
        }
    }

    class PublicacionDiffCallback :
        DiffUtil.ItemCallback<Publicacion>() {

        override fun areItemsTheSame(
            oldItem: Publicacion,
            newItem: Publicacion
        ): Boolean = oldItem.id == newItem.id

        override fun areContentsTheSame(
            oldItem: Publicacion,
            newItem: Publicacion
        ): Boolean = oldItem == newItem
    }
}