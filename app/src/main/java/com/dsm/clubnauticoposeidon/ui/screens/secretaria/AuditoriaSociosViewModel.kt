package com.dsm.clubnauticoposeidon.ui.screens.secretaria

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.AuditoriaSociosRepository
import com.dsm.clubnauticoposeidon.data.repository.AuditoriaSociosRepositoryImpl
import com.dsm.clubnauticoposeidon.model.AuditoriaSocioItem
import com.dsm.clubnauticoposeidon.model.DetalleAuditoriaSocio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuditoriaSociosUiState(
    val socios: List<AuditoriaSocioItem> = emptyList(),
    val sociosFiltrados: List<AuditoriaSocioItem> = emptyList(),
    val busquedaQuery: String = "",
    val filtroEstado: String? = null,
    val isLoading: Boolean = true,
    val cargandoExpediente: Boolean = false,
    val expedienteSeleccionado: DetalleAuditoriaSocio? = null,
    val mensaje: String? = null
)

class AuditoriaSociosViewModel(
    private val repository: AuditoriaSociosRepository = AuditoriaSociosRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuditoriaSociosUiState())
    val uiState: StateFlow<AuditoriaSociosUiState> = _uiState

    init {
        observarSocios()
    }

    private fun observarSocios() {
        viewModelScope.launch {
            repository.observarSociosAuditables()
                .catch { e ->
                    Log.e("AuditoriaSociosVM", "Error al observar socios", e)
                    _uiState.update { it.copy(isLoading = false, mensaje = "Error al cargar socios: ${e.message}") }
                }
                .collect { lista ->
                    _uiState.update { state ->
                        val filtrada = aplicarFiltros(lista, state.filtroEstado, state.busquedaQuery)
                        state.copy(
                            socios = lista,
                            sociosFiltrados = filtrada,
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun onBusquedaChanged(query: String) {
        _uiState.update { state ->
            val filtrada = aplicarFiltros(state.socios, state.filtroEstado, query)
            state.copy(busquedaQuery = query, sociosFiltrados = filtrada)
        }
    }

    fun onFiltroEstadoChanged(filtro: String?) {
        _uiState.update { state ->
            val filtrada = aplicarFiltros(state.socios, filtro, state.busquedaQuery)
            state.copy(filtroEstado = filtro, sociosFiltrados = filtrada)
        }
    }

    private fun aplicarFiltros(
        lista: List<AuditoriaSocioItem>,
        filtro: String?,
        query: String
    ): List<AuditoriaSocioItem> {
        return lista.filter { s ->
            val eClean = s.estadoSocio.trim().lowercase()
            val coincideEstado = when (filtro) {
                null -> true
                "activo" -> (eClean == "activo" || eClean == "aprobado") && s.estadoBajaSolicitud != "aprobado" && s.estadoBajaSolicitud != "finalizado_baja"
                "en_baja" -> s.estadoBajaSolicitud in setOf("pendiente_finanzas", "con_deuda", "pendiente_jefatura")
                "dado_de_baja" -> eClean in setOf("baja", "inactivo") || s.estadoBajaSolicitud in setOf("aprobado", "finalizado_baja")
                else -> true
            }

            val q = query.trim().lowercase()
            val coincideQuery = q.isBlank() ||
                    s.nombreCompleto.lowercase().contains(q) ||
                    s.dni.lowercase().contains(q) ||
                    s.correo.lowercase().contains(q)

            coincideEstado && coincideQuery
        }
    }

    fun abrirExpedienteSocio(socio: AuditoriaSocioItem) {
        _uiState.update { it.copy(cargandoExpediente = true) }
        viewModelScope.launch {
            repository.cargarExpedienteSocio(socio).fold(
                onSuccess = { detalle ->
                    _uiState.update {
                        it.copy(
                            cargandoExpediente = false,
                            expedienteSeleccionado = detalle
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            cargandoExpediente = false,
                            mensaje = "Error al cargar expediente del socio: ${e.message}"
                        )
                    }
                }
            )
        }
    }

    fun cerrarExpediente() {
        _uiState.update { it.copy(expedienteSeleccionado = null) }
    }

    fun mensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }
}
