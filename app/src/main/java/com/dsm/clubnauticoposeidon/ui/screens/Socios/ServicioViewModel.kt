package com.dsm.clubnauticoposeidon.ui.screens.Socios

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dsm.clubnauticoposeidon.data.repository.CatalogoRepository
import com.dsm.clubnauticoposeidon.data.repository.ConsumoRepository
import com.dsm.clubnauticoposeidon.data.repository.RecomendacionRepository
import com.dsm.clubnauticoposeidon.model.ItemCarrito
import com.dsm.clubnauticoposeidon.model.Plato
import com.dsm.clubnauticoposeidon.recomendacion.PedidoHistorico
import com.dsm.clubnauticoposeidon.recomendacion.Recomendacion
import com.dsm.clubnauticoposeidon.recomendacion.Recomendador
import com.dsm.clubnauticoposeidon.ui.components.CarritoSocio
import com.dsm.clubnauticoposeidon.ui.components.ImagenesMenu
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


data class ServicioUiState(
    val platos: List<Plato> = emptyList(),
    val categoriaSeleccionada: String = "",
    val carrito: List<ItemCarrito> = emptyList(),
    val recomendaciones: List<Recomendacion> = emptyList(),
    val cargando: Boolean = true,
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val pedidoConfirmado: Boolean = false
) {
    val categorias: List<String>
        get() = platos.map { it.categoria }.distinct()

    val platosFiltrados: List<Plato>
        get() = platos.filter { it.categoria == categoriaSeleccionada }

    val total: Double
        get() = carrito.sumOf { it.precioUnitario * it.cantidad }

    val productos: Int
        get() = carrito.sumOf { it.cantidad }

    fun cantidadDe(nombre: String): Int =
        carrito.firstOrNull { it.nombre == nombre }?.cantidad ?: 0
}


typealias CateringUiState = ServicioUiState

// Módulos
open class ServicioViewModel(
    private val app: Application,
    private val modulo: String,
    categoriaInicial: String,
    private val mensajeExito: String
) : AndroidViewModel(app) {

    private val catalogoRepository = CatalogoRepository()
    private val recomendacionRepo = RecomendacionRepository()
    private val consumoRepo = ConsumoRepository(app)
    private val usuario = FirebaseAuth.getInstance().currentUser

    val uid: String = usuario?.uid.orEmpty()

    private val _ui = MutableStateFlow(ServicioUiState(categoriaSeleccionada = categoriaInicial))
    val ui: StateFlow<ServicioUiState> = _ui

    // Pedidos de todos los socios en este módulo (para las recomendaciones)
    private var historial: List<PedidoHistorico> = emptyList()

    init {
        // Productos desde Firestore (con caché para cuando no hay internet)
        viewModelScope.launch {
            catalogoRepository.observarPlatos(modulo)
                .catch {
                    _ui.update { it.copy(cargando = false, mensaje = "Error al cargar los productos de la nube") }
                }
                .collect { platos ->
                    _ui.update { estado ->
                        val categoria =
                            if (platos.any { p -> p.categoria == estado.categoriaSeleccionada }) estado.categoriaSeleccionada
                            else platos.firstOrNull()?.categoria.orEmpty()
                        estado.copy(platos = platos, categoriaSeleccionada = categoria, cargando = false)
                    }
                    recalcularRecomendaciones()
                    // Guarda en el celular las fotos (solo las que tienen link)
                    ImagenesMenu.precargar(app, platos.map { it.imagen }.filter { it.isNotBlank() })
                }
        }

        // HU11: historial de pedidos para recomendar. Si falla (sin internet, permisos),
        // el menú sigue funcionando sin la fila de recomendaciones.
        viewModelScope.launch {
            try {
                historial = recomendacionRepo.historial(modulo)
                recalcularRecomendaciones()
            } catch (e: Exception) {
                // sin recomendaciones
            }
        }

        // Carrito guardado en el celular: no se pierde al ir al inicio, rotar ni cerrar la app
        viewModelScope.launch {
            CarritoSocio.observar(app, uid, modulo).collect { carrito ->
                _ui.update { it.copy(carrito = carrito) }
            }
        }
    }

    private fun recalcularRecomendaciones() {
        _ui.update {
            it.copy(recomendaciones = Recomendador.recomendar(uid, it.platos, historial))
        }
    }

    fun seleccionarCategoria(categoria: String) =
        _ui.update { it.copy(categoriaSeleccionada = categoria) }

    fun agregar(plato: Plato) =
        CarritoSocio.agregar(
            app, uid, modulo, plato.nombre, plato.precio,
            plato.id.takeIf { it.isNotBlank() }
        )

    fun quitar(plato: Plato) =
        CarritoSocio.quitar(app, uid, modulo, plato.nombre)

    // ubicacion = texto de la embarcación (y rada) elegida en el selector
    fun confirmar(ubicacion: String?) {
        val estado = _ui.value
        val socio = usuario
        val destino = ubicacion?.takeIf { it.isNotBlank() }

        when {
            estado.guardando -> Unit
            socio == null -> mostrar("Inicia sesión para hacer un pedido")
            estado.carrito.isEmpty() -> mostrar("Agrega al menos un producto")
            destino == null -> mostrar("Elige tu embarcación")
            else -> viewModelScope.launch {
                _ui.update { it.copy(guardando = true) }
                try {
                    // 1) Se guarda en SQLite  2) WorkManager lo envía a Firestore
                    consumoRepo.registrarPedido(
                        socioUid = socio.uid,
                        correo = socio.email.orEmpty(),
                        modulo = modulo,
                        ubicacionRada = destino,
                        items = estado.carrito
                    )
                    CarritoSocio.vaciar(app, uid, modulo)
                    _ui.update {
                        it.copy(guardando = false, pedidoConfirmado = true, mensaje = mensajeExito)
                    }
                } catch (e: Exception) {
                    _ui.update { it.copy(guardando = false, mensaje = "No se pudo guardar el pedido") }
                }
            }
        }
    }

    private fun mostrar(texto: String) = _ui.update { it.copy(mensaje = texto) }

    fun mensajeMostrado() = _ui.update { it.copy(mensaje = null) }
    fun pedidoProcesado() = _ui.update { it.copy(pedidoConfirmado = false) }
}

// Un ViewModel por módulo
class CateringViewModel(app: Application) :
    ServicioViewModel(app, "catering", "Bebidas", "Pedido registrado. Se enviará a cocina automáticamente")

class SuministrosViewModel(app: Application) :
    ServicioViewModel(app, "suministros", "Combustible", "Pedido registrado. Se enviará automáticamente")