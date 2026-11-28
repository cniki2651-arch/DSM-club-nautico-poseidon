package com.dsm.clubnauticoposeidon.ui.screens.secretaria

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.SecretariaBajasRepository
import com.dsm.clubnauticoposeidon.data.repository.SecretariaBajasRepositoryImpl
import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import com.dsm.clubnauticoposeidon.model.UsuarioGestion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class BajasLiquidacionesUiState(
    val solicitudes: List<SolicitudBajaLiquidacion> = emptyList(),
    val solicitudesFiltradas: List<SolicitudBajaLiquidacion> = emptyList(),
    val busquedaQuery: String = "",
    val filtroEstado: String? = null,
    val isLoading: Boolean = true,
    val guardando: Boolean = false,
    val verificandoDeudaId: String? = null,
    val mensaje: String? = null,
    val mostrarDialogoNuevaBaja: Boolean = false,
    val sociosSugeridos: List<UsuarioGestion> = emptyList(),
    val socioSeleccionado: UsuarioGestion? = null
)

class BajasLiquidacionesViewModel(
    private val repository: SecretariaBajasRepository = SecretariaBajasRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(BajasLiquidacionesUiState())
    val uiState: StateFlow<BajasLiquidacionesUiState> = _uiState

    init {
        observarSolicitudes()
    }

    private fun observarSolicitudes() {
        viewModelScope.launch {
            repository.observarSolicitudesBaja()
                .catch { e ->
                    Log.e("BajasVM", "Error al observar solicitudes de baja", e)
                    _uiState.update { it.copy(isLoading = false, mensaje = "Error al cargar solicitudes: ${e.message}") }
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
                "aprobado", "finalizado_baja" -> eClean in setOf("aprobado", "finalizado", "finalizado_baja")
                "pendiente_finanzas" -> eClean in setOf("pendiente_finanzas", "sin_deuda_pend_finanzas")
                else -> eClean == estadoFiltro
            }
            val queryLower = query.trim().lowercase()
            val coincideQuery = queryLower.isBlank() ||
                    s.socioNombre.lowercase().contains(queryLower) ||
                    s.dni.lowercase().contains(queryLower) ||
                    s.correo.lowercase().contains(queryLower)
            coincideEstado && coincideQuery
        }
    }

    fun abrirDialogoNuevaBaja() {
        _uiState.update {
            it.copy(
                mostrarDialogoNuevaBaja = true,
                socioSeleccionado = null,
                sociosSugeridos = emptyList()
            )
        }
    }

    fun cerrarDialogo() {
        _uiState.update {
            it.copy(
                mostrarDialogoNuevaBaja = false,
                socioSeleccionado = null,
                sociosSugeridos = emptyList()
            )
        }
    }

    fun mensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }

    fun buscarSociosParaBaja(query: String) {
        if (query.isBlank()) {
            _uiState.update { it.copy(sociosSugeridos = emptyList()) }
            return
        }
        viewModelScope.launch {
            val lista = repository.buscarSocios(query)
            _uiState.update { it.copy(sociosSugeridos = lista) }
        }
    }

    fun seleccionarSocioParaBaja(socio: UsuarioGestion) {
        _uiState.update {
            it.copy(
                socioSeleccionado = socio,
                sociosSugeridos = emptyList()
            )
        }
    }

    fun limpiarSocioSeleccionado() {
        _uiState.update {
            it.copy(
                socioSeleccionado = null,
                sociosSugeridos = emptyList()
            )
        }
    }

    fun registrarNuevaBaja(
        dni: String,
        nombreCompleto: String,
        correo: String,
        motivo: String,
        observaciones: String,
        socioId: String = ""
    ) {
        if (dni.isBlank()) {
            _uiState.update { it.copy(mensaje = "Ingresa el documento del socio (DNI / PASS / CE)") }
            return
        }
        if (nombreCompleto.isBlank()) {
            _uiState.update { it.copy(mensaje = "Ingresa el nombre del socio") }
            return
        }
        if (motivo.isBlank()) {
            _uiState.update { it.copy(mensaje = "Indica el motivo de la baja del socio") }
            return
        }

        _uiState.update { it.copy(guardando = true) }

        viewModelScope.launch {
            val solicitud = SolicitudBajaLiquidacion(
                socioId = socioId,
                dni = dni.trim(),
                socioNombre = nombreCompleto.trim(),
                correo = correo.trim().lowercase(),
                motivo = motivo.trim(),
                observaciones = observaciones.trim(),
                estado = "pendiente_finanzas" // Flujo: inicio en pendiente de revisión de Finanzas
            )

            repository.crearSolicitudBaja(solicitud).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            mostrarDialogoNuevaBaja = false,
                            socioSeleccionado = null,
                            sociosSugeridos = emptyList(),
                            mensaje = "Solicitud de baja registrada y enviada a Finanzas"
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            mensaje = "Error al registrar solicitud: ${e.message}"
                        )
                    }
                }
            )
        }
    }

    fun verificarDeudasSocio(solicitud: SolicitudBajaLiquidacion) {
        _uiState.update { it.copy(verificandoDeudaId = solicitud.id) }

        viewModelScope.launch {
            try {
                val (tieneDeuda, saldoPendiente) = repository.verificarDeudaSocio(solicitud.dni)
                val nuevoEstado = if (tieneDeuda) "con_deuda" else "pendiente_finanzas"

                repository.actualizarEstadoDeuda(
                    solicitudId = solicitud.id,
                    tieneDeuda = tieneDeuda,
                    deudaVerificada = !tieneDeuda,
                    saldoPendiente = if (tieneDeuda) saldoPendiente else 0.0,
                    nuevoEstado = nuevoEstado
                ).fold(
                    onSuccess = {
                        val msg = if (tieneDeuda) {
                            val saldoStr = String.format(Locale.US, "%.2f", saldoPendiente)
                            "Socio cuenta con deudas pendientes (S/ $saldoStr). Pase a Jefatura bloqueado."
                        } else {
                            "Deudas verificadas: Sin saldo pendiente. Solicitud en cola para Finanzas."
                        }
                        _uiState.update { it.copy(verificandoDeudaId = null, mensaje = msg) }
                    },
                    onFailure = { e ->
                        _uiState.update { it.copy(verificandoDeudaId = null, mensaje = "Error al actualizar estado: ${e.message}") }
                    }
                )
            } catch (e: Exception) {
                _uiState.update { it.copy(verificandoDeudaId = null, mensaje = "Error al verificar deudas: ${e.message}") }
            }
        }
    }
}
