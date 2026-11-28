package com.dsm.clubnauticoposeidon.ui.screens.Socios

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

data class MisReclamosUiState(
    val reclamos: List<ReclamoConsulta> = emptyList(),
    val reclamosFiltrados: List<ReclamoConsulta> = emptyList(),
    val filtroEstado: String? = null, // null = Todos, "pendiente", "en_revision", "atendido"
    val isLoading: Boolean = true,
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val mostrarDialogoNuevo: Boolean = false
)

class MisReclamosViewModel(
    private val repository: ReclamosRepository = ReclamosRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MisReclamosUiState())
    val uiState: StateFlow<MisReclamosUiState> = _uiState

    init {
        cargarReclamosSocio()
    }

    private fun cargarReclamosSocio() {
        val socioId = repository.currentUserId ?: ""
        if (socioId.isBlank()) {
            _uiState.update { it.copy(isLoading = false, mensaje = "No hay sesión de socio activa") }
            return
        }

        viewModelScope.launch {
            repository.observarReclamosSocio(socioId)
                .catch { e ->
                    Log.e("MisReclamosVM", "Error al observar reclamos", e)
                    _uiState.update { it.copy(isLoading = false, mensaje = "Error al cargar consultas: ${e.message}") }
                }
                .collect { lista ->
                    _uiState.update { state ->
                        val filtrada = aplicarFiltros(lista, state.filtroEstado)
                        state.copy(
                            reclamos = lista,
                            reclamosFiltrados = filtrada,
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun onFiltroEstadoChanged(estado: String?) {
        _uiState.update { state ->
            val filtrada = aplicarFiltros(state.reclamos, estado)
            state.copy(filtroEstado = estado, reclamosFiltrados = filtrada)
        }
    }

    private fun aplicarFiltros(lista: List<ReclamoConsulta>, estado: String?): List<ReclamoConsulta> {
        return if (estado == null) lista else lista.filter { it.estado == estado }
    }

    fun abrirDialogoNuevo() {
        _uiState.update { it.copy(mostrarDialogoNuevo = true) }
    }

    fun cerrarDialogoNuevo() {
        _uiState.update { it.copy(mostrarDialogoNuevo = false) }
    }

    fun mensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }

    fun crearReclamoConsulta(
        tipo: String,
        categoria: String,
        asunto: String,
        descripcion: String
    ) {
        if (asunto.isBlank()) {
            _uiState.update { it.copy(mensaje = "Ingresa el asunto de tu consulta o reclamo") }
            return
        }
        if (descripcion.isBlank()) {
            _uiState.update { it.copy(mensaje = "Ingresa una descripción detallada") }
            return
        }

        val socioId = repository.currentUserId ?: ""
        if (socioId.isBlank()) {
            _uiState.update { it.copy(mensaje = "Sesión expirada") }
            return
        }

        _uiState.update { it.copy(guardando = true) }

        viewModelScope.launch {
            try {
                val datosSocio = repository.obtenerDatosSocioActual(socioId)
                val nuevo = ReclamoConsulta(
                    socioId = socioId,
                    socioNombre = datosSocio["nombreCompleto"] ?: "Socio",
                    documento = datosSocio["dni"] ?: "",
                    correo = datosSocio["correo"] ?: "",
                    tipo = tipo,
                    categoria = categoria,
                    asunto = asunto.trim(),
                    descripcion = descripcion.trim(),
                    estado = "pendiente"
                )

                repository.crearReclamoConsulta(nuevo).fold(
                    onSuccess = {
                        _uiState.update {
                            it.copy(
                                guardando = false,
                                mostrarDialogoNuevo = false,
                                mensaje = "Tu consulta o reclamo ha sido enviado con éxito"
                            )
                        }
                    },
                    onFailure = { e ->
                        _uiState.update {
                            it.copy(guardando = false, mensaje = "Error al enviar: ${e.message}")
                        }
                    }
                )
            } catch (e: Exception) {
                _uiState.update { it.copy(guardando = false, mensaje = "Error: ${e.message}") }
            }
        }
    }
}
