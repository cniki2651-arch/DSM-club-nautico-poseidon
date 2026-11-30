package com.dsm.clubnauticoposeidon.ui.screens.facturacion

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.FacturacionRepository
import com.dsm.clubnauticoposeidon.model.FacturaMensual
import com.dsm.clubnauticoposeidon.model.UsuarioGestion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class ConsolidacionFacturacionUiState(
    val socios: List<UsuarioGestion> = emptyList(),
    val socioSeleccionado: UsuarioGestion? = null,
    val periodoSeleccionado: String = "",       // Ej. "2026-11"
    val facturaCalculada: FacturaMensual? = null,
    val calculando: Boolean = false,
    val emitiendo: Boolean = false,
    val facturasEmitidas: List<FacturaMensual> = emptyList(),
    val cargandoFacturas: Boolean = false,
    val cargandoSocios: Boolean = false,
    val mensajeExito: String? = null,
    val mensajeError: String? = null,
    val facturaParaDetalleModal: FacturaMensual? = null
)

class ConsolidacionFacturacionViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = FacturacionRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(ConsolidacionFacturacionUiState())
    val uiState: StateFlow<ConsolidacionFacturacionUiState> = _uiState.asStateFlow()

    init {
        // Inicializar con el periodo actual ("YYYY-MM")
        val periodoActual = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        _uiState.update { it.copy(periodoSeleccionado = periodoActual) }

        cargarSocios()
        observarFacturasDelPeriodo(periodoActual)
    }

    fun cargarSocios() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargandoSocios = true) }
            val lista = repository.obtenerSocios()
            _uiState.update {
                it.copy(
                    socios = lista,
                    socioSeleccionado = it.socioSeleccionado ?: lista.firstOrNull(),
                    cargandoSocios = false
                )
            }
            // Calcular automáticamente para el primer socio si existe
            _uiState.value.socioSeleccionado?.let { socio ->
                calcularCargosSocio(socio, _uiState.value.periodoSeleccionado)
            }
        }
    }

    private fun observarFacturasDelPeriodo(periodo: String) {
        _uiState.update { it.copy(cargandoFacturas = true) }
        viewModelScope.launch {
            repository.observarFacturas(periodo).collect { facturas ->
                _uiState.update {
                    it.copy(
                        facturasEmitidas = facturas,
                        cargandoFacturas = false
                    )
                }
            }
        }
    }

    fun cambiarPeriodo(nuevoPeriodo: String) {
        _uiState.update { it.copy(periodoSeleccionado = nuevoPeriodo) }
        observarFacturasDelPeriodo(nuevoPeriodo)
        _uiState.value.socioSeleccionado?.let { socio ->
            calcularCargosSocio(socio, nuevoPeriodo)
        }
    }

    fun seleccionarSocio(socio: UsuarioGestion) {
        _uiState.update { it.copy(socioSeleccionado = socio) }
        calcularCargosSocio(socio, _uiState.value.periodoSeleccionado)
    }

    /**
     * Suma automática de todos los cargos del mes:
     * Cuota social + Radas + Consumos
     */
    fun calcularCargosSocio(socio: UsuarioGestion, periodo: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(calculando = true, mensajeError = null) }
            try {
                val factura = repository.calcularCargosMes(socio, periodo)
                _uiState.update {
                    it.copy(
                        facturaCalculada = factura,
                        calculando = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        calculando = false,
                        mensajeError = "Error al calcular cargos: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Emite la factura calculada actual en estado 'Pendiente'.
     */
    fun emitirFacturaActual() {
        val factura = _uiState.value.facturaCalculada ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(emitiendo = true, mensajeError = null) }
            val res = repository.guardarFactura(factura)
            res.onSuccess { id ->
                _uiState.update {
                    it.copy(
                        emitiendo = false,
                        mensajeExito = "Factura ${factura.numeroFactura} generada exitosamente en estado 'Pendiente'."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        emitiendo = false,
                        mensajeError = "No se pudo emitir la factura: ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Emisión en lote para todos los socios activos del club en el periodo actual.
     */
    fun emitirFacturasLote() {
        val socios = _uiState.value.socios
        val periodo = _uiState.value.periodoSeleccionado
        if (socios.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(emitiendo = true, mensajeError = null) }
            var emitidas = 0
            try {
                for (socio in socios) {
                    val factura = repository.calcularCargosMes(socio, periodo)
                    repository.guardarFactura(factura)
                    emitidas++
                }
                _uiState.update {
                    it.copy(
                        emitiendo = false,
                        mensajeExito = "Se consolidaron y generaron $emitidas facturas mensuales en estado 'Pendiente'."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        emitiendo = false,
                        mensajeError = "Error en emisión masiva: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun cambiarEstadoFactura(facturaId: String, nuevoEstado: String) {
        viewModelScope.launch {
            repository.cambiarEstado(facturaId, nuevoEstado)
                .onSuccess {
                    _uiState.update { it.copy(mensajeExito = "Estado de factura actualizado a $nuevoEstado") }
                }
                .onFailure {
                    _uiState.update { it.copy(mensajeError = "Error al actualizar estado de factura") }
                }
        }
    }

    fun verDetalleModal(factura: FacturaMensual) {
        _uiState.update { it.copy(facturaParaDetalleModal = factura) }
    }

    fun cerrarDetalleModal() {
        _uiState.update { it.copy(facturaParaDetalleModal = null) }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeExito = null, mensajeError = null) }
    }
}
