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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.TimeZone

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
        const val DIAS_VENCIMIENTO = 15L

        // Estado del SERVICIO (lo maneja el encargado de mantenimiento)
        private const val ESTADO_ENTREGADO = "entregado"
        private const val ESTADO_FACTURADO = "facturado"

        // Estado del PAGO del consumo (campo "pago"; si no existe se asume por_cobrar)
        const val PAGO_POR_COBRAR = "por_cobrar"
        const val PAGO_POR_CONFIRMAR = "por_confirmar"
        const val PAGO_PAGADO = "pagado"

        private val ZONA_CLUB: ZoneId = ZoneId.of("America/Lima")
    }

    // ───────────────────────── Socios ─────────────────────────

    /**
     * Obtiene todos los socios activos o aprobados del club.
     */
    suspend fun obtenerSocios(): List<UsuarioGestion> = try {
        val snapshot = usuariosRef.get().await()
        snapshot.documents.mapNotNull { doc ->
            if (doc.id == "seed_placeholder") return@mapNotNull null
            try {
                doc.toObject(UsuarioGestion::class.java)?.copy(id = doc.id)
            } catch (_: Exception) {
                null
            }
        }.filter {
            it.rol.equals("socio", ignoreCase = true) ||
                    it.estado.equals("aprobado", ignoreCase = true)
        }.sortedBy { it.nombre.lowercase() }
    } catch (e: Exception) {
        Log.e("FACTURACION_REPO", "Error al obtener socios", e)
        emptyList()
    }

    // ───────────────────────── Consumos ─────────────────────────

    /** Primer instante del mes SIGUIENTE al periodo (límite exclusivo). "2026-11" -> 01/12/2026 00:00 Lima. */
    private fun limiteDelPeriodoMillis(periodo: String): Long =
        YearMonth.parse(periodo).plusMonths(1).atDay(1)
            .atStartOfDay(ZONA_CLUB).toInstant().toEpochMilli()

    /** Lee una fecha que puede estar guardada como Timestamp o como Long. */
    private fun leerFecha(doc: DocumentSnapshot, campo: String): Long? =
        runCatching { doc.getTimestamp(campo)?.toDate()?.time }.getOrNull()
            ?: runCatching { doc.getLong(campo) }.getOrNull()

    private fun fechaDeEntrega(doc: DocumentSnapshot): Long? =
        leerFecha(doc, "fecha_entrega") ?: leerFecha(doc, "fecha_solicitud")

    /** Solo se cobra lo que está por cobrar. 'pagado' y 'por_confirmar' NO entran a la factura. */
    private fun estaPorCobrar(doc: DocumentSnapshot): Boolean {
        val pago = doc.getString("pago").orEmpty().lowercase()
        return pago.isBlank() || pago == PAGO_POR_COBRAR
    }

    /** Primer instante del periodo (límite inferior, inclusivo). */
    private fun inicioDelPeriodoMillis(periodo: String): Long =
        YearMonth.parse(periodo).atDay(1)
            .atStartOfDay(ZONA_CLUB).toInstant().toEpochMilli()

    /** Todos los consumos del socio: se busca por uid y por DNI y se unen sin repetir. */
    private suspend fun consumosDelSocio(socio: UsuarioGestion): List<DocumentSnapshot> {
        val encontrados = mutableMapOf<String, DocumentSnapshot>()

        if (socio.id.isNotBlank()) {
            serviciosRef.whereEqualTo("uid_socio", socio.id).get().await()
                .documents.forEach { encontrados[it.id] = it }
        }
        if (socio.dni.isNotBlank()) {
            serviciosRef.whereEqualTo("dni_socio", socio.dni).get().await()
                .documents.forEach { encontrados[it.id] = it }
        }
        return encontrados.values.toList()
    }

    private fun estaEntregado(doc: DocumentSnapshot): Boolean =
        doc.getString("estado").orEmpty().equals(ESTADO_ENTREGADO, ignoreCase = true)

    /**
     * Consumos que se COBRAN en la factura del [periodo]:
     *  - servicio ENTREGADO por el personal,
     *  - pago por cobrar (no pagado ni pendiente de confirmación),
     *  - entregado como máximo hasta el último día del periodo.
     * Lo entregado en meses anteriores y no facturado también entra (no se pierde ningún cobro).
     */
    private fun consumosPorFacturar(todos: List<DocumentSnapshot>, periodo: String): List<DocumentSnapshot> {
        val limite = limiteDelPeriodoMillis(periodo)
        return todos
            .filter { doc ->
                estaEntregado(doc) &&
                        estaPorCobrar(doc) &&
                        (fechaDeEntrega(doc)?.let { it < limite } ?: true)
            }
            .sortedBy { fechaDeEntrega(it) ?: 0L }
    }

    /**
     * Consumos entregados DENTRO del periodo que el socio ya pagó (o cuyo pago está en revisión).
     * Se muestran en la factura como referencia, pero no se cobran otra vez.
     */
    private fun consumosPagadosDelPeriodo(todos: List<DocumentSnapshot>, periodo: String): List<DocumentSnapshot> {
        val inicio = inicioDelPeriodoMillis(periodo)
        val limite = limiteDelPeriodoMillis(periodo)
        return todos
            .filter { doc ->
                val pago = doc.getString("pago").orEmpty().lowercase()
                estaEntregado(doc) &&
                        (pago == PAGO_PAGADO || pago == PAGO_POR_CONFIRMAR) &&
                        (fechaDeEntrega(doc)?.let { it in inicio until limite } ?: false)
            }
            .sortedBy { fechaDeEntrega(it) ?: 0L }
    }

    // Texto corto de lo pedido + fecha de entrega
    private fun detalleConsumo(doc: DocumentSnapshot): String {
        val lista = (doc.get("items_solicitados") ?: doc.get("items")) as? List<*>
        val items = lista?.mapNotNull { elemento ->
            val mapa = elemento as? Map<*, *> ?: return@mapNotNull null
            val nombre = mapa["nombre"] as? String ?: return@mapNotNull null
            val cantidad = (mapa["cantidad"] as? Number)?.toInt() ?: 1
            if (cantidad > 1) "${cantidad}x $nombre" else nombre
        }.orEmpty()

        val base = if (items.isNotEmpty()) {
            items.joinToString(", ")
        } else {
            doc.getString("descripcion")
                ?: doc.getString("ubicacion_rada")
                ?: doc.getString("modulo")?.replaceFirstChar { it.uppercase() }
                ?: "Consumo registrado"
        }.take(100)

        val fecha = fechaDeEntrega(doc)?.let { millis ->
            val formato = SimpleDateFormat("dd/MM/yyyy", Locale.Builder().setLanguage("es").setRegion("PE").build())
            formato.timeZone = TimeZone.getTimeZone(ZONA_CLUB)
            formato.format(Date(millis))
        }
        return if (fecha != null) "$base · Entregado el $fecha" else base
    }

    // ───────────────────────── Cálculo de la factura ─────────────────────────

    /**
     * Calcula los cargos del mes de un socio:
     * Cuota social + Radas activas + Consumos entregados y por cobrar hasta el fin del periodo.
     * Retorna la factura consolidada con desglose y estado 'Pendiente'.
     */
    suspend fun calcularCargosMes(socio: UsuarioGestion, periodo: String): FacturaMensual {
        require(socio.dni.isNotBlank()) { "El socio ${socio.nombre} no tiene DNI registrado" }

        val itemsDesglose = mutableListOf<ItemDesglose>()

        // 1. Cuota social
        itemsDesglose.add(
            ItemDesglose(
                concepto = "Cuota de Membresía y Mantenimiento",
                categoria = "Cuota Social",
                detalle = "Cuota mensual ordinaria del club (Periodo $periodo)",
                monto = CUOTA_SOCIAL_BASE
            )
        )
        val montoCuota = CUOTA_SOCIAL_BASE

        // 2. Radas / amarres activos
        var montoRadas = 0.0
        try {
            val asignaciones = asignacionesRef
                .whereEqualTo("dni_socio", socio.dni)
                .whereEqualTo("estado", "activa")
                .get()
                .await()

            for (doc in asignaciones.documents) {
                val radaId = doc.getString("rada_asignada") ?: "Rada"
                val matricula = doc.getString("matricula") ?: "Nave"
                montoRadas += COSTO_MENSUAL_RADA

                itemsDesglose.add(
                    ItemDesglose(
                        concepto = "Fondeo y Rada: $radaId",
                        categoria = "Rada / Amarre",
                        detalle = "Embarcación $matricula asignada a rada $radaId",
                        monto = COSTO_MENSUAL_RADA
                    )
                )
            }
        } catch (e: Exception) {
            Log.e("FACTURACION_REPO", "Error al calcular radas para ${socio.dni}", e)
        }

        // 3. Consumos entregados, por cobrar, hasta el fin del periodo
        var montoConsumos = 0.0
        var montoPagadoAnticipado = 0.0
        try {
            val todos = consumosDelSocio(socio)
            for (doc in consumosPorFacturar(todos, periodo)) {
                val totalPagar = (doc.get("total_pagar") as? Number)?.toDouble() ?: 0.0
                if (totalPagar > 0.0) {
                    val modulo = doc.getString("modulo")?.replaceFirstChar { it.uppercase() } ?: "Servicio"
                    montoConsumos += totalPagar

                    itemsDesglose.add(
                        ItemDesglose(
                            concepto = "Consumo: $modulo",
                            categoria = "Consumo / Servicio",
                            detalle = detalleConsumo(doc),
                            monto = totalPagar,
                            consumoId = doc.id // para marcarlo como facturado al emitir
                        )
                    )
                }
            }

            // 3b. Consumos del periodo ya pagados: solo informativos, no suman al total
            for (doc in consumosPagadosDelPeriodo(todos, periodo)) {
                val totalPagar = (doc.get("total_pagar") as? Number)?.toDouble() ?: 0.0
                if (totalPagar > 0.0) {
                    val modulo = doc.getString("modulo")?.replaceFirstChar { it.uppercase() } ?: "Servicio"
                    val enRevision = doc.getString("pago").orEmpty().equals(PAGO_POR_CONFIRMAR, ignoreCase = true)
                    montoPagadoAnticipado += totalPagar

                    itemsDesglose.add(
                        ItemDesglose(
                            concepto = "Consumo: $modulo (${if (enRevision) "pago en revisión" else "pagado"})",
                            categoria = "Consumo pagado",
                            detalle = detalleConsumo(doc),
                            monto = totalPagar,
                            informativo = true // sin consumoId: no se vuelve a tocar al emitir
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("FACTURACION_REPO", "Error al calcular consumos para ${socio.id}", e)
        }

        // 4. Total consolidado
        val total = montoCuota + montoRadas + montoConsumos
        // DNI completo: evita que dos socios compartan número de factura
        val numeroFactura = "FAC-${periodo.replace("-", "")}-${socio.dni}"

        val hoy = System.currentTimeMillis()
        val vencimiento = hoy + (DIAS_VENCIMIENTO * 24 * 60 * 60 * 1000)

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
            montoPagadoAnticipado = montoPagadoAnticipado,
            subtotal = total,
            total = total,
            estado = "Pendiente",
            fechaEmision = hoy,
            fechaVencimiento = vencimiento,
            items = itemsDesglose,
            emitidoPor = "Administración"
        )
    }

    // ───────────────────────── Emisión ─────────────────────────

    /**
     * Guarda la factura y marca como 'facturado' los consumos incluidos, en UNA transacción:
     *  - ID determinístico (dni_periodo): dos emisiones simultáneas no pueden duplicar la factura.
     *  - Antes de escribir se vuelve a leer cada consumo: si mientras tanto el socio lo pagó o quedó
     *    'por_confirmar', se cancela todo y hay que recalcular (así nunca se cobra dos veces).
     */
    suspend fun guardarFactura(factura: FacturaMensual): Result<String> = runCatching {
        require(factura.socioDni.isNotBlank()) { "${factura.socioNombre} no tiene DNI registrado" }

        // Facturas antiguas (con ID aleatorio) también cuentan como duplicado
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

        val docRef = facturasRef.document("${factura.socioDni}_${factura.periodo}")
        val consumoIds = factura.items
            .map { it.consumoId }
            .filter { it.isNotBlank() }
            .distinct()

        try {
            db.runTransaction { tx ->
                // Todas las lecturas primero
                if (tx.get(docRef).exists()) {
                    throw IllegalStateException(
                        "${factura.socioNombre} ya tiene una factura del periodo ${factura.periodo}"
                    )
                }
                val consumos = consumoIds.map { id -> tx.get(serviciosRef.document(id)) }
                consumos.forEach { snap ->
                    val sigueEntregado = snap.getString("estado").orEmpty()
                        .equals(ESTADO_ENTREGADO, ignoreCase = true)
                    if (!snap.exists() || !sigueEntregado || !estaPorCobrar(snap)) {
                        throw IllegalStateException(
                            "Un consumo cambió (pagado o pendiente de confirmación). Recalcula la factura."
                        )
                    }
                }

                // Luego las escrituras
                tx.set(docRef, factura.copy(id = docRef.id))
                consumoIds.forEach { id ->
                    tx.update(
                        serviciosRef.document(id),
                        mapOf(
                            "estado" to ESTADO_FACTURADO,
                            "factura_id" to docRef.id
                        )
                    )
                }
                null
            }.await()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            // Firestore puede envolver la excepción: se busca el mensaje propio
            throw generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<IllegalStateException>()
                .firstOrNull() ?: e
        }

        // Sincronización opcional con Room si hay context
        context?.let { ctx ->
            try {
                AppDatabase.get(ctx).facturaDao().guardarFacturas(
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

    // ───────────────────────── Consultas ─────────────────────────

    /**
     * Observa en tiempo real las facturas de un periodo, o todas si el periodo está vacío.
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
                    if (doc.id == "seed_placeholder") return@mapNotNull null
                    try {
                        doc.toObject(FacturaMensual::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }.orEmpty().sortedByDescending { it.fechaEmision }
            trySend(lista)
        }
        awaitClose { listener.remove() }
    }

    /**
     * Observa las facturas de un socio por DNI (Portal del Socio).
     */
    fun observarFacturasSocio(dni: String): Flow<List<FacturaMensual>> = callbackFlow {
        if (dni.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }

        val listener = facturasRef
            .whereEqualTo("socio_dni", dni)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("FACTURACION_REPO", "Error observando facturas del socio", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    if (doc.id == "seed_placeholder") return@mapNotNull null
                    try {
                        doc.toObject(FacturaMensual::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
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
        require(facturaId.isNotBlank()) { "Factura sin ID" }
        facturasRef.document(facturaId)
            .update("estado", nuevoEstado)
            .await()
    }
}