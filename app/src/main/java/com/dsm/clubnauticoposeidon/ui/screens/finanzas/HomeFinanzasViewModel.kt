package com.dsm.clubnauticoposeidon.ui.screens.finanzas

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.FacturacionRepository
import com.dsm.clubnauticoposeidon.data.repository.PagosRepository
import com.dsm.clubnauticoposeidon.model.FacturaMensual
import com.dsm.clubnauticoposeidon.ui.screens.facturacion.estadoEfectivo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class ResumenFacturacion(
    val totalEmitidas: Int = 0,
    val totalPagadas: Int = 0,
    val totalPendientes: Int = 0,
    val totalVencidas: Int = 0,
    val montoTotalEmitido: Double = 0.0,
    val montoTotalCobrado: Double = 0.0,
    val montoTotalPendiente: Double = 0.0, // pendientes que aún NO vencen
    val montoTotalVencido: Double = 0.0    // pendientes cuya fecha de vencimiento ya pasó
) {
    /** Lo que falta cobrar: pendiente + vencido. */
    val montoPorCobrar: Double get() = montoTotalPendiente + montoTotalVencido
}

data class NotificacionFactura(
    val id: String = "",
    val numeroFactura: String = "",
    val socioNombre: String = "",
    val total: Double = 0.0,
    val estado: String = "",
    val fechaEmision: Long = 0L
)

/** Pagos de consumos que el socio ya hizo y esperan la aprobación de Finanzas. */
data class ResumenPagosPendientes(
    val cantidad: Int = 0,
    val monto: Double = 0.0
)

class HomeFinanzasViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // Misma fuente de datos que la pantalla de Facturación: así ambas siempre coinciden
    private val facturacionRepository = FacturacionRepository()
    private val pagosRepository = PagosRepository()

    private val _nombreUsuario = MutableStateFlow("Cargando...")
    val nombreUsuario: StateFlow<String> = _nombreUsuario

    private val _resumen = MutableStateFlow(ResumenFacturacion())
    val resumen: StateFlow<ResumenFacturacion> = _resumen

    private val _ultimasFacturas = MutableStateFlow<List<NotificacionFactura>>(emptyList())
    val ultimasFacturas: StateFlow<List<NotificacionFactura>> = _ultimasFacturas

    private val _periodoActual = MutableStateFlow("")
    val periodoActual: StateFlow<String> = _periodoActual

    private val _pagosPendientes = MutableStateFlow(ResumenPagosPendientes())
    val pagosPendientes: StateFlow<ResumenPagosPendientes> = _pagosPendientes

    private val _bajasPendientes = MutableStateFlow(0)
    val bajasPendientes: StateFlow<Int> = _bajasPendientes

    init {
        val periodo = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        _periodoActual.value = periodo
        cargarDatosUsuario()
        observarFacturasDelPeriodo(periodo)
        observarPagosPendientes()
        observarBajasPendientes()
    }

    private fun cargarDatosUsuario() {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("usuarios").document(uid).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val nombre = document.getString("nombre")
                        _nombreUsuario.value = if (!nombre.isNullOrBlank()) nombre else "Finanzas"
                    } else {
                        _nombreUsuario.value = "Finanzas"
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("HomeFinanzasVM", "Error al obtener nombre", e)
                    _nombreUsuario.value = "Finanzas"
                }
        } else {
            _nombreUsuario.value = "Finanzas"
        }
    }

    /**
     * Un solo listener (en lugar de dos) sobre facturas_mensuales del periodo.
     * El flujo se cancela solo al destruirse el ViewModel, así que no queda ningún listener abierto.
     */
    private fun observarFacturasDelPeriodo(periodo: String) {
        viewModelScope.launch {
            facturacionRepository.observarFacturas(periodo).collect { facturas ->
                _resumen.value = calcularResumen(facturas)
                // observarFacturas ya las entrega ordenadas de la más reciente a la más antigua
                _ultimasFacturas.value = facturas.take(5).map { it.aNotificacion() }
            }
        }
    }

    /** Cuenta y suma los pagos en estado "por_confirmar" para el aviso del panel. */
    private fun observarPagosPendientes() {
        viewModelScope.launch {
            pagosRepository.observarPagosPorConfirmar().collect { pagos ->
                _pagosPendientes.value = ResumenPagosPendientes(
                    cantidad = pagos.size,
                    monto = pagos.sumOf { it.monto }
                )
            }
        }
    }

    private fun observarBajasPendientes() {
        viewModelScope.launch {
            db.collection("bajas_liquidaciones")
                .whereEqualTo("estado", "pendiente_finanzas")
                .addSnapshotListener { snap, _ ->
                    _bajasPendientes.value = snap?.size() ?: 0
                }
        }
    }

    private fun calcularResumen(facturas: List<FacturaMensual>): ResumenFacturacion {
        val ahora = System.currentTimeMillis()
        val porEstado = facturas.groupBy { it.estadoEfectivo(ahora) }
        val pagadas = porEstado["Pagada"].orEmpty()
        val vencidas = porEstado["Vencida"].orEmpty()
        val pendientes = porEstado["Pendiente"].orEmpty()

        return ResumenFacturacion(
            totalEmitidas = facturas.size,
            totalPagadas = pagadas.size,
            totalPendientes = pendientes.size,
            totalVencidas = vencidas.size,
            montoTotalEmitido = facturas.sumOf { it.total },
            montoTotalCobrado = pagadas.sumOf { it.total },
            montoTotalPendiente = pendientes.sumOf { it.total },
            montoTotalVencido = vencidas.sumOf { it.total }
        )
    }

    private fun FacturaMensual.aNotificacion() = NotificacionFactura(
        id = id,
        numeroFactura = numeroFactura,
        socioNombre = socioNombre,
        total = total,
        estado = estadoEfectivo(), // Pagada / Vencida / Pendiente reales
        fechaEmision = fechaEmision
    )

    fun cerrarSesion() {
        auth.signOut()
    }
}
