package com.dsm.clubnauticoposeidon.ui.screens.facturacion

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dsm.clubnauticoposeidon.model.FacturaMensual
import com.dsm.clubnauticoposeidon.model.ItemDesglose
import com.dsm.clubnauticoposeidon.model.UsuarioGestion
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Ink
import com.dsm.clubnauticoposeidon.ui.theme.Muted
import com.dsm.clubnauticoposeidon.ui.theme.Navy700
import com.dsm.clubnauticoposeidon.ui.theme.Navy800
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ColorPendiente = Color(0xFFFFA000)
private val ColorPagada = Color(0xFF4CAF50)
private val ColorVencida = Color(0xFFE57373)

/**
 * Estado real de la factura: una 'Pendiente' cuya fecha de vencimiento ya pasó se trata como 'Vencida'.
 * Reutilízala también en el panel de Finanzas para que ambos muestren los mismos números.
 */
fun FacturaMensual.estadoEfectivo(ahora: Long = System.currentTimeMillis()): String = when {
    estado.equals("pagada", ignoreCase = true) -> "Pagada"
    estado.equals("vencida", ignoreCase = true) -> "Vencida"
    fechaVencimiento in 1 until ahora -> "Vencida"
    else -> "Pendiente"
}

private fun colorDeEstado(estado: String): Color = when (estado) {
    "Pagada" -> ColorPagada
    "Vencida" -> ColorVencida
    else -> ColorPendiente
}

private fun monto(valor: Double) = "S/ ${String.format(Locale.US, "%.2f", valor)}"

private fun compartirFactura(context: Context, factura: FacturaMensual) {
    val texto = buildString {
        appendLine("CLUB NÁUTICO POSEIDÓN")
        appendLine("Factura ${factura.numeroFactura} · Periodo ${factura.periodo}")
        appendLine("Socio: ${factura.socioNombre} (DNI ${factura.socioDni})")
        appendLine()
        factura.items.forEach {
            appendLine("• ${it.concepto}  ${monto(it.monto)}" + if (it.informativo) " (ya pagado, no suma al total)" else "")
        }
        appendLine()
        appendLine("TOTAL: ${monto(factura.total)}")
        append("Estado: ${factura.estadoEfectivo()}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Factura ${factura.numeroFactura}")
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir factura"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsolidacionFacturacionScreen(
    onBackClick: () -> Unit,
    viewModel: ConsolidacionFacturacionViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var tabSeleccionado by remember { mutableIntStateOf(0) }
    var confirmarLote by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.mensajeExito, uiState.mensajeError) {
        uiState.mensajeExito?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.limpiarMensajes()
        }
        uiState.mensajeError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.limpiarMensajes()
        }
    }

    // Si el socio ya tiene factura en el periodo, se muestra esa; si no, la calculada
    val facturaMostrada = uiState.facturaExistente ?: uiState.facturaCalculada
    val yaEmitida = uiState.facturaExistente != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Facturación Mensual",
                                color = Gold500,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = Gold500.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Gold500.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "HU12",
                                    color = Gold500,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Consolidación unificada de cuota, radas y consumos",
                            color = Muted,
                            fontSize = 12.sp
                        )
                    }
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
            PrimaryTabRow(
                selectedTabIndex = tabSeleccionado,
                containerColor = Navy900,
                contentColor = Gold500
            ) {
                Tab(
                    selected = tabSeleccionado == 0,
                    onClick = { tabSeleccionado = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Consolidar Cargos", fontWeight = if (tabSeleccionado == 0) FontWeight.Bold else FontWeight.Normal)
                        }
                    },
                    selectedContentColor = Gold500,
                    unselectedContentColor = Muted
                )
                Tab(
                    selected = tabSeleccionado == 1,
                    onClick = { tabSeleccionado = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Receipt, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Facturas Emitidas (${uiState.facturasEmitidas.size})", fontWeight = if (tabSeleccionado == 1) FontWeight.Bold else FontWeight.Normal)
                        }
                    },
                    selectedContentColor = Gold500,
                    unselectedContentColor = Muted
                )
            }

            if (tabSeleccionado == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        CardControlesFacturacion(
                            periodoActual = uiState.periodoSeleccionado,
                            socios = uiState.socios,
                            sociosPendientes = uiState.sociosPendientes.size,
                            socioSeleccionado = uiState.socioSeleccionado,
                            cargandoSocios = uiState.cargandoSocios,
                            emitiendo = uiState.emitiendo,
                            onPeriodoAnterior = { viewModel.moverPeriodo(-1) },
                            onPeriodoSiguiente = { viewModel.moverPeriodo(1) },
                            onSocioSelected = { viewModel.seleccionarSocio(it) },
                            onEmitirLote = { confirmarLote = true }
                        )
                    }

                    item {
                        if (uiState.calculando && !yaEmitida) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = Gold500, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Consolidando cargos del mes...", color = Muted, fontSize = 13.sp)
                                }
                            }
                        } else {
                            facturaMostrada?.let { factura ->
                                CardResumenCargosConsolidados(
                                    factura = factura,
                                    yaEmitida = yaEmitida,
                                    emitiendo = uiState.emitiendo,
                                    onEmitirFactura = { viewModel.emitirFacturaActual() },
                                    onVerDetalleCompleto = { viewModel.verDetalleModal(factura) }
                                )
                            }
                        }
                    }

                    facturaMostrada?.let { factura ->
                        item {
                            Text(
                                text = "DETALLE DESGLOSADO DE CARGOS (${factura.items.size} CONCEPTOS)",
                                color = Gold500,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                            )
                        }
                        items(factura.items) { item ->
                            ItemCargoDesglosadoCard(item = item)
                        }
                    }
                }
            } else {
                FacturasEmitidasView(
                    cargando = uiState.cargandoFacturas,
                    facturas = uiState.facturasEmitidas,
                    onVerFactura = { viewModel.verDetalleModal(it) },
                    onMarcarPagada = { viewModel.cambiarEstadoFactura(it.id, "Pagada") }
                )
            }
        }
    }

    // Confirmación antes de emitir en lote (acción masiva)
    if (confirmarLote) {
        AlertDialog(
            onDismissRequest = { confirmarLote = false },
            containerColor = Navy800,
            title = { Text("Emitir facturas en lote", color = Gold500, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Se emitirán ${uiState.sociosPendientes.size} facturas del periodo ${uiState.periodoSeleccionado}. " +
                            "Los socios que ya tienen factura en este periodo se omiten. Los consumos incluidos pasarán a 'facturado'.",
                    color = Ink,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarLote = false
                    viewModel.emitirFacturasLote()
                }) { Text("Emitir", color = Gold500, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarLote = false }) { Text("Cancelar", color = Muted) }
            }
        )
    }

    uiState.facturaParaDetalleModal?.let { factura ->
        DialogFacturaOficial(
            factura = factura,
            onDismiss = { viewModel.cerrarDetalleModal() },
            onMarcarPagada = {
                viewModel.cambiarEstadoFactura(factura.id, "Pagada")
                viewModel.cerrarDetalleModal()
            }
        )
    }
}

/**
 * Selector de periodo (mes anterior / siguiente), socio y botón de emisión en lote.
 */
@Composable
fun CardControlesFacturacion(
    periodoActual: String,
    socios: List<UsuarioGestion>,
    sociosPendientes: Int,
    socioSeleccionado: UsuarioGestion?,
    cargandoSocios: Boolean,
    emitiendo: Boolean,
    onPeriodoAnterior: () -> Unit,
    onPeriodoSiguiente: () -> Unit,
    onSocioSelected: (UsuarioGestion) -> Unit,
    onEmitirLote: () -> Unit
) {
    var menuSociosExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Navy800),
        border = BorderStroke(1.dp, Navy700)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarMonth, null, tint = Gold500, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Periodo de Facturación", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPeriodoAnterior, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Mes anterior", tint = Gold500)
                    }
                    Surface(
                        color = Gold500.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Gold500)
                    ) {
                        Text(
                            text = periodoActual,
                            color = Gold500,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onPeriodoSiguiente, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Mes siguiente", tint = Gold500)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Socio a Consolidar:", color = Muted, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = Navy900,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Navy700),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { menuSociosExpanded = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Person, null, tint = Gold500, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                val textoSocio = socioSeleccionado?.let {
                                    "${it.nombre} ${it.apellidos} (${it.dni})"
                                } ?: if (cargandoSocios) "Cargando socios..." else "Seleccionar socio..."
                                Text(textoSocio, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(
                                    text = socioSeleccionado?.correo ?: "Toca para cambiar de socio",
                                    color = Muted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Text("▼", color = Muted, fontSize = 12.sp)
                    }
                }

                DropdownMenu(
                    expanded = menuSociosExpanded,
                    onDismissRequest = { menuSociosExpanded = false },
                    modifier = Modifier
                        .background(Navy800)
                        .heightIn(max = 320.dp)
                ) {
                    socios.forEach { socio ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("${socio.nombre} ${socio.apellidos}", color = Ink, fontWeight = FontWeight.Bold)
                                    Text("DNI: ${socio.dni} · ${socio.correo}", color = Muted, fontSize = 11.sp)
                                }
                            },
                            onClick = {
                                onSocioSelected(socio)
                                menuSociosExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onEmitirLote,
                enabled = !emitiendo && sociosPendientes > 0,
                border = BorderStroke(1.dp, Gold500.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DoneAll, null, tint = Gold500, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (sociosPendientes > 0)
                        "Consolidar y Emitir en Lote ($sociosPendientes Socios Pendientes)"
                    else
                        "Todos los socios ya tienen factura en este periodo",
                    color = Gold500,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

/**
 * Resumen de cargos (Cuota + Radas + Consumos). Si la factura ya fue emitida, se muestra su estado real
 * y el botón de emitir queda deshabilitado.
 */
@Composable
fun CardResumenCargosConsolidados(
    factura: FacturaMensual,
    yaEmitida: Boolean,
    emitiendo: Boolean,
    onEmitirFactura: () -> Unit,
    onVerDetalleCompleto: () -> Unit
) {
    val estadoTexto = factura.estadoEfectivo()
    val colorEstado = colorDeEstado(estadoTexto)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Navy800),
        border = BorderStroke(1.5.dp, Gold500)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (yaEmitida) "Factura Emitida" else "Factura Consolidada",
                        color = Ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Text(
                        text = "N°: ${factura.numeroFactura}",
                        color = Gold500,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }

                Surface(
                    color = colorEstado.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, colorEstado),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colorEstado)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Estado: ${estadoTexto.uppercase()}",
                            color = colorEstado,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = Navy900,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Navy700),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    FilaSubtotalCargo(Icons.Default.Description, "Cuota Social y Mantenimiento", factura.montoCuota)
                    HorizontalDivider(color = Navy700, modifier = Modifier.padding(vertical = 8.dp))

                    FilaSubtotalCargo(Icons.Default.Anchor, "Radas y Amarres Activos", factura.montoRadas)
                    HorizontalDivider(color = Navy700, modifier = Modifier.padding(vertical = 8.dp))

                    FilaSubtotalCargo(Icons.Default.Restaurant, "Consumos Entregados (Servicios)", factura.montoConsumos)
                    if (factura.montoPagadoAnticipado > 0.0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ya pagados antes de facturar (no suman)",
                                color = Muted,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = monto(factura.montoPagadoAnticipado),
                                color = Muted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    HorizontalDivider(
                        color = Gold500.copy(alpha = 0.5f),
                        thickness = 1.5.dp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TOTAL CONSOLIDADO DEL MES:", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(monto(factura.total), color = Gold500, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onVerDetalleCompleto,
                    border = BorderStroke(1.dp, Navy700),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Description, null, tint = Gold500, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (yaEmitida) "Ver Factura" else "Ver Vista Previa", color = Ink, fontSize = 12.sp)
                }

                Button(
                    onClick = onEmitirFactura,
                    enabled = !emitiendo && !yaEmitida,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold500,
                        disabledContainerColor = Navy700
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    when {
                        emitiendo -> {
                            CircularProgressIndicator(color = Navy900, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Emitiendo...", color = Navy900, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        yaEmitida -> {
                            Text("Ya emitida en este periodo", color = Muted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        else -> {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, null, tint = Navy900, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Emitir Factura", color = Navy900, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilaSubtotalCargo(
    icono: ImageVector,
    titulo: String,
    monto: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, null, tint = Gold500, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(titulo, color = Ink, fontSize = 13.sp)
        }
        Text(monto(monto), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
fun ItemCargoDesglosadoCard(item: ItemDesglose) {
    val (colorCategoria, icono) = when {
        item.informativo -> Color(0xFF66BB6A) to Icons.Default.Restaurant
        item.categoria == "Cuota Social" -> Gold500 to Icons.Default.Description
        item.categoria == "Rada / Amarre" -> Color(0xFF64B5F6) to Icons.Default.Anchor
        else -> Color(0xFF81C784) to Icons.Default.Restaurant
    }

    Surface(
        color = Navy800,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Navy700),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colorCategoria.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, null, tint = colorCategoria, modifier = Modifier.size(18.dp))
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(item.concepto, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(item.detalle, color = Muted, fontSize = 11.sp)
            }

            if (item.informativo) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(monto(item.monto), color = Muted, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                    Text("No suma al total", color = Muted, fontSize = 10.sp)
                }
            } else {
                Text(monto(item.monto), color = Gold500, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
fun FacturasEmitidasView(
    cargando: Boolean,
    facturas: List<FacturaMensual>,
    onVerFactura: (FacturaMensual) -> Unit,
    onMarcarPagada: (FacturaMensual) -> Unit
) {
    if (cargando) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Gold500)
        }
        return
    }

    if (facturas.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Receipt, null, tint = Muted, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("No hay facturas emitidas en este periodo", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Usa la pestaña 'Consolidar Cargos' para generar facturas unificadas.",
                    color = Muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(facturas, key = { it.id }) { factura ->
            CardFacturaEmitidaItem(
                factura = factura,
                onVer = { onVerFactura(factura) },
                onMarcarPagada = { onMarcarPagada(factura) }
            )
        }
    }
}

@Composable
fun CardFacturaEmitidaItem(
    factura: FacturaMensual,
    onVer: () -> Unit,
    onMarcarPagada: () -> Unit
) {
    val estadoTexto = factura.estadoEfectivo()
    val colorEstado = colorDeEstado(estadoTexto)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onVer() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Navy800),
        border = BorderStroke(1.dp, Navy700)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(factura.numeroFactura, color = Gold500, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        text = "${factura.socioNombre} (${factura.socioDni})",
                        color = Ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Surface(
                    color = colorEstado.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, colorEstado),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = estadoTexto.uppercase(),
                        color = colorEstado,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cuota: S/ ${String.format(Locale.US, "%.2f", factura.montoCuota)} · " +
                            "Radas: S/ ${String.format(Locale.US, "%.2f", factura.montoRadas)} · " +
                            "Cons.: S/ ${String.format(Locale.US, "%.2f", factura.montoConsumos)}",
                    color = Muted,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(monto(factura.total), color = Gold500, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onVer,
                    border = BorderStroke(1.dp, Navy700),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Ver Detalle", color = Ink, fontSize = 12.sp)
                }

                // Se puede registrar pago tanto de pendientes como de vencidas
                if (estadoTexto != "Pagada") {
                    Button(
                        onClick = onMarcarPagada,
                        colors = ButtonDefaults.buttonColors(containerColor = ColorPagada),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Registrar Pago", color = Navy900, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/**
 * Comprobante con detalle completo. Si la factura aún no está emitida (id vacío) es solo vista previa:
 * no se puede marcar como pagada.
 */
@Composable
fun DialogFacturaOficial(
    factura: FacturaMensual,
    onDismiss: () -> Unit,
    onMarcarPagada: () -> Unit
) {
    val context = LocalContext.current
    val esVistaPrevia = factura.id.isBlank()
    val estadoTexto = factura.estadoEfectivo()
    val formatoFecha = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val fechaEmisionStr = remember(factura.fechaEmision) {
        if (factura.fechaEmision > 0) formatoFecha.format(Date(factura.fechaEmision)) else "Hoy"
    }
    val fechaVencimientoStr = remember(factura.fechaVencimiento) {
        if (factura.fechaVencimiento > 0) formatoFecha.format(Date(factura.fechaVencimiento)) else "Fin de mes"
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Navy800,
            border = BorderStroke(1.5.dp, Gold500),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Anchor, null, tint = Gold500, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("CLUB NÁUTICO POSEIDÓN", color = Gold500, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("RUC: 20549812341", color = Muted, fontSize = 10.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, "Cerrar", tint = Muted)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Gold500.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (esVistaPrevia) "VISTA PREVIA - FACTURA MENSUAL" else "FACTURA UNIFICADA MENSUAL",
                    color = Ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = factura.numeroFactura,
                    color = Gold500,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = Navy900,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Navy700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("CLIENTE / SOCIO:", color = Gold500, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(factura.socioNombre, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("DNI: ${factura.socioDni} · Correo: ${factura.socioCorreo}", color = Muted, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Emisión: $fechaEmisionStr", color = Muted, fontSize = 11.sp)
                            Text("Vence: $fechaVencimientoStr", color = ColorPendiente, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Estado: ${estadoTexto.uppercase()}",
                            color = colorDeEstado(estadoTexto),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("DETALLE DE CARGOS CONSOLIDADOS:", color = Gold500, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))

                factura.items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.concepto, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(item.categoria, color = Muted, fontSize = 10.sp)
                        }
                        if (item.informativo) {
                            Text("${monto(item.monto)} (pagado)", color = Muted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        } else {
                            Text(monto(item.monto), color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    HorizontalDivider(color = Navy700.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 2.dp))
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal:", color = Muted, fontSize = 12.sp)
                    Text(monto(factura.subtotal), color = Ink, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TOTAL A PAGAR:", color = Gold500, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(monto(factura.total), color = Gold500, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { compartirFactura(context, factura) },
                        border = BorderStroke(1.dp, Navy700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, null, tint = Gold500, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir", color = Ink, fontSize = 12.sp)
                    }

                    if (!esVistaPrevia && estadoTexto != "Pagada") {
                        Button(
                            onClick = onMarcarPagada,
                            colors = ButtonDefaults.buttonColors(containerColor = ColorPagada),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Marcar Pagada", color = Navy900, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}