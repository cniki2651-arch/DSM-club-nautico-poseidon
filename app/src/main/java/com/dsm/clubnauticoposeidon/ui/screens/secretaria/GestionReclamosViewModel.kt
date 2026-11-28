package com.dsm.clubnauticoposeidon.ui.screens.secretaria

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.ReclamosRepository
import com.dsm.clubnauticoposeidon.data.repository.ReclamosRepositoryImpl
import com.dsm.clubnauticoposeidon.model.ReclamoConsulta
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GestionReclamosUiState(
    val reclamos: List<ReclamoConsulta> = emptyList(),
    val reclamosFiltrados: List<ReclamoConsulta> = emptyList(),
    val busquedaQuery: String = "",
    val filtroEstado: String? = null, // null = Todos, "pendiente", "en_revision", "atendido"
    val isLoading: Boolean = true,
    val procesandoId: String? = null,
    val mensaje: String? = null,
    val reclamoResponder: ReclamoConsulta? = null,
    val ticketParaRevision: ReclamoConsulta? = null
)

class GestionReclamosViewModel(
    private val repository: ReclamosRepository = ReclamosRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GestionReclamosUiState())
    val uiState: StateFlow<GestionReclamosUiState> = _uiState

    init {
        observarReclamos()
    }

    private fun observarReclamos() {
        viewModelScope.launch {
            repository.observarTodosReclamos()
                .catch { e ->
                    Log.e("GestionReclamosVM", "Error al observar reclamos", e)
                    _uiState.update { it.copy(isLoading = false, mensaje = "Error al cargar reclamos: ${e.message}") }
                }
                .collect { lista ->
                    _uiState.update { state ->
                        val filtrada = aplicarFiltros(lista, state.filtroEstado, state.busquedaQuery)
                        state.copy(
                            reclamos = lista,
                            reclamosFiltrados = filtrada,
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun onBusquedaChanged(query: String) {
        _uiState.update { state ->
            val filtrada = aplicarFiltros(state.reclamos, state.filtroEstado, query)
            state.copy(busquedaQuery = query, reclamosFiltrados = filtrada)
        }
    }

    fun onFiltroEstadoChanged(estado: String?) {
        _uiState.update { state ->
            val filtrada = aplicarFiltros(state.reclamos, estado, state.busquedaQuery)
            state.copy(filtroEstado = estado, reclamosFiltrados = filtrada)
        }
    }

    private fun aplicarFiltros(
        lista: List<ReclamoConsulta>,
        estado: String?,
        query: String
    ): List<ReclamoConsulta> {
        return lista.filter { r ->
            val coincideEstado = (estado == null || r.estado == estado)
            val q = query.trim().lowercase()
            val coincideQuery = q.isBlank() ||
                    r.socioNombre.lowercase().contains(q) ||
                    r.documento.lowercase().contains(q) ||
                    r.correo.lowercase().contains(q) ||
                    r.asunto.lowercase().contains(q) ||
                    r.categoria.lowercase().contains(q)

            coincideEstado && coincideQuery
        }
    }

    fun abrirDialogoResponder(reclamo: ReclamoConsulta) {
        _uiState.update { it.copy(reclamoResponder = reclamo) }
    }

    fun cerrarDialogoResponder() {
        _uiState.update { it.copy(reclamoResponder = null) }
    }

    fun abrirDialogoRevision(reclamo: ReclamoConsulta) {
        _uiState.update { it.copy(ticketParaRevision = reclamo) }
    }

    fun cerrarDialogoRevision() {
        _uiState.update { it.copy(ticketParaRevision = null) }
    }

    fun confirmarRevision(reclamo: ReclamoConsulta) {
        _uiState.update { it.copy(ticketParaRevision = null) }
        marcarEnRevision(reclamo.id)
    }

    fun mensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }

    fun marcarEnRevision(id: String) {
        _uiState.update { it.copy(procesandoId = id) }
        viewModelScope.launch {
            repository.marcarEnRevision(id).fold(
                onSuccess = {
                    _uiState.update { it.copy(procesandoId = null, mensaje = "Ticket marcado como En Revisión") }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(procesandoId = null, mensaje = "Error: ${e.message}") }
                }
            )
        }
    }

    fun responderReclamo(id: String, respuesta: String) {
        if (respuesta.isBlank()) {
            _uiState.update { it.copy(mensaje = "La respuesta no puede estar vacía") }
            return
        }

        val atendidoPorNombre = repository.currentUserEmail ?: "Secretaría"
        _uiState.update { it.copy(procesandoId = id) }

        viewModelScope.launch {
            repository.responderReclamo(id, respuesta.trim(), atendidoPorNombre).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            procesandoId = null,
                            reclamoResponder = null,
                            mensaje = "Respuesta enviada y ticket atendido con éxito"
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            procesandoId = null,
                            mensaje = "Error al enviar respuesta: ${e.message}"
                        )
                    }
                }
            )
        }
    }
}
