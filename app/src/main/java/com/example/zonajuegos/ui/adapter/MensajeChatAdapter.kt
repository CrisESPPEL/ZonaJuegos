package com.example.zonajuegos.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.MensajeChat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MensajeChatAdapter(
    private val currentUid: String
) : ListAdapter<MensajeChat, RecyclerView.ViewHolder>(
    MensajeDiffCallback()
) {

    companion object {
        private const val TYPE_PROPIO = 1
        private const val TYPE_AJENO = 2
    }

    override fun getItemViewType(position: Int): Int {
        val mensaje = getItem(position)

        return if (mensaje.emisorUid == currentUid) {
            TYPE_PROPIO
        } else {
            TYPE_AJENO
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)

        return if (viewType == TYPE_PROPIO) {
            val vista = inflater.inflate(
                R.layout.item_mensaje_propio,
                parent,
                false
            )

            MensajePropioViewHolder(vista)
        } else {
            val vista = inflater.inflate(
                R.layout.item_mensaje_ajeno,
                parent,
                false
            )

            MensajeAjenoViewHolder(vista)
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int
    ) {
        val mensaje = getItem(position)

        val hora = SimpleDateFormat(
            "HH:mm",
            Locale.getDefault()
        ).format(Date(mensaje.obtenerFechaLong()))

        when (holder) {
            is MensajePropioViewHolder -> {
                holder.tvTexto.text = mensaje.texto
                holder.tvHora.text = hora
            }

            is MensajeAjenoViewHolder -> {
                holder.tvTexto.text = mensaje.texto
                holder.tvHora.text = hora
            }
        }
    }

    class MensajePropioViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tvTexto: TextView =
            itemView.findViewById(R.id.tvTextoMensajePropio)

        val tvHora: TextView =
            itemView.findViewById(R.id.tvHoraMensajePropio)
    }

    class MensajeAjenoViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tvTexto: TextView =
            itemView.findViewById(R.id.tvTextoMensajeAjeno)

        val tvHora: TextView =
            itemView.findViewById(R.id.tvHoraMensajeAjeno)
    }

    class MensajeDiffCallback :
        DiffUtil.ItemCallback<MensajeChat>() {

        override fun areItemsTheSame(
            oldItem: MensajeChat,
            newItem: MensajeChat
        ): Boolean = oldItem.id == newItem.id

        override fun areContentsTheSame(
            oldItem: MensajeChat,
            newItem: MensajeChat
        ): Boolean = oldItem == newItem
    }
}