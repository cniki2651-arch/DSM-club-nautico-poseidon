package com.dsm.clubnauticoposeidon.ui.screens.facturacion

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.FacturacionRepository
import com.dsm.clubnauticoposeidon.model.FacturaMensual
import com.dsm.clubnauticoposeidon.model.UsuarioGestion
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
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
) {
    /** Factura ya emitida al socio seleccionado en el periodo actual (si existe). */
    val facturaExistente: FacturaMensual?
        get() = socioSeleccionado?.let { s ->
            if (s.dni.isBlank()) null
            else facturasEmitidas.firstOrNull {
                it.socioDni == s.dni && it.periodo == periodoSeleccionado
            }
        }

    /** Socios con DNI que todavía no tienen factura en el periodo. */
    val sociosPendientes: List<UsuarioGestion>
        get() = socios.filter { s ->
            s.dni.isNotBlank() && facturasEmitidas.none {
                it.socioDni == s.dni && it.periodo == periodoSeleccionado
            }
        }
}

class ConsolidacionFacturacionViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = FacturacionRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(ConsolidacionFacturacionUiState())
    val uiState: StateFlow<ConsolidacionFacturacionUiState> = _uiState.asStateFlow()

    // Se guardan para cancelar la tarea anterior al cambiar de periodo o de socio
    private var jobFacturas: Job? = null
    private var jobCalculo: Job? = null

    init {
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
            _uiState.value.socioSeleccionado?.let { socio ->
                calcularCargosSocio(socio, _uiState.value.periodoSeleccionado)
            }
        }
    }

    private fun observarFacturasDelPeriodo(periodo: String) {
        jobFacturas?.cancel() // evita colectores duplicados al cambiar de periodo
        _uiState.update { it.copy(cargandoFacturas = true, facturasEmitidas = emptyList()) }
        jobFacturas = viewModelScope.launch {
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

    /** delta = -1 mes anterior, +1 mes siguiente. */
    fun moverPeriodo(delta: Long) {
        val actual = _uiState.value.periodoSeleccionado
        val nuevo = runCatching { YearMonth.parse(actual).plusMonths(delta).toString() }
            .getOrNull() ?: return
        cambiarPeriodo(nuevo)
    }

    fun seleccionarSocio(socio: UsuarioGestion) {
        _uiState.update { it.copy(socioSeleccionado = socio) }
        calcularCargosSocio(socio, _uiState.value.periodoSeleccionado)
    }

    /**
     * Suma automática de todos los cargos del mes: cuota social + radas + consumos entregados.
     */
    fun calcularCargosSocio(socio: UsuarioGestion, periodo: String) {
        jobCalculo?.cancel()
        jobCalculo = viewModelScope.launch {
            _uiState.update { it.copy(calculando = true, mensajeError = null) }
            try {
                val factura = repository.calcularCargosMes(socio, periodo)
                _uiState.update { it.copy(facturaCalculada = factura, calculando = false) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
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
        val estado = _uiState.value
        if (estado.emitiendo || estado.facturaExistente != null) return
        val factura = estado.facturaCalculada ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(emitiendo = true, mensajeError = null) }
            repository.guardarFactura(factura)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            emitiendo = false,
                            mensajeExito = "Factura ${factura.numeroFactura} generada en estado 'Pendiente'."
                        )
                    }
                }
                .onFailure { err ->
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
     * Emisión en lote: solo para socios con DNI que aún no tienen factura en el periodo.
     * Cuenta por separado las emitidas, las omitidas y las que fallaron.
     */
    fun emitirFacturasLote() {
        val estado = _uiState.value
        if (estado.emitiendo) return
        val periodo = estado.periodoSeleccionado
        val pendientes = estado.sociosPendientes
        val omitidas = estado.socios.size - pendientes.size

        if (pendientes.isEmpty()) {
            _uiState.update { it.copy(mensajeError = "No hay socios pendientes de facturar en $periodo.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(emitiendo = true, mensajeError = null) }
            var emitidas = 0
            var fallidas = 0

            for (socio in pendientes) {
                try {
                    val factura = repository.calcularCargosMes(socio, periodo)
                    repository.guardarFactura(factura)
                        .onSuccess { emitidas++ }
                        .onFailure { fallidas++ }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    fallidas++
                }
            }

            val resumen = buildString {
                append("Emitidas: $emitidas")
                if (omitidas > 0) append(" · Omitidas (ya facturadas o sin DNI): $omitidas")
                if (fallidas > 0) append(" · Con error: $fallidas")
            }
            _uiState.update {
                it.copy(
                    emitiendo = false,
                    mensajeExito = if (fallidas == 0) resumen else null,
                    mensajeError = if (fallidas > 0) resumen else null
                )
            }
        }
    }

    fun cambiarEstadoFactura(facturaId: String, nuevoEstado: String) {
        if (facturaId.isBlank()) return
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