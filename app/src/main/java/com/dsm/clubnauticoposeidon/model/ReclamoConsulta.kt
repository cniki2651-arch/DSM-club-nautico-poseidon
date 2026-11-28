package com.dsm.clubnauticoposeidon.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

/**
 * Modelo de datos para Reclamos y Consultas enviados por los socios.
 */
data class ReclamoConsulta(
    @DocumentId val id: String = "",
    val socioId: String = "",
    val socioNombre: String = "",
    val documento: String = "",
    val correo: String = "",
    val tipo: String = "Consulta", // "Reclamo" o "Consulta"
    val categoria: String = "Atención y Secretaría", // "Atención y Secretaría" | "Facturación y Cuotas" | "Servicios del Club" | "Instalaciones" | "Otro"
    val asunto: String = "",
    val descripcion: String = "",
    val estado: String = "pendiente", // "pendiente" | "en_revision" | "atendido"
    @get:PropertyName("fechaCreacion") @set:PropertyName("fechaCreacion")
    var fechaCreacion: Long = System.currentTimeMillis(),
    val respuestaSecretaria: String = "",
    val atendidoPor: String = "",
    val fechaRespuesta: Long = 0L
)
