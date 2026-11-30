package com.dsm.clubnauticoposeidon.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

/**
 * Pago de uno o varios consumos hecho por el socio. Colección Firestore: "pagos".
 * Nunca se guarda el número completo de la tarjeta ni el CVV: solo marca y últimos 4 dígitos.
 */
data class PagoConsumo(
    @DocumentId
    var id: String = "",

    var tipo: String = "consumo",                 // más adelante también "factura"

    @get:PropertyName("uid_socio") @set:PropertyName("uid_socio")
    var uidSocio: String = "",

    @get:PropertyName("dni_socio") @set:PropertyName("dni_socio")
    var dniSocio: String = "",

    @get:PropertyName("socio_nombre") @set:PropertyName("socio_nombre")
    var socioNombre: String = "",

    @get:PropertyName("consumo_ids") @set:PropertyName("consumo_ids")
    var consumoIds: List<String> = emptyList(),

    var monto: Double = 0.0,

    var metodo: String = "",                      // tarjeta | yape | plin | transferencia
    var marca: String = "",                       // Visa, Mastercard... (solo tarjeta)
    var ultimos4: String = "",                    // solo tarjeta
    var referencia: String = "",                  // número de operación (yape, plin, transferencia)

    var estado: String = "por_confirmar",         // por_confirmar | confirmado | rechazado

    @get:PropertyName("fecha_pago") @set:PropertyName("fecha_pago")
    var fechaPago: Long = System.currentTimeMillis(),

    @get:PropertyName("resuelto_por") @set:PropertyName("resuelto_por")
    var resueltoPor: String = "",

    @get:PropertyName("fecha_resolucion") @set:PropertyName("fecha_resolucion")
    var fechaResolucion: Long = 0L,

    @get:PropertyName("motivo_rechazo") @set:PropertyName("motivo_rechazo")
    var motivoRechazo: String = ""
)