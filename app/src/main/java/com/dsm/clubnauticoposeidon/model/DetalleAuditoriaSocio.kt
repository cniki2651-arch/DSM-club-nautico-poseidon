package com.dsm.clubnauticoposeidon.model

import com.dsm.clubnauticoposeidon.ui.screens.zarpe.SolicitudZarpe

/**
 * Expediente integral consolidado para la auditoría de un socio.
 */
data class DetalleAuditoriaSocio(
    val socio: AuditoriaSocioItem,
    val embarcaciones: List<Embarcacion> = emptyList(),
    val ultimoZarpe: SolicitudZarpe? = null,
    val solicitudBaja: SolicitudBajaLiquidacion? = null,
    val lineaTiempoEventos: List<EventoAuditoria> = emptyList()
)
