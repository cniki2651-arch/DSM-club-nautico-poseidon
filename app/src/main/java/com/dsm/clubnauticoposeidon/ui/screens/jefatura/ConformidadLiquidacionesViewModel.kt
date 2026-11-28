package com.dsm.clubnauticoposeidon.ui.screens.jefatura

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.JefaturaLiquidacionesRepository
import com.dsm.clubnauticoposeidon.data.repository.JefaturaLiquidacionesRepositoryImpl
import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConformidadLiquidacionesUiState(
    val solicitudes: List<SolicitudBajaLiquidacion> = emptyList(),
    val solicitudesFiltradas: List<SolicitudBajaLiquidacion> = emptyList(),
    val busquedaQuery: String = "",
    val filtroEstado: String? = "pendiente_jefatura",
    val isLoading: Boolean = true,
    val procesandoId: String? = null,
    val mensaje: String? = null,
    val solicitudObservar: SolicitudBajaLiquidacion? = null,
    val solicitudAConfirmar: SolicitudBajaLiquidacion? = null
)

class ConformidadLiquidacionesViewModel(
    private val repository: JefaturaLiquidacionesRepository = JefaturaLiquidacionesRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConformidadLiquidacionesUiState())
    val uiState: StateFlow<ConformidadLiquidacionesUiState> = _uiState

    init {
        observarLiquidaciones()
    }

    private fun observarLiquidaciones() {
        viewModelScope.launch {
            repository.observarLiquidacionesJefatura()
                .catch { e ->
                    Log.e("ConformidadVM", "Error al observar liquidaciones", e)
                    _uiState.update { it.copy(isLoading = false, mensaje = "Error al cargar datos: ${e.message}") }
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
        estado: String?,
        query: String
    ): List<SolicitudBajaLiquidacion> {
        return lista.filter { s ->
            val coincideEstado = (estado == null || s.estado == estado)
            val queryLower = query.trim().lowercase()
            val coincideQuery = queryLower.isBlank() ||
                    s.socioNombre.lowercase().contains(queryLower) ||
                    s.dni.lowercase().contains(queryLower) ||
                    s.correo.lowercase().contains(queryLower)
            coincideEstado && coincideQuery
        }
    }

    fun abrirDialogoObservar(solicitud: SolicitudBajaLiquidacion) {
        _uiState.update { it.copy(solicitudObservar = solicitud) }
    }

    fun cerrarDialogoObservar() {
        _uiState.update { it.copy(solicitudObservar = null) }
    }

    fun abrirDialogoConfirmar(solicitud: SolicitudBajaLiquidacion) {
        if (solicitud.tieneDeuda || solicitud.saldoPendiente > 0.0) {
            _uiState.update { it.copy(mensaje = "Operación denegada: El socio registra deudas pendientes de pago.") }
            return
        }
        _uiState.update { it.copy(solicitudAConfirmar = solicitud) }
    }

    fun cerrarDialogoConfirmar() {
        _uiState.update { it.copy(solicitudAConfirmar = null) }
    }

    fun mensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }

    fun darConformidad(solicitud: SolicitudBajaLiquidacion, jefeEmailNombre: String = "") {
        if (solicitud.tieneDeuda || solicitud.saldoPendiente > 0.0) {
            _uiState.update {
                it.copy(
                    solicitudAConfirmar = null,
                    mensaje = "Operación denegada: El socio registra deudas pendientes de pago."
                )
            }
            return
        }

        _uiState.update { it.copy(procesandoId = solicitud.id, solicitudAConfirmar = null) }

        viewModelScope.launch {
            repository.darConformidadBaja(solicitud, jefeEmailNombre).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            procesandoId = null,
                            mensaje = "Conformidad otorgada. Estado del socio actualizado a baja definitiva."
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            procesandoId = null,
                            mensaje = "Error al dar conformidad: ${e.message}"
                        )
                    }
                }
            )
        }
    }

    fun observarLiquidacion(solicitud: SolicitudBajaLiquidacion, observacion: String) {
        if (observacion.isBlank()) {
            _uiState.update { it.copy(mensaje = "Indica el motivo de la observación para la baja") }
            return
        }

        _uiState.update { it.copy(procesandoId = solicitud.id) }

        viewModelScope.launch {
            repository.observarLiquidacion(solicitud.id, observacion.trim()).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            procesandoId = null,
                            solicitudObservar = null,
                            mensaje = "Solicitud observada por Jefatura"
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            procesandoId = null,
                            mensaje = "Error al registrar observación: ${e.message}"
                        )
                    }
                }
            )
        }
    }
}
