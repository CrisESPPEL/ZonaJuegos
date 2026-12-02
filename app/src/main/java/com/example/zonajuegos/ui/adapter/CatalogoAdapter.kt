package com.example.zonajuegos.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.zonajuegos.R
import com.example.zonajuegos.data.entity.JuegoCatalogo
import com.example.zonajuegos.util.ImageLoader

/**
 * Adaptador de [RecyclerView] para renderizar elementos de la lista del catálogo online ([JuegoCatalogo]).
 *
 * @property alSeleccionar Callback invocada al hacer clic sobre un elemento del catálogo.
 */
class CatalogoAdapter(
    private val alSeleccionar: (JuegoCatalogo) -> Unit
) : RecyclerView.Adapter<CatalogoAdapter.JuegoViewHolder>() {

    private val juegos = mutableListOf<JuegoCatalogo>()

    /**
     * ViewHolder que mantiene la referencia a los controles de vista de cada ítem del catálogo.
     */
    inner class JuegoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val portada: ImageView = itemView.findViewById(R.id.ivCatalogoPortada)
        private val titulo: TextView = itemView.findViewById(R.id.tvCatalogoTitulo)
        private val descripcion: TextView = itemView.findViewById(R.id.tvCatalogoDescripcion)

        /**
         * Enlaza los datos del modelo [JuegoCatalogo] con las vistas.
         */
        fun enlazar(juego: JuegoCatalogo) {
            titulo.text = juego.titulo
            descripcion.text = listOf(juego.genero, juego.plataforma)
                .filter(String::isNotBlank)
                .joinToString(" · ")
            ImageLoader.load(portada, juego.miniaturaUrl)
            itemView.setOnClickListener { alSeleccionar(juego) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JuegoViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_catalogo, parent, false)
        return JuegoViewHolder(vista)
    }

    override fun onBindViewHolder(holder: JuegoViewHolder, position: Int) {
        holder.enlazar(juegos[position])
    }

    override fun getItemCount(): Int = juegos.size

    /**
     * Reemplaza los elementos actuales de la lista por los proporcionados y notifica el cambio.
     *
     * @param nuevaLista Nueva lista de elementos del catálogo a desplegar.
     */
    fun mostrar(nuevaLista: List<JuegoCatalogo>) {
        juegos.clear()
        juegos.addAll(nuevaLista)
        notifyDataSetChanged()
    }
}

