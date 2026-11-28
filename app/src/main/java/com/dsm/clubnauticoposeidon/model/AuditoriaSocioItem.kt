package com.dsm.clubnauticoposeidon.model

/**
 * Modelo ligero de socio para la lista de auditoría.
 */
data class AuditoriaSocioItem(
    val socioId: String = "",
    val nombreCompleto: String = "",
    val dni: String = "",
    val correo: String = "",
    val telefono: String = "",
    val estadoSocio: String = "activo", // "activo" | "baja" | "inactivo"
    val estadoBajaSolicitud: String? = null,
    val tieneTramiteBaja: Boolean = false,
    val totalEmbarcaciones: Int = 0,
    val totalZarpes: Int = 0,
    val fechaRegistro: Long = 0L
)
