package com.dsm.clubnauticoposeidon.ui.screens.Socios

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.local.AppDatabase
import com.dsm.clubnauticoposeidon.data.repository.PagosRepository
import com.dsm.clubnauticoposeidon.model.FacturaMensual
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ItemPedidoHistorial(
    val nombre: String,
    val cantidad: Int,
    val precioUnitario: Double
)

// Pedido
data class PedidoHistorial(
    val id: String,
    val modulo: String,
    val estado: String,
    val total: Double,
    val fecha: Long,
    val ubicacion: String,
    val items: List<ItemPedidoHistorial>,
    val pendienteDeEnvio: Boolean,
    // Pago del consumo (campos nuevos; vacíos en pedidos antiguos = por cobrar)
    val pago: String = "",
    val pagoId: String = "",
    val pagoRechazo: String = "",
    val facturaId: String = ""
)

private val ESTADOS_CANCELADOS = setOf("cancelado", "cancelada", "rechazado", "rechazada", "anulado", "anulada")

/** Entregado y todavía sin pagar (ni en revisión ni facturado). */
val PedidoHistorial.puedePagar: Boolean
    get() = estado.equals("entregado", ignoreCase = true) &&
            !pendienteDeEnvio &&
            (pago.isBlank() || pago == "por_cobrar")

/**
 * Categoría para los filtros:
 * facturado | pagado | en_revision | por_pagar | cancelado | en_proceso (todo lo que aún no se entregó)
 */
fun PedidoHistorial.categoria(): String = when {
    estado.equals("facturado", ignoreCase = true) -> "facturado"
    pago == "pagado" -> "pagado"
    pago == "por_confirmar" -> "en_revision"
    estado.equals("entregado", ignoreCase = true) -> "por_pagar"
    estado.lowercase() in ESTADOS_CANCELADOS -> "cancelado"
    else -> "en_proceso"
}

class HistorialConsumosViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).consumoDao()
    private val pagosRepo = PagosRepository()

    private val _nube = MutableStateFlow<List<PedidoHistorial>>(emptyList())
    private val _locales = MutableStateFlow<List<PedidoHistorial>>(emptyList())

    // Lista final: pendientes del celular + enviados, sin repetir, del más reciente al más antiguo
    val pedidos: StateFlow<List<PedidoHistorial>> =
        combine(_nube, _locales) { nube, locales ->
            val idsEnNube = nube.map { it.id }.toSet()
            (locales.filter { it.id !in idsEnNube } + nube)
                .sortedByDescending { it.fecha }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _cargando = MutableStateFlow(true)
    val cargando: StateFlow<Boolean> = _cargando

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // Facturas mensuales del socio
    private val _facturas = MutableStateFlow<List<FacturaMensual>>(emptyList())
    val facturas: StateFlow<List<FacturaMensual>> = _facturas

    private val _cargandoFacturas = MutableStateFlow(true)
    val cargandoFacturas: StateFlow<Boolean> = _cargandoFacturas

    private val _errorFacturas = MutableStateFlow<String?>(null)
    val errorFacturas: StateFlow<String?> = _errorFacturas

    // Pago
    private val _pagando = MutableStateFlow(false)
    val pagando: StateFlow<Boolean> = _pagando

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    private var socioDni = ""
    private var socioNombre = ""

    private var registro: ListenerRegistration? = null
    private var registroFacturas: ListenerRegistration? = null

    init {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            _cargando.value = false
            _cargandoFacturas.value = false
            _error.value = "Inicia sesión para ver tu historial"
        } else {
            val db = FirebaseFirestore.getInstance()

            // Datos del socio (se guardan en el registro del pago)
            db.collection("usuarios").document(uid).get().addOnSuccessListener { d ->
                socioDni = d.getString("dni").orEmpty()
                socioNombre = "${d.getString("nombre").orEmpty()} ${d.getString("apellidos").orEmpty()}".trim()
            }

            // 1) SQLite: funciona sin internet y se actualiza solo
            viewModelScope.launch {
                dao.pendientesDe(uid).collect { lista ->
                    _locales.value = lista.map { p ->
                        PedidoHistorial(
                            id = p.id,
                            modulo = p.modulo,
                            estado = p.estado,
                            total = p.total,
                            fecha = p.fecha,
                            ubicacion = p.ubicacion.orEmpty(),
                            items = dao.detalleDe(p.id).map {
                                ItemPedidoHistorial(it.nombre, it.cantidad, it.precioUnitario)
                            },
                            pendienteDeEnvio = true
                        )
                    }
                    _cargando.value = false
                }
            }

            // 2) Firestore: pedidos ya enviados
            registro = db.collection("solicitudes_servicios")
                .whereEqualTo("uid_socio", uid)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, e ->
                    if (e != null) {
                        _error.value = "No se pudo cargar el historial"
                        _cargando.value = false
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        _nube.value = snapshot.documents.map { it.aPedido() }
                        _error.value = null
                        _cargando.value = false
                    }
                }

            // 3) Firestore: facturas mensuales del socio (por uid, igual que sus pedidos)
            registroFacturas = db.collection("facturas_mensuales")
                .whereEqualTo("socio_uid", uid)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        Log.e("HISTORIAL_VM", "Error cargando facturas", e)
                        _errorFacturas.value = "No se pudieron cargar tus facturas"
                        _cargandoFacturas.value = false
                        return@addSnapshotListener
                    }
                    _facturas.value = snapshot?.documents?.mapNotNull { doc ->
                        if (doc.id == "seed_placeholder") return@mapNotNull null
                        runCatching {
                            doc.toObject(FacturaMensual::class.java)?.copy(id = doc.id)
                        }.getOrNull()
                    }.orEmpty().sortedByDescending { it.fechaEmision }
                    _errorFacturas.value = null
                    _cargandoFacturas.value = false
                }
        }
    }

    /**
     * El socio paga consumos entregados. Quedan 'por_confirmar' hasta que el encargado los apruebe.
     * [onTerminado] recibe true si se registró bien.
     */
    fun pagar(
        consumoIds: List<String>,
        metodo: String,
        marca: String,
        ultimos4: String,
        referencia: String,
        onTerminado: (Boolean) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (_pagando.value) return
        viewModelScope.launch {
            _pagando.value = true
            pagosRepo.registrarPagoConsumos(
                socioUid = uid,
                socioDni = socioDni,
                socioNombre = socioNombre,
                consumoIds = consumoIds,
                metodo = metodo,
                marca = marca,
                ultimos4 = ultimos4,
                referencia = referencia
            ).onSuccess {
                _mensaje.value = "Pago registrado. El encargado lo confirmará pronto."
                onTerminado(true)
            }.onFailure {
                _mensaje.value = it.localizedMessage ?: "No se pudo registrar el pago"
                onTerminado(false)
            }
            _pagando.value = false
        }
    }

    fun limpiarMensaje() {
        _mensaje.value = null
    }

    override fun onCleared() {
        registro?.remove()
        registroFacturas?.remove()
        super.onCleared()
    }
}

private fun DocumentSnapshot.aPedido(): PedidoHistorial {
    val fecha = when (val f = get("fecha_solicitud", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)) {
        is Timestamp -> f.toDate().time
        is Number -> f.toLong()
        else -> 0L
    }
    return PedidoHistorial(
        id = id,
        modulo = getString("modulo").orEmpty(),
        estado = getString("estado") ?: "pendiente",
        total = aDouble(get("total_pagar")),
        fecha = fecha,
        ubicacion = getString("ubicacion_rada").orEmpty(),
        items = parsearItems(get("items_solicitados")),
        // true = guardado en el celular y todavía no confirmado por el servidor
        pendienteDeEnvio = metadata.hasPendingWrites(),
        pago = getString("pago").orEmpty(),
        pagoId = getString("pago_id").orEmpty(),
        pagoRechazo = getString("pago_rechazo").orEmpty(),
        facturaId = getString("factura_id").orEmpty()
    )
}

private fun aDouble(valor: Any?): Double = when (valor) {
    is Number -> valor.toDouble()
    is String -> valor.replace("S/", "").trim().toDoubleOrNull() ?: 0.0
    else -> 0.0
}

private fun aInt(valor: Any?): Int = when (valor) {
    is Number -> valor.toInt()
    is String -> valor.trim().toIntOrNull() ?: 1
    else -> 1
}

private fun parsearItems(crudo: Any?): List<ItemPedidoHistorial> {
    val lista = crudo as? List<*> ?: return emptyList()
    val items = mutableListOf<ItemPedidoHistorial>()

    var nombre: String? = null
    var cantidad = 1
    var precio = 0.0

    fun cerrar() {
        nombre?.let { items.add(ItemPedidoHistorial(it, cantidad, precio)) }
        nombre = null
        cantidad = 1
        precio = 0.0
    }

    for (elemento in lista) {
        when (elemento) {
            is Map<*, *> -> {
                cerrar()
                items.add(
                    ItemPedidoHistorial(
                        nombre = elemento["nombre"]?.toString().orEmpty(),
                        cantidad = aInt(elemento["cantidad"]),
                        precioUnitario = aDouble(elemento["precio_unitario"] ?: elemento["precio"])
                    )
                )
            }
            is String -> {
                val i = elemento.indexOf(':')
                if (i > 0) {
                    val clave = elemento.substring(0, i).trim().lowercase()
                    val valor = elemento.substring(i + 1).trim().trim('"').trim()
                    when (clave) {
                        "nombre" -> {
                            cerrar()
                            nombre = valor
                        }
                        "cantidad" -> cantidad = valor.toIntOrNull() ?: 1
                        "precio_unitario", "precio" -> precio = valor.toDoubleOrNull() ?: 0.0
                    }
                }
            }
        }
    }
    cerrar()
    return items
}