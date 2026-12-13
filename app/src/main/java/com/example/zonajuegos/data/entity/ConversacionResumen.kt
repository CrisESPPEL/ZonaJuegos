package com.example.zonajuegos.data.entity

data class ConversacionResumen(
    val conversacion: Conversacion,
    val otroUid: String,
    val otroNombre: String,
    val otroFotoUrl: String? = null
)