package com.example.zonajuegos.util

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * Utilidad para aplicar compatibilidad de diseño Edge-to-Edge y respetar de forma adaptativa
 * los insets del sistema (barras de estado y navegación) en las pantallas de la aplicación.
 */
object EdgeToEdgeHelper {

    /**
     * Configura un [View] raíz para ajustar sus márgenes internos en función de las barras del sistema.
     */
    fun applyInsets(rootView: View) {
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(
                left = systemBars.left,
                top = systemBars.top,
                right = systemBars.right,
                bottom = systemBars.bottom
            )
            insets
        }
    }
}
