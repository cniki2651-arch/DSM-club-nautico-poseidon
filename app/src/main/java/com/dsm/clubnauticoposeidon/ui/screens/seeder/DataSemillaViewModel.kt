package com.dsm.clubnauticoposeidon.ui.screens.seeder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.DatabaseSeederRepository
import com.dsm.clubnauticoposeidon.data.repository.DatabaseSeederRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DataSemillaUiState(
    val isLoading: Boolean = false,
    val mostrarDialogoConfirmar: Boolean = false,
    val resumenCarga: Map<String, Int>? = null,
    val mensaje: String? = null,
    val ultimaCargaExito: Long = 0L
)

class DataSemillaViewModel(
    private val repository: DatabaseSeederRepository = DatabaseSeederRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DataSemillaUiState())
    val uiState: StateFlow<DataSemillaUiState> = _uiState

    fun abrirDialogoConfirmar() {
        _uiState.update { it.copy(mostrarDialogoConfirmar = true) }
    }

    fun cerrarDialogoConfirmar() {
        _uiState.update { it.copy(mostrarDialogoConfirmar = false) }
    }

    fun mensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }

    fun ejecutarSeeder() {
        _uiState.update { it.copy(isLoading = true, mostrarDialogoConfirmar = false, mensaje = null) }

        viewModelScope.launch {
            repository.ejecutarSeeder().fold(
                onSuccess = { conteo ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            resumenCarga = conteo,
                            ultimaCargaExito = System.currentTimeMillis(),
                            mensaje = "Data semilla cargada e indexada en Firestore con éxito."
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            mensaje = "Error al poblar base de datos: ${e.message}"
                        )
                    }
                }
            )
        }
    }
}
