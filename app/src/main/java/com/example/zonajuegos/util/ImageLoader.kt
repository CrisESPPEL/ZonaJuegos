package com.example.zonajuegos.util

import android.R
import android.app.Activity
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy

/**
 * Singleton encargado de la carga centralizada y optimizada de imágenes en la aplicación.
 *
 * Configura Glide con estrategias avanzadas de caché en disco, redimensionamiento adaptativo
 * para evitar sobrecargar la memoria Heap en la lista RecyclerView y reutilización eficiente de vistas.
 */
object ImageLoader {

    /**
     * Carga una imagen remota o local en el [ImageView] especificado optimizando el consumo de RAM.
     *
     * @param imageView Componente de interfaz de usuario donde se mostrará la imagen.
     * @param source URL remota, ruta local o URI de la imagen a cargar.
     */
    fun load(imageView: ImageView, source: String?) {
        val context = imageView.context
        if (context is Activity && (context.isFinishing || context.isDestroyed)) {
            return
        }

        if (source.isNullOrBlank()) {
            Glide.with(imageView).clear(imageView)
            imageView.setImageResource(R.drawable.ic_menu_gallery)
            return
        }

        Glide.with(imageView)
            .load(source)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .override(500, 500)
            .placeholder(R.drawable.ic_menu_gallery)
            .error(R.drawable.ic_menu_gallery)
            .centerCrop()
            .into(imageView)
    }
}
