package com.example.zonajuegos.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.ConversacionResumen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ConversacionAdapter(
    private val onConversacionClick: (ConversacionResumen) -> Unit
) : ListAdapter<
        ConversacionResumen,
        ConversacionAdapter.ConversacionViewHolder
        >(ConversacionDiffCallback()) {

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ConversacionViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_conversacion, parent, false)

        return ConversacionViewHolder(vista)
    }

    override fun onBindViewHolder(
        holder: ConversacionViewHolder,
        position: Int
    ) {
        holder.bind(
            getItem(position),
            onConversacionClick
        )
    }

    class ConversacionViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        private val tvAvatar: TextView =
            itemView.findViewById(R.id.tvAvatarConversacion)

        private val tvNombre: TextView =
            itemView.findViewById(R.id.tvNombreConversacion)

        private val tvFecha: TextView =
            itemView.findViewById(R.id.tvFechaConversacion)

        private val tvUltimoMensaje: TextView =
            itemView.findViewById(R.id.tvUltimoMensajeConversacion)

        fun bind(
            resumen: ConversacionResumen,
            onClick: (ConversacionResumen) -> Unit
        ) {
            tvNombre.text = resumen.otroNombre
            tvAvatar.text = resumen.otroNombre
                .firstOrNull()
                ?.uppercaseChar()
                ?.toString() ?: "U"

            tvUltimoMensaje.text =
                resumen.conversacion.ultimoMensaje.ifBlank {
                    "Sin mensajes"
                }

            tvFecha.text = SimpleDateFormat(
                "HH:mm",
                Locale.getDefault()
            ).format(
                Date(resumen.conversacion.obtenerFechaLong())
            )

            itemView.setOnClickListener {
                onClick(resumen)
            }
        }
    }

    class ConversacionDiffCallback :
        DiffUtil.ItemCallback<ConversacionResumen>() {

        override fun areItemsTheSame(
            oldItem: ConversacionResumen,
            newItem: ConversacionResumen
        ): Boolean {
            return oldItem.conversacion.chatId ==
                    newItem.conversacion.chatId
        }

        override fun areContentsTheSame(
            oldItem: ConversacionResumen,
            newItem: ConversacionResumen
        ): Boolean = oldItem == newItem
    }
}