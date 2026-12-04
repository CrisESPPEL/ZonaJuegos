package com.example.zonajuegos.ui.adapter

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.util.ImageLoader

/**
 * Adaptador optimizado de [RecyclerView] encargada de renderizar las tarjetas de juegos de la biblioteca personal ([Videojuego]).
 *
 * Utiliza [ListAdapter] y [DiffUtil] para realizar actualizaciones incrementales eficientes en la interfaz de usuario,
 * evitando parpadeos de imagen y recálculos globales de layout.
 *
 * @property onItemClick Lambda callback invocada al hacer clic sobre una tarjeta.
 */
class VideojuegoAdapter(
    private val onItemClick: (Videojuego) -> Unit
) : ListAdapter<Videojuego, VideojuegoAdapter.VideojuegoViewHolder>(VideojuegoDiffCallback()) {

    /**
     * Callback de [DiffUtil] para comparar elementos y contenidos entre actualizaciones.
     */
    private class VideojuegoDiffCallback : DiffUtil.ItemCallback<Videojuego>() {
        override fun areItemsTheSame(oldItem: Videojuego, newItem: Videojuego): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Videojuego, newItem: Videojuego): Boolean {
            return oldItem == newItem
        }
    }

    /**
     * ViewHolder que mantiene la referencia a los controles de vista de la tarjeta de un juego.
     */
    inner class VideojuegoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val contenedor: View = itemView.findViewById(R.id.contenedorTarjeta)
        val tvTitulo: TextView = itemView.findViewById(R.id.tvTituloItem)
        val tvDescripcion: TextView = itemView.findViewById(R.id.tvDescripcionItem)
        val tvBadgeEstado: TextView = itemView.findViewById(R.id.tvBadgeEstado)
        val tvMeta: TextView = itemView.findViewById(R.id.tvMetaItem)
        val ivPortada: ImageView = itemView.findViewById(R.id.ivPortadaItem)
        val tvIconoGenero: TextView = itemView.findViewById(R.id.tvGeneroIcono)

        init {
            itemView.setOnClickListener {
                val posicion = bindingAdapterPosition
                if (posicion != RecyclerView.NO_POSITION) onItemClick(getItem(posicion))
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VideojuegoViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_videojuego, parent, false)
        return VideojuegoViewHolder(vista)
    }

    override fun onBindViewHolder(holder: VideojuegoViewHolder, position: Int) {
        val juego = getItem(position)
        holder.tvTitulo.text = juego.titulo
        holder.tvDescripcion.text = "${juego.genero} · ${juego.plataforma}"

        // Configuración del badge de estado coloreado
        holder.tvBadgeEstado.text = juego.estado
        holder.tvBadgeEstado.setTextColor(colorParaEstado(juego.estado).toColorInt())

        // Metadatos con indicador visual de logros (trofeo) y partidas registradas
        holder.tvMeta.text = buildList {
            juego.tiempoCompletar?.takeIf(String::isNotBlank)?.let { add("⏱ $it") }
            if (juego.vecesJugado > 0) add("▶ ${juego.vecesJugado} partidas")
            if (juego.tieneLogros || (juego.numeroLogros ?: 0) > 0) {
                val numLogros = juego.numeroLogros?.let { " ($it)" } ?: ""
                add("🏆 Logros$numLogros")
            }
        }.joinToString("   ")
        holder.tvMeta.visibility = if (holder.tvMeta.text.isBlank()) View.GONE else View.VISIBLE

        val portada = juego.imagenUri ?: juego.imagenUrl
        if (portada.isNullOrBlank()) {
            holder.ivPortada.visibility = View.GONE
            holder.tvIconoGenero.visibility = View.VISIBLE
            holder.tvIconoGenero.text = iconoParaGenero(juego.genero)
        } else {
            holder.ivPortada.visibility = View.VISIBLE
            holder.tvIconoGenero.visibility = View.GONE
            holder.ivPortada.contentDescription = "Carátula de ${juego.titulo}"
            ImageLoader.load(holder.ivPortada, portada)
        }

        val colorBorde = colorParaPlataforma(juego.plataforma).toColorInt()
        holder.contenedor.background = GradientDrawable().apply {
            cornerRadius = 24f
            setColor("#232836".toColorInt())
            setStroke(3, colorBorde)
        }
        holder.contenedor.contentDescription =
            "${juego.titulo}, ${juego.genero}, ${juego.plataforma}. Abrir detalles."
    }

    /**
     * Actualiza la lista interna de elementos mediante [DiffUtil].
     *
     * @param nuevos Nueva lista filtrada u ordenada de elementos.
     */
    fun actualizarLista(nuevos: List<Videojuego>) {
        submitList(nuevos)
    }

    /**
     * Asigna el color de acento para el badge según el estado del videojuego.
     */
    private fun colorParaEstado(estado: String): String = when (estado) {
        "Jugando" -> "#10B981"
        "Completado" -> "#06B6D4"
        "Pendiente por jugar" -> "#F59E0B"
        "Todos los logros conseguidos" -> "#8B5CF6"
        "Jugado" -> "#3B82F6"
        else -> "#64748B"
    }

    /**
     * Asigna un icono emoji según la categoría o género del videojuego.
     */
    private fun iconoParaGenero(genero: String): String = when (genero.trim().lowercase()) {
        "aventura", "adventure" -> "🗺️"
        "carreras", "carrera", "racing" -> "🏎️"
        "rol", "rpg", "role-playing", "rol (rpg)" -> "🛡️"
        "deportes", "deporte", "sports" -> "⚽"
        "acción", "accion", "action", "shooter", "shooter (fps)", "shooter (tps)" -> "⚔️"
        "puzles", "puzzle", "puzzle-platformer" -> "🧩"
        "estrategia", "strategy" -> "♟️"
        "simulación", "simulacion", "simulation" -> "🏙️"
        "sandbox", "mundo abierto", "open world" -> "🌄"
        "plataformas", "platformer" -> "🕹️"
        "terror", "horror", "survival horror" -> "👻"
        else -> "🎮"
    }

    /**
     * Retorna el valor hexadecimal de color asociado al grupo de plataforma.
     */
    private fun colorParaPlataforma(plataforma: String): String {
        val nombre = plataforma.lowercase()
        return when {
            "pc" in nombre || "steam" in nombre || "windows" in nombre || "mac" in nombre || "linux" in nombre -> "#777F8A"
            "playstation" in nombre || "play" in nombre || "ps" in nombre || "psp" in nombre || "vita" in nombre -> "#3478F6"
            "xbox" in nombre || "360" in nombre || "series" in nombre -> "#2D9B58"
            "nintendo" in nombre || "switch" in nombre || "wii" in nombre || "ds" in nombre || "gamecube" in nombre || "n64" in nombre || "snes" in nombre || "nes" in nombre || "game boy" in nombre -> "#E11D48"
            else -> "#8B74C8"
        }
    }
}
