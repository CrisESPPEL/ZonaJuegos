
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
    private val onLikeClick: (Publicacion) -> Unit,
    private val onComentariosClick: (Publicacion) -> Unit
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
            post = getItem(position),
            currentUid = currentUid,
            onBorrarClick = onBorrarClick,
            onAuthorClick = onAuthorClick,
            onLikeClick = onLikeClick,
            onComentariosClick = onComentariosClick
        )
    }

    class PublicacionViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        // Cabecera del autor
        private val layoutAutor: View =
            itemView.findViewById(R.id.layoutAutorPost)

        private val ivAvatar: ImageView =
            itemView.findViewById(R.id.ivAvatarAutor)

        private val tvNombre: TextView =
            itemView.findViewById(R.id.tvNombreAutor)

        private val tvFecha: TextView =
            itemView.findViewById(R.id.tvFechaPost)

        // Contenido de la publicación
        private val tvTexto: TextView =
            itemView.findViewById(R.id.tvTextoPost)

        private val tvJuegoVinculado: TextView =
            itemView.findViewById(R.id.tvJuegoVinculadoPost)

        private val ivImagen: ImageView =
            itemView.findViewById(R.id.ivImagenPost)

        // Botones de interacción
        private val btnBorrar: ImageButton =
            itemView.findViewById(R.id.btnBorrarPost)

        private val btnLike: Button =
            itemView.findViewById(R.id.btnLikePost)

        private val tvLikesCount: TextView =
            itemView.findViewById(R.id.tvLikesCount)

        private val btnComentarios: Button =
            itemView.findViewById(R.id.btnComentariosPost)

        private val tvComentariosCount: TextView =
            itemView.findViewById(R.id.tvComentariosCount)

        fun bind(
            post: Publicacion,
            currentUid: String,
            onBorrarClick: (Publicacion) -> Unit,
            onAuthorClick: (String) -> Unit,
            onLikeClick: (Publicacion) -> Unit,
            onComentariosClick: (Publicacion) -> Unit
        ) {

            // ------------------------------------------
            // DATOS DEL AUTOR
            // ------------------------------------------

            tvNombre.text = post.autorNombre.ifBlank {
                "Jugador"
            }

            // Foto de perfil guardada en Cloudinary
            if (post.autorFotoUrl.isNullOrBlank()) {
                ivAvatar.setImageResource(
                    R.drawable.ic_launcher_foreground
                )
            } else {
                ImageLoader.load(
                    ivAvatar,
                    post.autorFotoUrl
                )
            }

            // Abrir el perfil del autor
            layoutAutor.setOnClickListener {
                if (post.autorUid.isNotBlank()) {
                    onAuthorClick(post.autorUid)
                }
            }

            // ------------------------------------------
            // FECHA
            // ------------------------------------------

            tvFecha.text = SimpleDateFormat(
                "dd MMM yyyy, HH:mm",
                Locale.getDefault()
            ).format(
                Date(post.obtenerFechaLong())
            )

            // ------------------------------------------
            // TEXTO
            // ------------------------------------------

            tvTexto.text = post.texto

            // ------------------------------------------
            // JUEGO VINCULADO
            // ------------------------------------------

            if (!post.juegoVinculado.isNullOrBlank()) {

                tvJuegoVinculado.visibility = View.VISIBLE

                tvJuegoVinculado.text =
                    "🎮 Juego: ${post.juegoVinculado}"

            } else {

                tvJuegoVinculado.visibility = View.GONE
            }

            // ------------------------------------------
            // IMAGEN DE LA PUBLICACIÓN
            // ------------------------------------------

            if (!post.imagenUrl.isNullOrBlank()) {

                ivImagen.visibility = View.VISIBLE

                ImageLoader.load(
                    ivImagen,
                    post.imagenUrl
                )

            } else {

                ivImagen.visibility = View.GONE
                ivImagen.setImageDrawable(null)
            }

            // ------------------------------------------
            // ME GUSTA
            // ------------------------------------------

            tvLikesCount.text =
                "${post.likesCount} me gusta"

            val yaDioLike =
                currentUid.isNotBlank() &&
                        post.likesArray.contains(currentUid)

            btnLike.text = if (yaDioLike) {
                "❤️ Te gusta"
            } else {
                "🤍 Me gusta"
            }

            btnLike.setOnClickListener {
                onLikeClick(post)
            }

            // ------------------------------------------
            // COMENTARIOS
            // ------------------------------------------

            tvComentariosCount.text =
                post.comentariosCount.toString()

            btnComentarios.setOnClickListener {
                onComentariosClick(post)
            }

            // ------------------------------------------
            // BORRAR PUBLICACIÓN
            // ------------------------------------------

            val esPropio =
                currentUid.isNotBlank() &&
                        currentUid == post.autorUid

            btnBorrar.visibility = if (esPropio) {
                View.VISIBLE
            } else {
                View.GONE
            }

            btnBorrar.setOnClickListener {
                if (esPropio) {
                    onBorrarClick(post)
                }
            }
        }
    }

    // ----------------------------------------------
    // DIFFUTIL
    // ----------------------------------------------

    class PublicacionDiffCallback :
        DiffUtil.ItemCallback<Publicacion>() {

        override fun areItemsTheSame(
            oldItem: Publicacion,
            newItem: Publicacion
        ): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: Publicacion,
            newItem: Publicacion
        ): Boolean {
            return oldItem == newItem
        }
    }
}
