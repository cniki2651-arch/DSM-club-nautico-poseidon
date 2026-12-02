package com.dsm.clubnauticoposeidon.ui.screens.finanzas

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.FinanzasLiquidacionesRepository
import com.dsm.clubnauticoposeidon.data.repository.FinanzasLiquidacionesRepositoryImpl
import com.dsm.clubnauticoposeidon.model.FacturaMensual
import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FinanzasLiquidacionesUiState(
    val solicitudes: List<SolicitudBajaLiquidacion> = emptyList(),
    val solicitudesFiltradas: List<SolicitudBajaLiquidacion> = emptyList(),
    val busquedaQuery: String = "",
    val filtroEstado: String? = "pendiente_finanzas", // "pendiente_finanzas" | "con_deuda" | "pendiente_jefatura" | null (Todas)
    val isLoading: Boolean = true,
    val cargandoAuditoria: Boolean = false,
    val procesandoId: String? = null,
    val mensaje: String? = null,
    val solicitudValidar: SolicitudBajaLiquidacion? = null,
    val saldoRealAuditoria: Double = 0.0,
    val facturasPendientesAuditoria: List<FacturaMensual> = emptyList(),
    val solicitudDeuda: SolicitudBajaLiquidacion? = null
)

class FinanzasLiquidacionesViewModel(
    private val repository: FinanzasLiquidacionesRepository = FinanzasLiquidacionesRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(FinanzasLiquidacionesUiState())
    val uiState: StateFlow<FinanzasLiquidacionesUiState> = _uiState

    init {
        observarLiquidaciones()
    }

    private fun observarLiquidaciones() {
        viewModelScope.launch {
            repository.observarLiquidacionesFinanzas()
                .catch { e ->
                    Log.e("FinanzasBajasVM", "Error al observar liquidaciones", e)
                    _uiState.update { it.copy(isLoading = false, mensaje = "Error al cargar liquidaciones: ${e.message}") }
                }
                .collect { lista ->
                    _uiState.update { state ->
                        val filtrada = aplicarFiltros(lista, state.filtroEstado, state.busquedaQuery)
                        state.copy(
                            solicitudes = lista,
                            solicitudesFiltradas = filtrada,
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun onBusquedaChanged(query: String) {
        _uiState.update { state ->
            val filtrada = aplicarFiltros(state.solicitudes, state.filtroEstado, query)
            state.copy(busquedaQuery = query, solicitudesFiltradas = filtrada)
        }
    }

    fun onFiltroEstadoChanged(estado: String?) {
        _uiState.update { state ->
            val filtrada = aplicarFiltros(state.solicitudes, estado, state.busquedaQuery)
            state.copy(filtroEstado = estado, solicitudesFiltradas = filtrada)
        }
    }

    private fun aplicarFiltros(
        lista: List<SolicitudBajaLiquidacion>,
        estadoFiltro: String?,
        query: String
    ): List<SolicitudBajaLiquidacion> {
        return lista.filter { s ->
            val eClean = s.estado.trim().lowercase()
            val coincideEstado = when (estadoFiltro) {
                null -> true
                "pendiente_jefatura" -> eClean in setOf("pendiente_jefatura", "aprobado")
                else -> eClean == estadoFiltro
            }
            val q = query.trim().lowercase()
            val coincideQuery = q.isBlank() ||
                    s.socioNombre.lowercase().contains(q) ||
                    s.dni.lowercase().contains(q) ||
                    s.correo.lowercase().contains(q)
            coincideEstado && coincideQuery
        }
    }

    fun abrirDialogoValidar(solicitud: SolicitudBajaLiquidacion) {
        _uiState.update {
            it.copy(
                cargandoAuditoria = true,
                solicitudValidar = solicitud,
                saldoRealAuditoria = 0.0,
                facturasPendientesAuditoria = emptyList()
            )
        }

        viewModelScope.launch {
            try {
                val (saldoReal, facturas) = repository.consultarDeudasRealesSocio(solicitud.socioId, solicitud.dni)
                _uiState.update {
                    it.copy(
                        cargandoAuditoria = false,
                        saldoRealAuditoria = saldoReal,
                        facturasPendientesAuditoria = facturas
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        cargandoAuditoria = false,
                        saldoRealAuditoria = solicitud.saldoPendiente,
                        facturasPendientesAuditoria = emptyList()
                    )
                }
            }
        }
    }

    fun cerrarDialogoValidar() {
        _uiState.update { it.copy(solicitudValidar = null, cargandoAuditoria = false) }
    }

    fun abrirDialogoDeuda(solicitud: SolicitudBajaLiquidacion) {
        _uiState.update { it.copy(solicitudDeuda = solicitud) }
    }

    fun cerrarDialogoDeuda() {
        _uiState.update { it.copy(solicitudDeuda = null) }
    }

    fun mensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }

    fun validarYDerivar(solicitud: SolicitudBajaLiquidacion, montoLiquidacion: Double) {
        _uiState.update { it.copy(procesandoId = solicitud.id, solicitudValidar = null) }

        viewModelScope.launch {
            val emailFinanzas = (repository as? FinanzasLiquidacionesRepositoryImpl)?.currentUserEmail ?: "Finanzas"
            repository.validarYDerivarAJefatura(solicitud.id, montoLiquidacion, emailFinanzas).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            procesandoId = null,
                            mensaje = "Liquidación validada y derivada a Jefatura exitosamente."
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            procesandoId = null,
                            mensaje = "Error al validar liquidación: ${e.message}"
                        )
                    }
                }
            )
        }
    }

    fun registrarDeuda(solicitud: SolicitudBajaLiquidacion, saldoPendiente: Double) {
        if (saldoPendiente <= 0.0) {
            _uiState.update { it.copy(mensaje = "El saldo pendiente debe ser mayor a 0 para registrar deuda") }
            return
        }

        _uiState.update { it.copy(procesandoId = solicitud.id, solicitudDeuda = null, solicitudValidar = null) }

        viewModelScope.launch {
            repository.registrarDeudaFinanzas(solicitud.id, saldoPendiente).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            procesandoId = null,
                            mensaje = "Deuda registrada. Solicitud marcada con deuda pendiente."
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            procesandoId = null,
                            mensaje = "Error al registrar deuda: ${e.message}"
                        )
                    }
                }
            )
        }
    }
}
