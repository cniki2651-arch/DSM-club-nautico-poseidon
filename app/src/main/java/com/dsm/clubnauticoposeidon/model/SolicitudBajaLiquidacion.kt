package com.dsm.clubnauticoposeidon.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

/**
 * Modelo de datos para las solicitudes de baja de socios y liquidaciones de cuenta.
 */
data class SolicitudBajaLiquidacion(
    @DocumentId val id: String = "",
    val socioId: String = "",
    val socioNombre: String = "",
    val dni: String = "",
    val correo: String = "",
    val motivo: String = "",
    @get:PropertyName("fechaSolicitud") @set:PropertyName("fechaSolicitud")
    var fechaSolicitud: Long = System.currentTimeMillis(),
    val estado: String = "pendiente_finanzas", // "pendiente_finanzas" | "con_deuda" | "pendiente_jefatura" | "aprobado" | "observado" | "finalizado_baja"
    val tieneDeuda: Boolean = false,
    val deudaVerificada: Boolean = false,
    val saldoPendiente: Double = 0.0,
    val montoLiquidacion: Double = 0.0,
    val validadoFinanzasPor: String = "",
    val observaciones: String = "",
    val aprobadoJefaturaPor: String = "",
    val fechaAprobacionJefatura: Long = 0L,
    val observacionJefatura: String = ""
)
