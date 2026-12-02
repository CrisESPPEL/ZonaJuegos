package com.example.zonajuegos.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidad de Room que representa una copia persistida localmente de un videojuego del catálogo FreeToGame.
 *
 * Funciona como caché local del catálogo en línea para permitir la navegación sin conexión.
 * Se mantiene desacoplada de la entidad [Videojuego], la cual representa la biblioteca personal del usuario.
 *
 * @property id Identificador único proporcionado por la API remota de FreeToGame.
 * @property titulo Nombre comercial del videojuego.
 * @property resumen Breve descripción introductoria del juego.
 * @property descripcion Explicación detallada o ficha del juego.
 * @property genero Categoría o género principal del juego (p. ej. MMORPG, Shooter).
 * @property plataforma Plataforma de destino devuelta por la API (p. ej. PC (Windows), Web Browser).
 * @property miniaturaUrl URL de la imagen de portada o miniatura.
 * @property imagenesJson Cadena JSON que contiene la lista de capturas de pantalla asociadas.
 * @property desarrollador Estudio o entidad responsable del desarrollo.
 * @property editor Empresa distribuidora o editora del título.
 * @property fechaLanzamiento Fecha original de publicación del juego.
 * @property urlJuego Enlace web a la ficha oficial o página de destino del juego.
 * @property requisitosMinimos Cadena JSON con los requerimientos mínimos de sistema.
 * @property actualizadoEn Marca temporal (timestamp en ms) en la que se sincronizó la caché.
 */
@Entity(tableName = "catalogo_juegos")
data class JuegoCatalogo(
    @PrimaryKey val id: Int,
    val titulo: String,
    val resumen: String,
    val descripcion: String,
    val genero: String,
    val plataforma: String,
    val miniaturaUrl: String?,
    val imagenesJson: String,
    val desarrollador: String,
    val editor: String,
    val fechaLanzamiento: String,
    val urlJuego: String,
    val requisitosMinimos: String,
    val actualizadoEn: Long = System.currentTimeMillis()
)

