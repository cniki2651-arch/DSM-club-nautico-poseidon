package com.dsm.clubnauticoposeidon.ui.screens.facturacion

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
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
import com.dsm.clubnauticoposeidon.ui.theme.Gold400
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Ink
import com.dsm.clubnauticoposeidon.ui.theme.Muted
import com.dsm.clubnauticoposeidon.ui.theme.Navy700
import com.dsm.clubnauticoposeidon.ui.theme.Navy800
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsolidacionFacturacionScreen(
    onBackClick: () -> Unit,
    viewModel: ConsolidacionFacturacionViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var tabSeleccionado by remember { mutableIntStateOf(0) }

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
                                    text = "HU11",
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
            // Pestañas: Consolidar Cargos vs Facturas Emitidas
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
                            Icon(imageVector = Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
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
                            Icon(imageVector = Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Facturas Emitidas (${uiState.facturasEmitidas.size})", fontWeight = if (tabSeleccionado == 1) FontWeight.Bold else FontWeight.Normal)
                        }
                    },
                    selectedContentColor = Gold500,
                    unselectedContentColor = Muted
                )
            }

            if (tabSeleccionado == 0) {
                // PESTAÑA 1: CONSOLIDACIÓN AUTOMÁTICA DE CARGOS DEL MES
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Controles de Selección: Período y Socio
                    item {
                        CardControlesFacturacion(
                            periodoActual = uiState.periodoSeleccionado,
                            socios = uiState.socios,
                            socioSeleccionado = uiState.socioSeleccionado,
                            cargandoSocios = uiState.cargandoSocios,
                            emitiendo = uiState.emitiendo,
                            onPeriodoChange = { viewModel.cambiarPeriodo(it) },
                            onSocioSelected = { viewModel.seleccionarSocio(it) },
                            onEmitirLote = { viewModel.emitirFacturasLote() }
                        )
                    }

                    // Resumen de Suma Automática de Cargos
                    item {
                        if (uiState.calculando) {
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
                            uiState.facturaCalculada?.let { factura ->
                                CardResumenCargosConsolidados(
                                    factura = factura,
                                    emitiendo = uiState.emitiendo,
                                    onEmitirFactura = { viewModel.emitirFacturaActual() },
                                    onVerDetalleCompleto = { viewModel.verDetalleModal(factura) }
                                )
                            }
                        }
                    }

                    // Detalle Desglosado de Conceptos
                    uiState.facturaCalculada?.let { factura ->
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
                // PESTAÑA 2: LISTADO DE FACTURAS EMITIDAS
                FacturasEmitidasView(
                    cargando = uiState.cargandoFacturas,
                    facturas = uiState.facturasEmitidas,
                    onVerFactura = { viewModel.verDetalleModal(it) },
                    onMarcarPagada = { viewModel.cambiarEstadoFactura(it.id, "Pagada") }
                )
            }
        }
    }

    // Modal de Detalle Completo de la Factura (Tipo Comprobante Oficial)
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
 * Tarjeta con selectores de Período, Socio y botón de emisión masiva en lote.
 */
@Composable
fun CardControlesFacturacion(
    periodoActual: String,
    socios: List<UsuarioGestion>,
    socioSeleccionado: UsuarioGestion?,
    cargandoSocios: Boolean,
    emitiendo: Boolean,
    onPeriodoChange: (String) -> Unit,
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
                    Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = null, tint = Gold500, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Periodo de Facturación",
                        color = Ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                // Badge de periodo actual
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
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Selector de Socio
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = Gold500, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                val textoSocio = socioSeleccionado?.let {
                                    "${it.nombre} ${it.apellidos} (${it.dni})"
                                } ?: if (cargandoSocios) "Cargando socios..." else "Seleccionar socio..."
                                Text(
                                    text = textoSocio,
                                    color = Ink,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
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
                    modifier = Modifier.background(Navy800)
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

            // Botón de emisión masiva en lote para todos los socios
            OutlinedButton(
                onClick = onEmitirLote,
                enabled = !emitiendo && socios.isNotEmpty(),
                border = BorderStroke(1.dp, Gold500.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(imageVector = Icons.Default.DoneAll, contentDescription = null, tint = Gold500, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Consolidar y Emitir en Lote para Todos (${socios.size} Socios)",
                    color = Gold500,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

/**
 * Tarjeta principal del Resumen de Cargos con Suma Automática de Cuota + Radas + Consumos.
 * Cumple con el requerimiento de que el estado inicial de la factura nace como 'Pendiente'.
 */
@Composable
fun CardResumenCargosConsolidados(
    factura: FacturaMensual,
    emitiendo: Boolean,
    onEmitirFactura: () -> Unit,
    onVerDetalleCompleto: () -> Unit
) {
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
                        text = "Factura Consolidada",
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

                // Objetivo Clave: El estado de la factura nace obligatoriamente como 'Pendiente'
                Surface(
                    color = Color(0xFFFFA000).copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, Color(0xFFFFA000)),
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
                                .background(Color(0xFFFFA000))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Estado: ${factura.estado.uppercase()}",
                            color = Color(0xFFFFA000),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // TABLA RESUMEN DE LAS 3 FUENTES DE CARGO
            Surface(
                color = Navy900,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Navy700),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // 1. Cuota Social
                    FilaSubtotalCargo(
                        icono = Icons.Default.Description,
                        titulo = "Cuota Social y Mantenimiento",
                        monto = factura.montoCuota
                    )
                    HorizontalDivider(color = Navy700, modifier = Modifier.padding(vertical = 8.dp))

                    // 2. Radas / Amarres
                    FilaSubtotalCargo(
                        icono = Icons.Default.Anchor,
                        titulo = "Radas y Amarres Activos",
                        monto = factura.montoRadas
                    )
                    HorizontalDivider(color = Navy700, modifier = Modifier.padding(vertical = 8.dp))

                    // 3. Consumos y Servicios
                    FilaSubtotalCargo(
                        icono = Icons.Default.Restaurant,
                        titulo = "Consumos del Mes (Servicios)",
                        monto = factura.montoConsumos
                    )
                    HorizontalDivider(color = Gold500.copy(alpha = 0.5f), thickness = 1.5.dp, modifier = Modifier.padding(vertical = 8.dp))

                    // TOTAL CONSOLIDADO
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL CONSOLIDADO DEL MES:",
                            color = Ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "S/ ${String.format(Locale.US, "%.2f", factura.total)}",
                            color = Gold500,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp
                        )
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
                    Icon(imageVector = Icons.Default.Description, contentDescription = null, tint = Gold500, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver Vista Previa", color = Ink, fontSize = 12.sp)
                }

                Button(
                    onClick = onEmitirFactura,
                    enabled = !emitiendo,
                    colors = ButtonDefaults.buttonColors(containerColor = Gold500),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    if (emitiendo) {
                        CircularProgressIndicator(color = Navy900, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Emitiendo...", color = Navy900, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else {
                        Icon(imageVector = Icons.Default.ReceiptLong, contentDescription = null, tint = Navy900, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Emitir Factura", color = Navy900, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun FilaSubtotalCargo(
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    titulo: String,
    monto: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icono, contentDescription = null, tint = Gold500, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = titulo, color = Ink, fontSize = 13.sp)
        }
        Text(
            text = "S/ ${String.format(Locale.US, "%.2f", monto)}",
            color = Ink,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

/**
 * Tarjeta de cada item desglosado.
 */
@Composable
fun ItemCargoDesglosadoCard(item: ItemDesglose) {
    val (colorCategoria, icono) = when (item.categoria) {
        "Cuota Social" -> Gold500 to Icons.Default.Description
        "Rada / Amarre" -> Color(0xFF64B5F6) to Icons.Default.Anchor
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
                Icon(imageVector = icono, contentDescription = null, tint = colorCategoria, modifier = Modifier.size(18.dp))
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.concepto,
                    color = Ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Text(
                    text = item.detalle,
                    color = Muted,
                    fontSize = 11.sp
                )
            }

            Text(
                text = "S/ ${String.format(Locale.US, "%.2f", item.monto)}",
                color = Gold500,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

/**
 * PESTAÑA 2: Historial de facturas emitidas del periodo.
 */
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
                Icon(imageVector = Icons.Default.Receipt, contentDescription = null, tint = Muted, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("No hay facturas emitidas en este periodo", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Usa la pestaña 'Consolidar Cargos' para generar facturas unificadas.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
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
    val (colorEstado, textoEstado) = when (factura.estado.lowercase()) {
        "pagada" -> Color(0xFF4CAF50) to "PAGADA"
        "vencida" -> Color(0xFFE57373) to "VENCIDA"
        else -> Color(0xFFFFA000) to "PENDIENTE"
    }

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
                Column {
                    Text(
                        text = factura.numeroFactura,
                        color = Gold500,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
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
                        text = textoEstado,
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
                    text = "Cuota: S/. ${factura.montoCuota.toInt()} · Radas: S/. ${factura.montoRadas.toInt()} · Cons.: S/. ${factura.montoConsumos.toInt()}",
                    color = Muted,
                    fontSize = 11.sp
                )
                Text(
                    text = "S/ ${String.format(Locale.US, "%.2f", factura.total)}",
                    color = Gold500,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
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

                if (factura.estado.equals("pendiente", ignoreCase = true)) {
                    Button(
                        onClick = onMarcarPagada,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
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
 * Modal tipo Comprobante / Factura Oficial con Detalle Desglosado Completo.
 */
@Composable
fun DialogFacturaOficial(
    factura: FacturaMensual,
    onDismiss: () -> Unit,
    onMarcarPagada: () -> Unit
) {
    val context = LocalContext.current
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
                // Cabecera con membrete oficial
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Anchor, contentDescription = null, tint = Gold500, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("CLUB NÁUTICO POSEIDÓN", color = Gold500, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("RUC: 20549812341 · Bahía Pucusana", color = Muted, fontSize = 10.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cerrar", tint = Muted)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Gold500.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(12.dp))

                // Ficha de Factura
                Text(
                    text = "FACTURA UNIFICADA MENSUAL",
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

                // Datos del Socio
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
                            Text("Vence: $fechaVencimientoStr", color = Color(0xFFFFA000), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Tabla de Desglose de Conceptos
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
                        Text("S/ ${String.format(Locale.US, "%.2f", item.monto)}", color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    HorizontalDivider(color = Navy700.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 2.dp))
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Subtotal y Total
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal:", color = Muted, fontSize = 12.sp)
                    Text("S/ ${String.format(Locale.US, "%.2f", factura.subtotal)}", color = Ink, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TOTAL A PAGAR:", color = Gold500, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("S/ ${String.format(Locale.US, "%.2f", factura.total)}", color = Gold500, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Botones de acción
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            Toast.makeText(context, "Resumen de factura copiado / listo para imprimir", Toast.LENGTH_SHORT).show()
                        },
                        border = BorderStroke(1.dp, Navy700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = Gold500, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir", color = Ink, fontSize = 12.sp)
                    }

                    if (factura.estado.equals("pendiente", ignoreCase = true)) {
                        Button(
                            onClick = onMarcarPagada,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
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
