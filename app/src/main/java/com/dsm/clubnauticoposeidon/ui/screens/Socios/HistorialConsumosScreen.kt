package com.dsm.clubnauticoposeidon.ui.screens.Socios

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dsm.clubnauticoposeidon.model.FacturaMensual
import com.dsm.clubnauticoposeidon.ui.screens.facturacion.estadoEfectivo
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ColorPagado = Color(0xFF66BB6A)
private val ColorRevision = Color(0xFFFFB74D)
private val ColorError = Color(0xFFE57373)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialConsumosScreen(
    onBackClick: () -> Unit,
    viewModel: HistorialConsumosViewModel = viewModel()
) {
    val context = LocalContext.current
    val pedidos by viewModel.pedidos.collectAsState()
    val cargando by viewModel.cargando.collectAsState()
    val error by viewModel.error.collectAsState()
    val facturas by viewModel.facturas.collectAsState()
    val cargandoFacturas by viewModel.cargandoFacturas.collectAsState()
    val errorFacturas by viewModel.errorFacturas.collectAsState()
    val pagando by viewModel.pagando.collectAsState()
    val mensaje by viewModel.mensaje.collectAsState()

    val filtros = listOf(
        "todos" to "Todos",
        "en_proceso" to "En proceso",
        "por_pagar" to "Por pagar",
        "en_revision" to "En revisión",
        "pagado" to "Pagado",
        "facturado" to "Facturado"
    )
    var filtro by remember { mutableStateOf("todos") }
    var seleccion by remember { mutableStateOf(setOf<String>()) }
    var pedidosAPagar by remember { mutableStateOf<List<PedidoHistorial>?>(null) }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.limpiarMensaje()
        }
    }
    // Al cambiar de filtro se limpia la selección
    LaunchedEffect(filtro) { seleccion = emptySet() }

    val mostrandoFacturas = filtro == "facturado"
    val modoSeleccion = filtro == "por_pagar"

    val filtrados = remember(pedidos, filtro) {
        when (filtro) {
            "todos" -> pedidos
            "facturado" -> emptyList()
            else -> pedidos.filter { it.categoria() == filtro }
        }
    }
    val pagables = remember(pedidos) { pedidos.filter { it.puedePagar } }
    // Solo cuentan los seleccionados que todavía se pueden pagar
    val seleccionados = remember(seleccion, pagables) { pagables.filter { it.id in seleccion } }
    val totalSeleccion = seleccionados.sumOf { it.total }
    val totalPagable = pagables.sumOf { it.total }
    val numerosFactura = remember(facturas) { facturas.associate { it.id to it.numeroFactura } }

    // Resumen superior
    val tituloResumen: String
    val montoResumen: Double
    val cantidadResumen: String
    if (mostrandoFacturas) {
        tituloResumen = "Total facturado"
        montoResumen = facturas.sumOf { it.total }
        cantidadResumen = if (facturas.size == 1) "1 factura" else "${facturas.size} facturas"
    } else {
        tituloResumen = "Total consumido"
        montoResumen = filtrados.filter { it.categoria() != "cancelado" }.sumOf { it.total }
        cantidadResumen = if (filtrados.size == 1) "1 pedido" else "${filtrados.size} pedidos"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Historial de consumos",
                        color = Gold500,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy900)
            )
        },
        containerColor = Navy900
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Resumen
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Gold500.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = tituloResumen, color = Color.LightGray, fontSize = 13.sp)
                            Text(
                                text = "S/ ${String.format("%.2f", montoResumen)}",
                                color = Gold500,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(text = cantidadResumen, color = Color.White, fontSize = 14.sp)
                    }

                    // Atajo hacia lo que hay que pagar
                    if (!modoSeleccion && !mostrandoFacturas && pagables.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${pagables.size} por pagar · S/ ${String.format("%.2f", totalPagable)}",
                                color = Color.White,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { filtro = "por_pagar" }) {
                                Text("Pagar", color = Gold500, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Filtros
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtros) { (clave, etiqueta) ->
                    val seleccionado = clave == filtro
                    OutlinedButton(
                        onClick = { filtro = clave },
                        border = BorderStroke(1.dp, if (seleccionado) Gold500 else Color.Gray),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (seleccionado) Gold500.copy(alpha = 0.15f) else Color.Transparent,
                            contentColor = if (seleccionado) Gold500 else Color.LightGray
                        ),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = etiqueta,
                            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Contenido
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    mostrandoFacturas -> ListaFacturas(
                        cargando = cargandoFacturas,
                        error = errorFacturas,
                        facturas = facturas
                    )
                    cargando && pedidos.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Gold500)
                        }
                    }
                    error != null && pedidos.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(text = error.orEmpty(), color = Color.LightGray, fontSize = 15.sp)
                        }
                    }
                    filtrados.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = textoVacio(filtro, pedidos.isNotEmpty()),
                                color = Color.LightGray,
                                fontSize = 15.sp
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (modoSeleccion) {
                                item {
                                    val todos = seleccionados.size == pagables.size && pagables.isNotEmpty()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                seleccion = if (todos) emptySet() else pagables.map { it.id }.toSet()
                                            },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = todos,
                                            onCheckedChange = {
                                                seleccion = if (todos) emptySet() else pagables.map { p -> p.id }.toSet()
                                            },
                                            colors = coloresCheckbox()
                                        )
                                        Text(
                                            text = "Seleccionar todos (${pagables.size})",
                                            color = Color.White,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                            items(filtrados, key = { it.id }) { pedido ->
                                PedidoCard(
                                    pedido = pedido,
                                    numeroFactura = numerosFactura[pedido.facturaId],
                                    mostrarCheck = modoSeleccion && pedido.puedePagar,
                                    seleccionado = pedido.id in seleccion,
                                    onCheck = { marcado ->
                                        seleccion = if (marcado) seleccion + pedido.id else seleccion - pedido.id
                                    }
                                )
                            }
                            item { Spacer(modifier = Modifier.height(16.dp)) }
                        }
                    }
                }
            }

            // Barra de pago (solo en "Por pagar")
            if (modoSeleccion && pagables.isNotEmpty()) {
                Surface(color = Navy900, tonalElevation = 4.dp) {
                    Button(
                        onClick = { pedidosAPagar = seleccionados },
                        enabled = seleccionados.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold500,
                            disabledContainerColor = Color.White.copy(alpha = 0.12f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Icon(Icons.Default.Payment, null, tint = Navy900, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (seleccionados.isEmpty()) "Selecciona qué pagar"
                            else "Pagar seleccionados (${seleccionados.size}) · S/ ${String.format("%.2f", totalSeleccion)}",
                            color = Navy900,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    pedidosAPagar?.let { lista ->
        DialogoPago(
            pedidos = lista,
            pagando = pagando,
            onDismiss = { pedidosAPagar = null },
            onConfirmar = { metodo, marca, ultimos4, referencia ->
                viewModel.pagar(lista.map { it.id }, metodo, marca, ultimos4, referencia) { ok ->
                    if (ok) {
                        pedidosAPagar = null
                        seleccion = emptySet()
                    }
                }
            }
        )
    }
}

@Composable
private fun coloresCheckbox() = CheckboxDefaults.colors(
    checkedColor = Gold500,
    uncheckedColor = Color.LightGray,
    checkmarkColor = Navy900
)

private fun textoVacio(filtro: String, hayPedidos: Boolean): String =
    if (!hayPedidos) "Aún no tienes consumos registrados"
    else when (filtro) {
        "en_proceso" -> "No tienes pedidos en proceso"
        "por_pagar" -> "No tienes consumos por pagar"
        "en_revision" -> "No tienes pagos en revisión"
        "pagado" -> "Aún no tienes consumos pagados"
        else -> "No hay pedidos con este filtro"
    }

// ───────────────────────── Pedidos ─────────────────────────

@Composable
private fun PedidoCard(
    pedido: PedidoHistorial,
    numeroFactura: String?,
    mostrarCheck: Boolean,
    seleccionado: Boolean,
    onCheck: (Boolean) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }
    val formato = remember {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.Builder().setLanguage("es").setRegion("PE").build())
    }
    val categoria = pedido.categoria()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expandido = !expandido },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
        border = if (seleccionado) BorderStroke(1.5.dp, Gold500) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (mostrarCheck) {
                    Checkbox(
                        checked = seleccionado,
                        onCheckedChange = onCheck,
                        colors = coloresCheckbox()
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Icon(
                    imageVector = iconoModulo(pedido.modulo),
                    contentDescription = null,
                    tint = Gold500,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nombreModulo(pedido.modulo),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (pedido.fecha > 0) formato.format(Date(pedido.fecha)) else "Sin fecha",
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "S/ ${String.format("%.2f", pedido.total)}",
                        color = Gold500,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = pedido.estado.replaceFirstChar { it.uppercase() },
                        color = colorEstado(pedido.estado),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    etiquetaPago(categoria)?.let { (texto, color) ->
                        Text(text = texto, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Pedido guardado en el celular que todavía no llegó al club
            if (pedido.pendienteDeEnvio) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = Color.LightGray,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pendiente de envío: se enviará cuando haya conexión",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }
            }

            // Mensajes según el pago
            when {
                categoria == "en_revision" -> Text(
                    text = "Pago en revisión por el encargado",
                    color = ColorRevision,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                pedido.puedePagar && pedido.pagoRechazo.isNotBlank() -> Text(
                    text = "Pago rechazado: ${pedido.pagoRechazo}",
                    color = ColorError,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                categoria == "facturado" -> Text(
                    text = if (numeroFactura != null) "Incluido en la factura $numeroFactura"
                    else "Incluido en una factura mensual",
                    color = Color(0xFF4FC3F7),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Detalle del pedido (al tocar la tarjeta)
            if (expandido) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.15f))
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (pedido.items.isEmpty()) {
                    Text(text = "Sin detalle de productos", color = Color.LightGray, fontSize = 13.sp)
                } else {
                    pedido.items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.cantidad} x ${item.nombre}",
                                color = Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "S/ ${String.format("%.2f", item.cantidad * item.precioUnitario)}",
                                color = Color.LightGray,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                if (pedido.ubicacion.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Entrega: ${pedido.ubicacion}", color = Color.LightGray, fontSize = 13.sp)
                }
            }
        }
    }
}

private fun etiquetaPago(categoria: String): Pair<String, Color>? = when (categoria) {
    "por_pagar" -> "Por pagar" to Gold500
    "en_revision" -> "Pago en revisión" to ColorRevision
    "pagado" -> "Pagado" to ColorPagado
    else -> null
}

// ───────────────────────── Facturas ─────────────────────────

@Composable
private fun ListaFacturas(
    cargando: Boolean,
    error: String?,
    facturas: List<FacturaMensual>
) {
    when {
        cargando && facturas.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Gold500)
        }
        error != null && facturas.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = error, color = Color.LightGray, fontSize = 15.sp)
        }
        facturas.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = "Aún no tienes facturas emitidas", color = Color.LightGray, fontSize = 15.sp)
        }
        else -> LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(facturas, key = { it.id }) { factura ->
                FacturaSocioCard(factura)
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun FacturaSocioCard(factura: FacturaMensual) {
    var expandida by remember { mutableStateOf(false) }
    val formato = remember {
        SimpleDateFormat("dd/MM/yyyy", Locale.Builder().setLanguage("es").setRegion("PE").build())
    }
    val estado = factura.estadoEfectivo()
    val colorEstado = when (estado) {
        "Pagada" -> ColorPagado
        "Vencida" -> ColorError
        else -> ColorRevision
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expandida = !expandida },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Receipt,
                    contentDescription = null,
                    tint = Gold500,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Factura ${factura.periodo}",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = factura.numeroFactura, color = Color.LightGray, fontSize = 12.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "S/ ${String.format("%.2f", factura.total)}",
                        color = Gold500,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = estado,
                        color = colorEstado,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (estado != "Pagada" && factura.fechaVencimiento > 0) {
                Text(
                    text = "Vence el ${formato.format(Date(factura.fechaVencimiento))}",
                    color = if (estado == "Vencida") ColorError else Color.LightGray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (expandida) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.15f))
                )
                Spacer(modifier = Modifier.height(12.dp))

                factura.items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.concepto, color = Color.White, fontSize = 14.sp)
                            if (item.detalle.isNotBlank()) {
                                Text(text = item.detalle, color = Color.LightGray, fontSize = 11.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "S/ ${String.format("%.2f", item.monto)}" + if (item.informativo) " (pagado)" else "",
                            color = if (item.informativo) ColorPagado else Color.LightGray,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (factura.montoPagadoAnticipado > 0.0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Los consumos pagados antes de facturar (S/ ${String.format("%.2f", factura.montoPagadoAnticipado)}) se muestran como referencia y no suman al total.",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        text = "S/ ${String.format("%.2f", factura.total)}",
                        color = Gold500,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

// ───────────────────────── Helpers ─────────────────────────

private fun nombreModulo(modulo: String): String = when (modulo) {
    "catering" -> "Catering y Restaurante"
    "limpieza" -> "Limpieza y Aseo"
    "suministros" -> "Suministros Básicos"
    "asistencia" -> "Asistencia en Muelle"
    else -> modulo.replaceFirstChar { it.uppercase() }
}

private fun iconoModulo(modulo: String): ImageVector = when (modulo) {
    "catering" -> Icons.Default.Restaurant
    "limpieza" -> Icons.Default.CleaningServices
    "suministros" -> Icons.Default.WaterDrop
    "asistencia" -> Icons.Default.SupportAgent
    else -> Icons.Default.ShoppingCart
}

private fun colorEstado(estado: String): Color = when (estado.lowercase()) {
    "entregado" -> ColorPagado
    "facturado" -> Color(0xFF4FC3F7)
    "cancelado", "cancelada", "rechazado", "rechazada", "anulado", "anulada" -> ColorError
    else -> Gold500
}