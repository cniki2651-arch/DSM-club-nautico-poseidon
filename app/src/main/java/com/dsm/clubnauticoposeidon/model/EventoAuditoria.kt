package com.dsm.clubnauticoposeidon.model

/**
 * Hito o evento en la línea de tiempo del socio.
 */
data class EventoAuditoria(
    val titulo: String,
    val descripcion: String,
    val fecha: Long,
    val tipo: String // "registro" | "zarpe" | "baja" | "info"
)
