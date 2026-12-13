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
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adaptador de [RecyclerView] para renderizar el feed de publicaciones de la comunidad (R4, R5, R6, R17).
 *
 * @property onBorrarClick Callback invocada al pulsar el botón de borrar una publicación propia.
 * @property onAuthorClick Callback invocada al pulsar sobre la cabecera del autor para ver su perfil (R3).
 * @property onLikeClick Callback invocada al pulsar el botón de Me gusta (R17).
 */
class PublicacionAdapter(
    private val onBorrarClick: (Publicacion) -> Unit,
    private val onAuthorClick: (String) -> Unit,
    private val onLikeClick: (Publicacion) -> Unit
) : ListAdapter<Publicacion, PublicacionAdapter.PublicacionViewHolder>(PublicacionDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PublicacionViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_publicacion, parent, false)
        return PublicacionViewHolder(vista)
    }

    override fun onBindViewHolder(holder: PublicacionViewHolder, position: Int) {
        val post = getItem(position)
        holder.bind(post, onBorrarClick, onAuthorClick, onLikeClick)
    }

    class PublicacionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val layoutAutor: View = itemView.findViewById(R.id.layoutAutorPost)
        private val tvAvatar: TextView = itemView.findViewById(R.id.tvAvatarAutor)
        private val tvNombre: TextView = itemView.findViewById(R.id.tvNombreAutor)
        private val tvFecha: TextView = itemView.findViewById(R.id.tvFechaPost)
        private val tvTexto: TextView = itemView.findViewById(R.id.tvTextoPost)
        private val tvJuegoVinculado: TextView = itemView.findViewById(R.id.tvJuegoVinculadoPost)
        private val ivImagen: ImageView = itemView.findViewById(R.id.ivImagenPost)
        private val btnBorrar: ImageButton = itemView.findViewById(R.id.btnBorrarPost)
        private val btnLike: Button = itemView.findViewById(R.id.btnLikePost)
        private val tvLikesCount: TextView = itemView.findViewById(R.id.tvLikesCount)

        fun bind(
            post: Publicacion,
            onBorrarClick: (Publicacion) -> Unit,
            onAuthorClick: (String) -> Unit,
            onLikeClick: (Publicacion) -> Unit
        ) {
            tvNombre.text = post.autorNombre.ifBlank { "Jugador" }
            tvAvatar.text = post.autorNombre.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
            tvTexto.text = post.texto

            val fechaFormateada = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(post.obtenerFechaLong()))
            tvFecha.text = fechaFormateada

            // Juego vinculado (R10)
            if (!post.juegoVinculado.isNullOrBlank()) {
                tvJuegoVinculado.visibility = View.VISIBLE
                tvJuegoVinculado.text = "🎮 Juego: ${post.juegoVinculado}"
            } else {
                tvJuegoVinculado.visibility = View.GONE
            }

            // Imagen adjunta de Cloudinary (R7)
            if (!post.imagenUrl.isNullOrBlank()) {
                ivImagen.visibility = View.VISIBLE
                ImageLoader.load(ivImagen, post.imagenUrl)
            } else {
                ivImagen.visibility = View.GONE
            }

            // Clic en la cabecera del autor para ver su perfil (R3)
            layoutAutor.setOnClickListener {
                if (post.autorUid.isNotBlank()) {
                    onAuthorClick(post.autorUid)
                }
            }

            // Likes (R17)
            tvLikesCount.text = "${post.likesCount} me gusta"
            val currentUid = FirebaseAuth.getInstance().currentUser?.uid
            val yaDioLike = currentUid != null && post.likesArray.contains(currentUid)
            btnLike.text = if (yaDioLike) "❤️ Te gusta" else "🤍 Me gusta"

            btnLike.setOnClickListener {
                onLikeClick(post)
            }

            // Validar si el post es propio para mostrar la papelera (R6)
            if (currentUid != null && currentUid == post.autorUid) {
                btnBorrar.visibility = View.VISIBLE
                btnBorrar.setOnClickListener { onBorrarClick(post) }
            } else {
                btnBorrar.visibility = View.GONE
            }
        }
    }

    class PublicacionDiffCallback : DiffUtil.ItemCallback<Publicacion>() {
        override fun areItemsTheSame(oldItem: Publicacion, newItem: Publicacion): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Publicacion, newItem: Publicacion): Boolean = oldItem == newItem
    }
}
