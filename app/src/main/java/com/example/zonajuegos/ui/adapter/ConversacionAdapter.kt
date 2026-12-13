package com.example.zonajuegos.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Conversacion
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adaptador de [RecyclerView] para renderizar la lista de conversaciones activas (Ampliación R15).
 */
class ConversacionAdapter(
    private val onConversacionClick: (Conversacion, String) -> Unit
) : ListAdapter<Conversacion, ConversacionAdapter.ConversacionViewHolder>(ConversacionDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConversacionViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_conversacion, parent, false)
        return ConversacionViewHolder(vista)
    }

    override fun onBindViewHolder(holder: ConversacionViewHolder, position: Int) {
        val conversacion = getItem(position)
        holder.bind(conversacion, onConversacionClick)
    }

    class ConversacionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvAvatar: TextView = itemView.findViewById(R.id.tvAvatarConversacion)
        private val tvNombre: TextView = itemView.findViewById(R.id.tvNombreConversacion)
        private val tvFecha: TextView = itemView.findViewById(R.id.tvFechaConversacion)
        private val tvUltimoMensaje: TextView = itemView.findViewById(R.id.tvUltimoMensajeConversacion)

        fun bind(conversacion: Conversacion, onConversacionClick: (Conversacion, String) -> Unit) {
            val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
            val targetUid = conversacion.participantes.find { it != myUid } ?: ""

            tvUltimoMensaje.text = conversacion.ultimoMensaje.ifBlank { "Sin mensajes" }
            val horaFormateada = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(conversacion.obtenerFechaLong()))
            tvFecha.text = horaFormateada

            var targetNombre = "Jugador"
            tvNombre.text = targetNombre
            tvAvatar.text = "U"

            if (targetUid.isNotBlank()) {
                FirebaseFirestore.getInstance().collection("usuarios")
                    .document(targetUid)
                    .get()
                    .addOnSuccessListener { doc ->
                        if (doc.exists()) {
                            targetNombre = doc.getString("nombre") ?: "Jugador"
                            tvNombre.text = targetNombre
                            tvAvatar.text = targetNombre.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
                        }
                    }
            }

            itemView.setOnClickListener {
                onConversacionClick(conversacion, targetNombre)
            }
        }
    }

    class ConversacionDiffCallback : DiffUtil.ItemCallback<Conversacion>() {
        override fun areItemsTheSame(oldItem: Conversacion, newItem: Conversacion): Boolean = oldItem.chatId == newItem.chatId
        override fun areContentsTheSame(oldItem: Conversacion, newItem: Conversacion): Boolean = oldItem == newItem
    }
}
