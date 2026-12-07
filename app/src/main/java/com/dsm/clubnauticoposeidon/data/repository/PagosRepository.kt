package com.dsm.clubnauticoposeidon.data.repository

import android.util.Log
import com.dsm.clubnauticoposeidon.model.PagoConsumo
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Flujo del pago de consumos:
 *  socio paga      -> pago "por_confirmar" y sus consumos quedan pago = "por_confirmar"
 *  encargado acepta -> pago "confirmado"   y sus consumos pasan a pago = "pagado"
 *  encargado rechaza-> pago "rechazado"    y sus consumos vuelven a "por_cobrar" (entran a la próxima factura)
 * Cada paso es una transacción: o se hace todo o no se hace nada.
 */
class PagosRepository {

    private val db = FirebaseFirestore.getInstance()
    private val pagosRef = db.collection("pagos")
    private val serviciosRef = db.collection("solicitudes_servicios")

    companion object {
        const val ESTADO_POR_CONFIRMAR = "por_confirmar"
        const val ESTADO_CONFIRMADO = "confirmado"
        const val ESTADO_RECHAZADO = "rechazado"
    }

    // Firestore puede envolver la excepción: se busca el mensaje propio
    private fun Throwable.mensajePropio(): Throwable =
        generateSequence<Throwable>(this) { it.cause }
            .filterIsInstance<IllegalStateException>()
            .firstOrNull() ?: this

    private fun String?.estaPorCobrar() =
        isNullOrBlank() || this == FacturacionRepository.PAGO_POR_COBRAR

    /**
     * El socio paga consumos entregados. El monto se calcula aquí con los datos de Firestore,
     * no con el que muestra la pantalla.
     */
    suspend fun registrarPagoConsumos(
        socioUid: String,
        socioDni: String,
        socioNombre: String,
        consumoIds: List<String>,
        metodo: String,
        marca: String,
        ultimos4: String,
        referencia: String
    ): Result<String> = runCatching {
        val ids = consumoIds.distinct()
        require(ids.isNotEmpty()) { "No hay consumos para pagar" }
        val pagoRef = pagosRef.document()

        try {
            db.runTransaction { tx ->
                val snaps = ids.map { tx.get(serviciosRef.document(it)) }
                var monto = 0.0
                snaps.forEach { s ->
                    if (!s.exists() || s.getString("uid_socio") != socioUid) {
                        throw IllegalStateException("Uno de los consumos no corresponde a tu cuenta")
                    }
                    val entregado = s.getString("estado").orEmpty().equals("entregado", ignoreCase = true)
                    if (!entregado || !s.getString("pago").estaPorCobrar()) {
                        throw IllegalStateException("Alguno de los consumos ya fue pagado o está en revisión")
                    }
                    // Un consumo ya incluido en una factura se paga con esa factura, no por separado
                    if (!s.getString("factura_id").isNullOrBlank()) {
                        throw IllegalStateException("Alguno de los consumos ya está incluido en una factura")
                    }
                    monto += (s.get("total_pagar") as? Number)?.toDouble() ?: 0.0
                }
                if (monto <= 0.0) throw IllegalStateException("El monto a pagar no es válido")

                tx.set(
                    pagoRef,
                    PagoConsumo(
                        tipo = "consumo",
                        uidSocio = socioUid,
                        dniSocio = socioDni,
                        socioNombre = socioNombre,
                        consumoIds = ids,
                        monto = monto,
                        metodo = metodo,
                        marca = marca,
                        ultimos4 = ultimos4,
                        referencia = referencia,
                        estado = ESTADO_POR_CONFIRMAR,
                        fechaPago = System.currentTimeMillis()
                    )
                )
                ids.forEach { id ->
                    tx.update(
                        serviciosRef.document(id),
                        mapOf(
                            "pago" to ESTADO_POR_CONFIRMAR,
                            "pago_id" to pagoRef.id,
                            "pago_rechazo" to FieldValue.delete()
                        )
                    )
                }
                null
            }.await()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            throw e.mensajePropio()
        }
        pagoRef.id
    }

    /** Pagos esperando la revisión del encargado, del más antiguo al más reciente. */
    fun observarPagosPorConfirmar(): Flow<List<PagoConsumo>> = callbackFlow {
        val listener = pagosRef
            .whereEqualTo("estado", ESTADO_POR_CONFIRMAR)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("PAGOS_REPO", "Error observando pagos", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    if (doc.id == "seed_placeholder") return@mapNotNull null
                    try {
                        doc.toObject(PagoConsumo::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }.orEmpty().sortedBy { it.fechaPago }
                trySend(lista)
            }
        awaitClose { listener.remove() }
    }

    /** El encargado confirma: el pago queda confirmado y los consumos pasan a 'pagado'. */
    suspend fun confirmarPago(pagoId: String, resueltoPor: String): Result<Unit> = runCatching {
        require(pagoId.isNotBlank()) { "Pago sin ID" }
        val pagoRef = pagosRef.document(pagoId)
        try {
            db.runTransaction { tx ->
                val pago = tx.get(pagoRef)
                if (!pago.exists() || pago.getString("estado") != ESTADO_POR_CONFIRMAR) {
                    throw IllegalStateException("Este pago ya fue resuelto")
                }
                val ids = (pago.get("consumo_ids") as? List<*>).orEmpty().filterIsInstance<String>()
                val consumos = ids.map { tx.get(serviciosRef.document(it)) }
                consumos.forEach { s ->
                    if (!s.exists() || s.getString("pago_id") != pagoId) {
                        throw IllegalStateException("Un consumo de este pago cambió. Revisa el pedido")
                    }
                }

                tx.update(
                    pagoRef,
                    mapOf(
                        "estado" to ESTADO_CONFIRMADO,
                        "resuelto_por" to resueltoPor,
                        "fecha_resolucion" to System.currentTimeMillis()
                    )
                )
                ids.forEach { id ->
                    tx.update(serviciosRef.document(id), mapOf("pago" to FacturacionRepository.PAGO_PAGADO))
                }
                null
            }.await()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            throw e.mensajePropio()
        }
    }

    /** El encargado rechaza: los consumos vuelven a 'por_cobrar' y el socio ve el motivo. */
    suspend fun rechazarPago(pagoId: String, resueltoPor: String, motivo: String): Result<Unit> = runCatching {
        require(pagoId.isNotBlank()) { "Pago sin ID" }
        val motivoFinal = motivo.trim().ifBlank { "Pago no verificado" }
        val pagoRef = pagosRef.document(pagoId)
        try {
            db.runTransaction { tx ->
                val pago = tx.get(pagoRef)
                if (!pago.exists() || pago.getString("estado") != ESTADO_POR_CONFIRMAR) {
                    throw IllegalStateException("Este pago ya fue resuelto")
                }
                val ids = (pago.get("consumo_ids") as? List<*>).orEmpty().filterIsInstance<String>()
                val consumos = ids.map { tx.get(serviciosRef.document(it)) }
                consumos.forEach { s ->
                    if (!s.exists() || s.getString("pago_id") != pagoId) {
                        throw IllegalStateException("Un consumo de este pago cambió. Revisa el pedido")
                    }
                }

                tx.update(
                    pagoRef,
                    mapOf(
                        "estado" to ESTADO_RECHAZADO,
                        "resuelto_por" to resueltoPor,
                        "fecha_resolucion" to System.currentTimeMillis(),
                        "motivo_rechazo" to motivoFinal
                    )
                )
                ids.forEach { id ->
                    tx.update(
                        serviciosRef.document(id),
                        mapOf(
                            "pago" to FacturacionRepository.PAGO_POR_COBRAR,
                            "pago_id" to FieldValue.delete(),
                            "pago_rechazo" to motivoFinal
                        )
                    )
                }
                null
            }.await()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            throw e.mensajePropio()
        }
    }
}