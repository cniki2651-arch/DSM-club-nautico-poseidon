package com.dsm.clubnauticoposeidon.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

/**
 * Detalle individual de cada cargo consolidado en la factura.
 */
data class ItemDesglose(
    var concepto: String = "",
    var categoria: String = "", // "Cuota Social", "Rada / Amarre", "Consumo / Servicio", "Consumo pagado"
    var detalle: String = "",
    var monto: Double = 0.0,

    // ID del documento en "solicitudes_servicios" (vacío para cuota, radas y consumos informativos).
    // Sirve para marcar el consumo como 'facturado' al emitir la factura.
    @get:PropertyName("consumo_id") @set:PropertyName("consumo_id")
    var consumoId: String = "",

    // true = consumo que el socio ya pagó antes de facturar (o cuyo pago está en revisión).
    // Se muestra en la factura como referencia, pero NO suma al total.
    @get:PropertyName("informativo") @set:PropertyName("informativo")
    var informativo: Boolean = false
)

/**
 * Factura mensual unificada que consolida cuota, radas y consumos del socio (HU12).
 * Colección Firestore: "facturas_mensuales"
 */
data class FacturaMensual(
    @DocumentId
    var id: String = "",

    @get:PropertyName("numero_factura") @set:PropertyName("numero_factura")
    var numeroFactura: String = "",            // Ej. "FAC-202611-60749022"

    @get:PropertyName("socio_uid") @set:PropertyName("socio_uid")
    var socioUid: String = "",

    @get:PropertyName("socio_nombre") @set:PropertyName("socio_nombre")
    var socioNombre: String = "",

    @get:PropertyName("socio_dni") @set:PropertyName("socio_dni")
    var socioDni: String = "",

    @get:PropertyName("socio_correo") @set:PropertyName("socio_correo")
    var socioCorreo: String = "",

    var periodo: String = "",                   // "2026-11"

    // Desglose de importes consolidados
    @get:PropertyName("monto_cuota") @set:PropertyName("monto_cuota")
    var montoCuota: Double = 0.0,

    @get:PropertyName("monto_radas") @set:PropertyName("monto_radas")
    var montoRadas: Double = 0.0,

    @get:PropertyName("monto_consumos") @set:PropertyName("monto_consumos")
    var montoConsumos: Double = 0.0,

    // Consumos del periodo que el socio pagó antes de facturar. Solo informativo: no entra en subtotal ni total.
    @get:PropertyName("monto_pagado_anticipado") @set:PropertyName("monto_pagado_anticipado")
    var montoPagadoAnticipado: Double = 0.0,

    var subtotal: Double = 0.0,

    var total: Double = 0.0,

    // El estado de la factura nace obligatoriamente como 'Pendiente'
    var estado: String = "Pendiente",          // "Pendiente", "Pagada", "Vencida"

    @get:PropertyName("fecha_emision") @set:PropertyName("fecha_emision")
    var fechaEmision: Long = System.currentTimeMillis(),

    @get:PropertyName("fecha_vencimiento") @set:PropertyName("fecha_vencimiento")
    var fechaVencimiento: Long = 0L,

    var items: List<ItemDesglose> = emptyList(),

    @get:PropertyName("emitido_por") @set:PropertyName("emitido_por")
    var emitidoPor: String = "Administración"
)