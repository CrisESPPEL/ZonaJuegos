
package com.example.zonajuegos.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Comentario
import com.example.zonajuegos.util.ImageLoader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ComentarioAdapter(
    private val currentUid: String,
    private val onBorrar: (Comentario) -> Unit
) : ListAdapter<Comentario, ComentarioAdapter.Holder>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_comentario, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position), currentUid, onBorrar)
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        private val foto = view.findViewById<ImageView>(R.id.ivFotoComentario)
        private val nombre = view.findViewById<TextView>(R.id.tvNombreComentario)
        private val texto = view.findViewById<TextView>(R.id.tvTextoComentario)
        private val fecha = view.findViewById<TextView>(R.id.tvFechaComentario)
        private val borrar = view.findViewById<ImageButton>(R.id.btnBorrarComentario)

        fun bind(
            comentario: Comentario,
            uid: String,
            onBorrar: (Comentario) -> Unit
        ) {
            nombre.text = comentario.autorNombre.ifBlank { "Jugador" }
            texto.text = comentario.texto

            fecha.text = SimpleDateFormat(
                "dd MMM yyyy, HH:mm",
                Locale.getDefault()
            ).format(Date(comentario.obtenerFechaLong()))

            if (comentario.autorFotoUrl.isNullOrBlank()) {
                foto.setImageResource(R.drawable.ic_launcher_foreground)
            } else {
                ImageLoader.load(foto, comentario.autorFotoUrl)
            }

            val propio = uid.isNotBlank() && uid == comentario.autorUid
            borrar.visibility = if (propio) View.VISIBLE else View.GONE
            borrar.setOnClickListener {
                if (propio) onBorrar(comentario)
            }
        }
    }

    class Diff : DiffUtil.ItemCallback<Comentario>() {
        override fun areItemsTheSame(old: Comentario, new: Comentario) =
            old.id == new.id

        override fun areContentsTheSame(old: Comentario, new: Comentario) =
            old == new
    }
}
