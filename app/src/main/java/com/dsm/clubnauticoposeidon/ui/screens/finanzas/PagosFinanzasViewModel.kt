package com.dsm.clubnauticoposeidon.ui.screens.finanzas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.PagosRepository
import com.dsm.clubnauticoposeidon.model.PagoConsumo
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PagosFinanzasUiState(
    val pagos: List<PagoConsumo> = emptyList(),
    val cargando: Boolean = true,
    val procesandoId: String? = null,
    val mensaje: String? = null
)

class PagosFinanzasViewModel(
    private val repo: PagosRepository = PagosRepository()
) : ViewModel() {

    private val _ui = MutableStateFlow(PagosFinanzasUiState())
    val ui: StateFlow<PagosFinanzasUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observarPagosPorConfirmar().collect { lista ->
                _ui.update { it.copy(pagos = lista, cargando = false) }
            }
        }
    }

    /**
     * Las reglas de Firestore exigen que 'resuelto_por' sea el uid de quien resuelve el pago.
     * Si no hay sesión se devuelve vacío y la operación se cancela (no se firma con un valor inventado).
     */
    private fun resueltoPor(): String =
        FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

    fun confirmar(pago: PagoConsumo) =
        resolver(pago.id, "Pago confirmado") { repo.confirmarPago(pago.id, resueltoPor()) }

    fun rechazar(pago: PagoConsumo, motivo: String) =
        resolver(pago.id, "Pago rechazado") { repo.rechazarPago(pago.id, resueltoPor(), motivo) }

    private fun resolver(
        pagoId: String,
        exito: String,
        accion: suspend () -> Result<Unit>
    ) {
        if (_ui.value.procesandoId != null) return // evita doble toque

        if (resueltoPor().isBlank()) {
            _ui.update { it.copy(mensaje = "Tu sesión expiró. Vuelve a iniciar sesión.") }
            return
        }

        _ui.update { it.copy(procesandoId = pagoId) }
        viewModelScope.launch {
            val resultado = accion()
            _ui.update {
                it.copy(
                    procesandoId = null,
                    mensaje = resultado.fold(
                        { exito },
                        { e -> e.message ?: "No se pudo completar la acción" }
                    )
                )
            }
        }
    }

    fun mensajeMostrado() = _ui.update { it.copy(mensaje = null) }
}