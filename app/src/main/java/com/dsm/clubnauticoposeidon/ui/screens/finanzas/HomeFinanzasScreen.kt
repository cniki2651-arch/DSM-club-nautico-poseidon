package com.dsm.clubnauticoposeidon.ui.screens.finanzas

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Ink
import com.dsm.clubnauticoposeidon.ui.theme.Muted
import com.dsm.clubnauticoposeidon.ui.theme.Navy700
import com.dsm.clubnauticoposeidon.ui.theme.Navy800
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun HomeFinanzasScreen(
    viewModel: HomeFinanzasViewModel = viewModel(),
    onNavigateToFacturacion: () -> Unit,
    onNavigateToPagos: () -> Unit,
    onLogout: () -> Unit,
    onNavigateToLiquidaciones: () -> Unit = {}
) {
    val nombreUsuario by viewModel.nombreUsuario.collectAsState()
    val resumen by viewModel.resumen.collectAsState()
    val ultimasFacturas by viewModel.ultimasFacturas.collectAsState()
    val periodoActual by viewModel.periodoActual.collectAsState()
    val pagosPendientes by viewModel.pagosPendientes.collectAsState()
    val bajasPendientes by viewModel.bajasPendientes.collectAsState()

    val currentDate = remember {
        val localeEs = Locale.Builder().setLanguage("es").setRegion("ES").build()
        val formatter = DateTimeFormatter.ofPattern("'Hoy,' d 'de' MMMM", localeEs)
        LocalDate.now().format(formatter).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(localeEs) else it.toString()
        }
    }

    val formatoSoles = remember {
        NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("es").setRegion("PE").build())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy900)
    ) {
        // Marca de agua
        Icon(
            imageVector = Icons.Default.Anchor,
            contentDescription = null,
            tint = Ink.copy(alpha = 0.05f),
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-30).dp)
        )

        Scaffold(
            containerColor = Color.Transparent
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // ─── CABECERA ───
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Anchor,
                                contentDescription = "Logo Club",
                                tint = Gold500,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Portal de Finanzas",
                                color = Gold500,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(
                            onClick = {
                                viewModel.cerrarSesion()
                                onLogout()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Cerrar sesión",
                                tint = Ink
                            )
                        }
                    }
                }

                // ─── SALUDO Y TÍTULO ───
                item {
                    Column {
                        Text(
                            text = "Bienvenido, $nombreUsuario",
                            color = Ink,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = currentDate, color = Muted, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Panel Financiero",
                            color = Ink,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .width(50.dp)
                                .height(3.dp)
                                .background(Gold500, shape = RoundedCornerShape(2.dp))
                        )
                    }
                }

                // ─── DASHBOARD DE FACTURACIÓN ───
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Navy800),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Navy700)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = Gold500,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Resumen del Periodo $periodoActual",
                                    color = Ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Fila 1: Emitidas y Pagadas
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StatMiniCard(
                                    icono = Icons.Default.Receipt,
                                    titulo = "Emitidas",
                                    valor = "${resumen.totalEmitidas}",
                                    subtitulo = formatoSoles.format(resumen.montoTotalEmitido),
                                    color = Gold500,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniCard(
                                    icono = Icons.Default.CheckCircle,
                                    titulo = "Pagadas",
                                    valor = "${resumen.totalPagadas}",
                                    subtitulo = formatoSoles.format(resumen.montoTotalCobrado),
                                    color = Color(0xFF4CAF50),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Fila 2: Pendientes y Vencidas
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StatMiniCard(
                                    icono = Icons.Default.HourglassTop,
                                    titulo = "Pendientes",
                                    valor = "${resumen.totalPendientes}",
                                    subtitulo = formatoSoles.format(resumen.montoTotalPendiente),
                                    color = Color(0xFFFFA726),
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniCard(
                                    icono = Icons.Default.Warning,
                                    titulo = "Vencidas",
                                    valor = "${resumen.totalVencidas}",
                                    subtitulo = formatoSoles.format(resumen.montoTotalVencido),
                                    color = Color(0xFFE57373),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = Navy700)
                            Spacer(modifier = Modifier.height(12.dp))

                            // Total por cobrar (pendiente + vencido)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Por cobrar (pendiente + vencido)",
                                    color = Muted,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = formatoSoles.format(resumen.montoPorCobrar),
                                    color = Gold500,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // ─── TARJETA DE ACCIÓN: PAGOS POR CONFIRMAR ───
                item {
                    MenuCardFinanzas(
                        titulo = "Pagos por Confirmar",
                        descripcion = if (pagosPendientes.cantidad == 0) {
                            "No hay pagos esperando revisión"
                        } else {
                            "${pagosPendientes.cantidad} pago(s) por " +
                                    "${formatoSoles.format(pagosPendientes.monto)} esperan tu aprobación"
                        },
                        icono = Icons.Default.Paid,
                        destacado = pagosPendientes.cantidad > 0,
                        badge = pagosPendientes.cantidad,
                        onClick = onNavigateToPagos
                    )
                }

                // ─── TARJETA DE ACCIÓN: FACTURACIÓN MENSUAL ───
                item {
                    MenuCardFinanzas(
                        titulo = "Facturación Mensual",
                        descripcion = "Consolida cuota, radas y consumos. Emite facturas individuales o en lote",
                        icono = Icons.AutoMirrored.Filled.ReceiptLong,
                        destacado = true,
                        onClick = onNavigateToFacturacion
                    )
                }

                // ─── TARJETA DE ACCIÓN: LIQUIDACIONES Y BAJAS ───
                item {
                    MenuCardFinanzas(
                        titulo = "Liquidaciones y Bajas",
                        descripcion = if (bajasPendientes == 0) {
                            "No hay solicitudes de baja pendientes"
                        } else {
                            "$bajasPendientes solicitud(es) de baja esperan validación financiera"
                        },
                        icono = Icons.Default.RequestQuote,
                        destacado = true,
                        badge = bajasPendientes,
                        onClick = onNavigateToLiquidaciones
                    )
                }

                // ─── ÚLTIMAS FACTURAS ───
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = Gold500,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Últimas Facturas Emitidas",
                            color = Ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (ultimasFacturas.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Navy800),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Navy700)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Paid,
                                    contentDescription = null,
                                    tint = Muted,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Sin facturas emitidas este periodo",
                                    color = Muted,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Accede a Facturación Mensual para generar la primera consolidación",
                                    color = Muted.copy(alpha = 0.7f),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                } else {
                    items(ultimasFacturas, key = { it.id }) { factura ->
                        NotificacionFacturaCard(factura = factura, formatoSoles = formatoSoles)
                    }
                }

                // ─── PIE DE PÁGINA ───
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalDivider(
                            color = Navy700,
                            thickness = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsBoat,
                                contentDescription = null,
                                tint = Muted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Juntos por un mejor club",
                                color = Muted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── COMPONENTES ───

@Composable
fun StatMiniCard(
    icono: ImageVector,
    titulo: String,
    valor: String,
    subtitulo: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Navy900.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = titulo, color = Muted, fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = valor,
                color = color,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            if (subtitulo.isNotBlank()) {
                Text(
                    text = subtitulo,
                    color = Ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NotificacionFacturaCard(
    factura: NotificacionFactura,
    formatoSoles: NumberFormat
) {
    val formatoFecha = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
    val fechaStr = remember(factura.fechaEmision) {
        if (factura.fechaEmision > 0) formatoFecha.format(Date(factura.fechaEmision)) else "Reciente"
    }

    // El ViewModel ya entrega el estado real (Pagada / Vencida / Pendiente)
    val (badgeColor, badgeText) = when (factura.estado.lowercase()) {
        "pagada" -> Color(0xFF4CAF50) to "Pagada"
        "vencida" -> Color(0xFFE57373) to "Vencida"
        else -> Color(0xFFFFA726) to "Pendiente"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Navy800),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Navy700)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Gold500.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Receipt,
                    contentDescription = null,
                    tint = Gold500,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = factura.numeroFactura.ifBlank { "Factura" },
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = factura.socioNombre,
                    color = Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = fechaStr,
                    color = Muted.copy(alpha = 0.7f),
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatoSoles.format(factura.total),
                    color = Ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun MenuCardFinanzas(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    destacado: Boolean = false,
    badge: Int = 0,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Navy800),
        shape = RoundedCornerShape(16.dp),
        border = if (destacado) {
            BorderStroke(1.5.dp, Gold500)
        } else {
            BorderStroke(1.dp, Navy700)
        }
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Franja lateral dorada
            if (destacado) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxSize()
                        .background(Gold500)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (destacado) Gold500.copy(alpha = 0.15f) else Navy700),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icono,
                            contentDescription = titulo,
                            tint = if (destacado) Gold500 else Muted,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (badge > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Gold500)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$badge",
                                    color = Navy900,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Ir a $titulo",
                            tint = if (destacado) Gold500 else Muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = titulo,
                        color = Ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = descripcion,
                        color = Muted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}