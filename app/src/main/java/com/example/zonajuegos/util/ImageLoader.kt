package com.example.zonajuegos.util

import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy

/**
 * Singleton encargado de la carga centralizada y optimizada de imágenes en la aplicación.
 *
 * Utiliza la biblioteca Glide para gestionar operaciones en segundo plano, la memoria caché,
 * la caché en disco y la reutilización eficiente de vistas dentro de componentes como RecyclerView.
 */
object ImageLoader {

    /**
     * Carga una imagen remota o local en el [ImageView] especificado.
     *
     * Si la fuente es nula o está vacía, se limpia la solicitud activa en el [ImageView]
     * y se establece una imagen de marcador de posición por defecto.
     *
     * @param imageView Componente de interfaz de usuario donde se mostrará la imagen.
     * @param source URL remota, ruta local o URI de la imagen a cargar.
     */
    fun load(imageView: ImageView, source: String?) {
        if (source.isNullOrBlank()) {
            Glide.with(imageView).clear(imageView)
            imageView.setImageResource(android.R.drawable.ic_menu_gallery)
            return
        }

        Glide.with(imageView)
            .load(source)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_gallery)
            .centerCrop()
            .into(imageView)
    }
}

