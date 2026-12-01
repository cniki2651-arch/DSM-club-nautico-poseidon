package com.dsm.clubnauticoposeidon.ui.screens.Socios

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.local.AppDatabase
import com.dsm.clubnauticoposeidon.data.repository.PagosRepository
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await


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
    val pago: String = "",          // "", por_cobrar, por_confirmar, pagado
    val pagoRechazo: String = ""    // motivo si Finanzas rechazó el último pago
) {
    /** Se puede pagar: entregado, ya en el servidor y sin pago hecho ni en revisión. */
    val puedePagar: Boolean
        get() = !pendienteDeEnvio &&
                estado.equals("entregado", ignoreCase = true) &&
                (pago.isBlank() || pago.equals("por_cobrar", ignoreCase = true))
}



class HistorialConsumosViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).consumoDao()
    private val pagosRepository = PagosRepository()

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

    // ───── Pago de consumos ─────

    private val _seleccionados = MutableStateFlow<Set<String>>(emptySet())
    val seleccionados: StateFlow<Set<String>> = _seleccionados

    private val _enviando = MutableStateFlow(false)
    val enviando: StateFlow<Boolean> = _enviando

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    private var registro: ListenerRegistration? = null

    init {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            _cargando.value = false
            _error.value = "Inicia sesión para ver tu historial"
        } else {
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

            // 2) Firestore: pedidos ya enviados.

            registro = FirebaseFirestore.getInstance()
                .collection("solicitudes_servicios")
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
        }
    }

    // ───────────────────────── Selección ─────────────────────────

    fun alternar(id: String) {
        _seleccionados.value = _seleccionados.value.let { if (id in it) it - id else it + id }
    }

    /** Si ya están todos seleccionados los quita; si no, los selecciona todos. */
    fun alternarTodos(ids: List<String>) {
        _seleccionados.value =
            if (ids.isNotEmpty() && _seleccionados.value.containsAll(ids)) emptySet() else ids.toSet()
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    // ───────────────────────── Pago ─────────────────────────

    /**
     * Registra el pago de los consumos seleccionados. El monto lo calcula PagosRepository con los
     * datos de Firestore. No se recibe ni se guarda el número completo de la tarjeta ni el CVV.
     */
    fun pagar(
        metodo: String,
        marca: String,
        ultimos4: String,
        referencia: String,
        onExito: () -> Unit
    ) {
        if (_enviando.value) return
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            _mensaje.value = "Inicia sesión para pagar"
            return
        }
        // Solo cuentan los seleccionados que siguen siendo pagables
        val ids = pedidos.value
            .filter { it.puedePagar && it.id in _seleccionados.value }
            .map { it.id }
        if (ids.isEmpty()) {
            _mensaje.value = "Selecciona al menos un consumo para pagar"
            return
        }

        _enviando.value = true
        viewModelScope.launch {
            val resultado = runCatching {
                val perfil = FirebaseFirestore.getInstance()
                    .collection("usuarios").document(uid).get().await()
                val dni = perfil.getString("dni").orEmpty()
                check(dni.isNotBlank()) { "Tu perfil no tiene DNI registrado" }
                val nombre = "${perfil.getString("nombre").orEmpty()} ${perfil.getString("apellidos").orEmpty()}"
                    .trim()

                pagosRepository.registrarPagoConsumos(
                    socioUid = uid,
                    socioDni = dni,
                    socioNombre = nombre,
                    consumoIds = ids,
                    metodo = metodo,
                    marca = marca,
                    ultimos4 = ultimos4,
                    referencia = referencia
                ).getOrThrow()
            }
            _enviando.value = false
            resultado
                .onSuccess {
                    _seleccionados.value = emptySet()
                    _mensaje.value = "Pago enviado. Finanzas lo confirmará pronto"
                    onExito()
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _mensaje.value = e.message ?: "No se pudo registrar el pago"
                }
        }
    }

    override fun onCleared() {
        registro?.remove()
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
        pagoRechazo = getString("pago_rechazo").orEmpty()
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