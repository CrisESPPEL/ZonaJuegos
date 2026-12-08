package com.example.zonajuegos.util

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import com.example.zonajuegos.R

/**
 * Utilidad profesional para reutilizar dinámicamente un único archivo de forma gráfica [R.drawable.fondo_tarjeta_generica],
 * aplicando colores de fondo y bordes personalizados a las tarjetas sin duplicar archivos XML.
 */
object CardStyler {

    /**
     * Aplica un estilo dinámico de fondo y trazo a una vista a partir de un único recurso genérico.
     */
    fun applyStyle(view: View, solidHex: String, strokeHex: String) {
        val drawable = view.context.getDrawable(R.drawable.fondo_tarjeta_generica)?.mutate() as? GradientDrawable
        drawable?.setColor(Color.parseColor(solidHex))
        drawable?.setStroke(3, Color.parseColor(strokeHex))
        view.background = drawable
    }
}
