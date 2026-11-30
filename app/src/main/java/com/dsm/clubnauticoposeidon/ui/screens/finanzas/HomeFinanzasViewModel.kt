package com.dsm.clubnauticoposeidon.ui.screens.finanzas

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class ResumenFacturacion(
    val totalEmitidas: Int = 0,
    val totalPagadas: Int = 0,
    val totalPendientes: Int = 0,
    val totalVencidas: Int = 0,
    val montoTotalEmitido: Double = 0.0,
    val montoTotalCobrado: Double = 0.0,
    val montoTotalPendiente: Double = 0.0
)

data class NotificacionFactura(
    val id: String = "",
    val numeroFactura: String = "",
    val socioNombre: String = "",
    val total: Double = 0.0,
    val estado: String = "",
    val fechaEmision: Long = 0L
)

class HomeFinanzasViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _nombreUsuario = MutableStateFlow("Cargando...")
    val nombreUsuario: StateFlow<String> = _nombreUsuario

    private val _resumen = MutableStateFlow(ResumenFacturacion())
    val resumen: StateFlow<ResumenFacturacion> = _resumen

    private val _ultimasFacturas = MutableStateFlow<List<NotificacionFactura>>(emptyList())
    val ultimasFacturas: StateFlow<List<NotificacionFactura>> = _ultimasFacturas

    private val _periodoActual = MutableStateFlow("")
    val periodoActual: StateFlow<String> = _periodoActual

    init {
        val periodo = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        _periodoActual.value = periodo
        cargarDatosUsuario()
        escucharResumenFacturas(periodo)
        escucharUltimasFacturas(periodo)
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

    private fun escucharResumenFacturas(periodo: String) {
        db.collection("facturas_mensuales")
            .whereEqualTo("periodo", periodo)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("HomeFinanzasVM", "Error al escuchar facturas", error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    var emitidas = 0
                    var pagadas = 0
                    var pendientes = 0
                    var vencidas = 0
                    var montoEmitido = 0.0
                    var montoCobrado = 0.0
                    var montoPendiente = 0.0

                    for (doc in snapshot.documents) {
                        val estado = doc.getString("estado") ?: "Pendiente"
                        val total = doc.getDouble("total") ?: 0.0
                        emitidas++
                        montoEmitido += total

                        when (estado.lowercase()) {
                            "pagada" -> {
                                pagadas++
                                montoCobrado += total
                            }
                            "pendiente" -> {
                                pendientes++
                                montoPendiente += total
                            }
                            "vencida" -> {
                                vencidas++
                                montoPendiente += total
                            }
                        }
                    }

                    _resumen.value = ResumenFacturacion(
                        totalEmitidas = emitidas,
                        totalPagadas = pagadas,
                        totalPendientes = pendientes,
                        totalVencidas = vencidas,
                        montoTotalEmitido = montoEmitido,
                        montoTotalCobrado = montoCobrado,
                        montoTotalPendiente = montoPendiente
                    )
                }
            }
    }

    private fun escucharUltimasFacturas(periodo: String) {
        db.collection("facturas_mensuales")
            .whereEqualTo("periodo", periodo)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("HomeFinanzasVM", "Error al escuchar últimas facturas", error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val lista = snapshot.documents
                        .sortedByDescending { it.getLong("fecha_emision") ?: 0L }
                        .take(5)
                        .map { doc ->
                            NotificacionFactura(
                                id = doc.id,
                                numeroFactura = doc.getString("numero_factura") ?: "",
                                socioNombre = doc.getString("socio_nombre") ?: "",
                                total = doc.getDouble("total") ?: 0.0,
                                estado = doc.getString("estado") ?: "Pendiente",
                                fechaEmision = doc.getLong("fecha_emision") ?: 0L
                            )
                        }
                    _ultimasFacturas.value = lista
                }
            }
    }

    fun cerrarSesion() {
        auth.signOut()
    }
}
