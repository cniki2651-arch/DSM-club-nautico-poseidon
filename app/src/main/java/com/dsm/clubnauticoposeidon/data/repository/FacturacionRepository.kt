package com.dsm.clubnauticoposeidon.data.repository

import android.content.Context
import android.util.Log
import com.dsm.clubnauticoposeidon.data.local.AppDatabase
import com.dsm.clubnauticoposeidon.data.local.entity.FacturaEntity
import com.dsm.clubnauticoposeidon.model.FacturaMensual
import com.dsm.clubnauticoposeidon.model.ItemDesglose
import com.dsm.clubnauticoposeidon.model.UsuarioGestion
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.UUID

class FacturacionRepository(
    private val context: Context? = null
) {
    private val db = FirebaseFirestore.getInstance()
    private val facturasRef = db.collection("facturas_mensuales")
    private val usuariosRef = db.collection("usuarios")
    private val asignacionesRef = db.collection("asignaciones")
    private val serviciosRef = db.collection("solicitudes_servicios")

    companion object {
        const val CUOTA_SOCIAL_BASE = 450.00
        const val COSTO_MENSUAL_RADA = 250.00

        // Estado de un consumo que ya fue realizado por el personal y aún no se cobra
        private const val ESTADO_ENTREGADO = "entregado"
        private const val ESTADO_FACTURADO = "facturado"
    }

    /**
     * Obtiene todos los socios activos o aprobados del club.
     */
    suspend fun obtenerSocios(): List<UsuarioGestion> = try {
        val snapshot = usuariosRef.get().await()
        snapshot.documents.mapNotNull { doc ->
            val u = doc.toObject(UsuarioGestion::class.java)
            u?.copy(id = doc.id)
        }.filter {
            it.rol.equals("socio", ignoreCase = true) ||
                    it.estado.equals("aprobado", ignoreCase = true)
        }.sortedBy { it.nombre.lowercase() }
    } catch (e: Exception) {
        Log.e("FACTURACION_REPO", "Error al obtener socios", e)
        emptyList()
    }

    /**
     * Consumos del socio que ya fueron ENTREGADOS por el personal y todavía no se facturaron.
     * Los pendientes (servicio aún no realizado) y los ya facturados NO se cobran.
     * Se busca por uid y por DNI, y se unen sin repetir, por si el pedido guardó solo uno de los dos.
     */
    private suspend fun consumosPorFacturar(socio: UsuarioGestion): List<DocumentSnapshot> {
        val encontrados = mutableMapOf<String, DocumentSnapshot>()

        if (socio.id.isNotBlank()) {
            serviciosRef.whereEqualTo("uid_socio", socio.id).get().await()
                .documents.forEach { encontrados[it.id] = it }
        }
        if (socio.dni.isNotBlank()) {
            serviciosRef.whereEqualTo("dni_socio", socio.dni).get().await()
                .documents.forEach { encontrados[it.id] = it }
        }

        return encontrados.values.filter {
            it.getString("estado").orEmpty().equals(ESTADO_ENTREGADO, ignoreCase = true)
        }
    }

    // Texto corto de lo que se pidió (usa los ítems si el pedido los trae)
    private fun detalleConsumo(doc: DocumentSnapshot): String {
        val items = (doc.get("items") as? List<*>)
            ?.mapNotNull { (it as? Map<*, *>)?.get("nombre") as? String }
            .orEmpty()
        if (items.isNotEmpty()) return items.joinToString(", ").take(120)
        return (doc.getString("descripcion") ?: doc.getString("ubicacion_rada") ?: "Consumo registrado").take(120)
    }

    /**
     * Calcula automáticamente los cargos del mes para un socio:
     * Cuota social + Radas asignadas + Consumos ENTREGADOS que aún no se han facturado.
     * Retorna la Factura consolidada con desglose y estado 'Pendiente'.
     */
    suspend fun calcularCargosMes(socio: UsuarioGestion, periodo: String): FacturaMensual {
        val itemsDesglose = mutableListOf<ItemDesglose>()

        // 1. Cargo: Cuota Social Base
        val itemCuota = ItemDesglose(
            concepto = "Cuota de Membresía y Mantenimiento",
            categoria = "Cuota Social",
            detalle = "Cuota mensual ordinaria del club (Periodo $periodo)",
            monto = CUOTA_SOCIAL_BASE
        )
        itemsDesglose.add(itemCuota)
        val montoCuota = CUOTA_SOCIAL_BASE

        // 2. Cargo: Radas / Amarres Activos del Socio
        var montoRadas = 0.0
        try {
            if (socio.dni.isNotBlank()) {
                val asignacionesSnapshot = asignacionesRef
                    .whereEqualTo("dni_socio", socio.dni)
                    .whereEqualTo("estado", "activa")
                    .get()
                    .await()

                for (doc in asignacionesSnapshot.documents) {
                    val radaId = doc.getString("rada_asignada") ?: "Rada"
                    val matricula = doc.getString("matricula") ?: "Nave"
                    val costoRada = COSTO_MENSUAL_RADA
                    montoRadas += costoRada

                    itemsDesglose.add(
                        ItemDesglose(
                            concepto = "Fondeo y Rada: $radaId",
                            categoria = "Rada / Amarre",
                            detalle = "Embarcación $matricula asignada a rada $radaId",
                            monto = costoRada
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("FACTURACION_REPO", "Error al calcular radas para ${socio.dni}", e)
        }

        // 3. Cargo: Consumos de servicios YA REALIZADOS (entregados) y no facturados
        var montoConsumos = 0.0
        try {
            for (doc in consumosPorFacturar(socio)) {
                val totalPagar = (doc.get("total_pagar") as? Number)?.toDouble() ?: 0.0
                if (totalPagar > 0.0) {
                    val modulo = doc.getString("modulo")?.replaceFirstChar { it.uppercase() } ?: "Servicio"
                    montoConsumos += totalPagar

                    itemsDesglose.add(
                        ItemDesglose(
                            concepto = "$modulo: S/. ${String.format(Locale.US, "%.2f", totalPagar)}",
                            categoria = "Consumo / Servicio",
                            detalle = detalleConsumo(doc),
                            monto = totalPagar,
                            consumoId = doc.id // para marcarlo como facturado al emitir
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("FACTURACION_REPO", "Error al calcular consumos para ${socio.id}", e)
        }

        // 4. Suma Total Consolidada
        val total = montoCuota + montoRadas + montoConsumos
        val numeroFactura = "FAC-${periodo.replace("-", "")}-${socio.dni.takeLast(4).ifBlank { UUID.randomUUID().toString().take(4).uppercase() }}"

        // Fecha de vencimiento a 15 días posteriores
        val hoy = System.currentTimeMillis()
        val vencimiento = hoy + (15L * 24 * 60 * 60 * 1000)

        return FacturaMensual(
            numeroFactura = numeroFactura,
            socioUid = socio.id,
            socioNombre = "${socio.nombre} ${socio.apellidos}".trim(),
            socioDni = socio.dni,
            socioCorreo = socio.correo,
            periodo = periodo,
            montoCuota = montoCuota,
            montoRadas = montoRadas,
            montoConsumos = montoConsumos,
            subtotal = total,
            total = total,
            estado = "Pendiente", // La factura nace como 'Pendiente'
            fechaEmision = hoy,
            fechaVencimiento = vencimiento,
            items = itemsDesglose,
            emitidoPor = "Administración"
        )
    }

    /**
     * Guarda la factura y marca como 'facturado' los consumos incluidos, todo en una sola
     * operación atómica: o se hace todo o no se hace nada (así nunca se cobra dos veces).
     * Si el socio ya tiene factura en ese periodo, NO se sobrescribe.
     */
    suspend fun guardarFactura(factura: FacturaMensual): Result<String> = runCatching {
        val existente = facturasRef
            .whereEqualTo("socio_dni", factura.socioDni)
            .whereEqualTo("periodo", factura.periodo)
            .limit(1)
            .get()
            .await()

        if (!existente.isEmpty) {
            throw IllegalStateException(
                "${factura.socioNombre} ya tiene una factura del periodo ${factura.periodo}"
            )
        }

        val docRef = facturasRef.document()
        val facturaAGuardar = factura.copy(id = docRef.id)

        val batch = db.batch()
        batch.set(docRef, facturaAGuardar)
        factura.items
            .map { it.consumoId }
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { consumoId ->
                batch.update(
                    serviciosRef.document(consumoId),
                    mapOf(
                        "estado" to ESTADO_FACTURADO,
                        "factura_id" to docRef.id
                    )
                )
            }
        batch.commit().await()

        // Sincronización opcional con Room si context existe
        context?.let { ctx ->
            try {
                val dbLocal = AppDatabase.get(ctx)
                dbLocal.facturaDao().guardarFacturas(
                    listOf(
                        FacturaEntity(
                            id = docRef.id,
                            socioUid = factura.socioUid,
                            periodo = factura.periodo,
                            total = factura.total,
                            estado = factura.estado,
                            fechaVencimiento = factura.fechaVencimiento
                        )
                    )
                )
            } catch (e: Exception) {
                Log.e("FACTURACION_REPO", "Error al guardar en Room local", e)
            }
        }

        docRef.id
    }

    /**
     * Observa en tiempo real las facturas de un periodo o todas si periodo es nulo/vacío.
     */
    fun observarFacturas(periodo: String = ""): Flow<List<FacturaMensual>> = callbackFlow {
        val query = if (periodo.isNotBlank()) {
            facturasRef.whereEqualTo("periodo", periodo)
        } else {
            facturasRef.orderBy("fecha_emision", Query.Direction.DESCENDING)
        }

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("FACTURACION_REPO", "Error observando facturas", error)
                trySend(emptyList())
                return@addSnapshotListener
            }
            val lista = snapshot?.documents?.mapNotNull { doc ->
                try {
                    doc.toObject(FacturaMensual::class.java)?.apply { id = doc.id }
                } catch (e: Exception) {
                    null
                }
            }.orEmpty().sortedByDescending { it.fechaEmision }
            trySend(lista)
        }
        awaitClose { listener.remove() }
    }

    /**
     * Observa las facturas de un socio específico (para el Portal del Socio).
     */
    fun observarFacturasSocio(dniOuid: String): Flow<List<FacturaMensual>> = callbackFlow {
        if (dniOuid.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }

        val listener = facturasRef
            .whereEqualTo("socio_dni", dniOuid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        doc.toObject(FacturaMensual::class.java)?.apply { id = doc.id }
                    } catch (e: Exception) {
                        null
                    }
                }.orEmpty().sortedByDescending { it.fechaEmision }
                trySend(lista)
            }
        awaitClose { listener.remove() }
    }

    /**
     * Cambia el estado de una factura (ej. 'Pagada', 'Vencida').
     */
    suspend fun cambiarEstado(facturaId: String, nuevoEstado: String): Result<Unit> = runCatching {
        facturasRef.document(facturaId)
            .update("estado", nuevoEstado)
            .await()
    }
}