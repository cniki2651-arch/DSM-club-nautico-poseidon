package com.dsm.clubnauticoposeidon.ui.screens.finanzas

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Ink
import com.dsm.clubnauticoposeidon.ui.theme.Muted
import com.dsm.clubnauticoposeidon.ui.theme.Navy700
import com.dsm.clubnauticoposeidon.ui.theme.Navy800
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val estadosFiltroFinanzas = listOf(
    "pendiente_finanzas" to "Por Validar",
    "con_deuda" to "Con Deuda",
    "pendiente_jefatura" to "Enviadas a Jefatura"
)

private data class BadgeFinanzasInfo(
    val colorBg: Color,
    val colorText: Color,
    val texto: String,
    val icono: ImageVector
)

private fun formatFecha(timestamp: Long): String {
    if (timestamp <= 0) return "N/A"
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanzasLiquidacionesScreen(
    onBackClick: () -> Unit,
    viewModel: FinanzasLiquidacionesViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.mensaje) {
        state.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Liquidaciones y Bajas",
                            color = Gold500,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Validación Financiera y Deudas",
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
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Buscador
            OutlinedTextField(
                value = state.busquedaQuery,
                onValueChange = { viewModel.onBusquedaChanged(it) },
                placeholder = { Text("Buscar por socio, correo o DNI...", color = Muted) },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Gold500
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Gold500,
                    unfocusedBorderColor = Muted,
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink,
                    cursorColor = Gold500
                ),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Chips de Filtro por Estado
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = state.filtroEstado == null,
                        onClick = { viewModel.onFiltroEstadoChanged(null) },
                        label = { Text("Todas (${state.solicitudes.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Gold500,
                            selectedLabelColor = Navy900,
                            containerColor = Navy800,
                            labelColor = Ink
                        )
                    )
                }

                items(estadosFiltroFinanzas) { (clave, label) ->
                    val cantidad = state.solicitudes.count { s ->
                        val eClean = s.estado.trim().lowercase()
                        when (clave) {
                            "pendiente_jefatura" -> eClean in setOf("pendiente_jefatura", "aprobado")
                            else -> eClean == clave
                        }
                    }
                    FilterChip(
                        selected = state.filtroEstado == clave,
                        onClick = {
                            viewModel.onFiltroEstadoChanged(if (state.filtroEstado == clave) null else clave)
                        },
                        label = { Text("$label ($cantidad)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Gold500,
                            selectedLabelColor = Navy900,
                            containerColor = Navy800,
                            labelColor = Ink
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Contenido Principal
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Gold500)
                }
            } else if (state.solicitudesFiltradas.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.RequestQuote,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No se encontraron liquidaciones para validación",
                            color = Muted,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.solicitudesFiltradas, key = { it.id }) { solicitud ->
                        TarjetaFinanzasLiquidacion(
                            solicitud = solicitud,
                            procesando = state.procesandoId == solicitud.id,
                            cargandoAuditoria = state.cargandoAuditoria && state.solicitudValidar?.id == solicitud.id,
                            onValidar = { viewModel.abrirDialogoValidar(solicitud) },
                            onRegistrarDeuda = { viewModel.abrirDialogoDeuda(solicitud) }
                        )
                    }
                }
            }
        }
    }

    // Diálogo Validar y Derivar a Jefatura con Auditoría Real
    val solVal = state.solicitudValidar
    if (solVal != null) {
        ValidarLiquidacionDialog(
            solicitud = solVal,
            cargandoAuditoria = state.cargandoAuditoria,
            saldoReal = state.saldoRealAuditoria,
            facturasPendientes = state.facturasPendientesAuditoria,
            procesando = state.procesandoId == solVal.id,
            onDismiss = { viewModel.cerrarDialogoValidar() },
            onConfirmarValidas = { monto -> viewModel.validarYDerivar(solVal, monto) },
            onRegistrarDeudaDirecta = { saldo -> viewModel.registrarDeuda(solVal, saldo) }
        )
    }

    // Diálogo Registrar Deuda
    val solDeu = state.solicitudDeuda
    if (solDeu != null) {
        RegistrarDeudaFinanzasDialog(
            solicitud = solDeu,
            procesando = state.procesandoId == solDeu.id,
            onDismiss = { viewModel.cerrarDialogoDeuda() },
            onConfirmar = { saldo -> viewModel.registrarDeuda(solDeu, saldo) }
        )
    }
}

@Composable
fun TarjetaFinanzasLiquidacion(
    solicitud: SolicitudBajaLiquidacion,
    procesando: Boolean,
    cargandoAuditoria: Boolean,
    onValidar: () -> Unit,
    onRegistrarDeuda: () -> Unit
) {
    val eClean = solicitud.estado.trim().lowercase()

    val badgeInfo = when {
        eClean in setOf("pendiente_jefatura", "aprobado") -> BadgeFinanzasInfo(
            Color(0xFF1B3A4B),
            Color(0xFF81D4FA),
            "ENVIADA A JEFATURA",
            Icons.Default.Verified
        )
        eClean == "con_deuda" -> BadgeFinanzasInfo(
            Color(0xFF3A1C1C),
            Color(0xFFE57373),
            "CON DEUDA (S/ ${String.format(Locale.US, "%.2f", solicitud.saldoPendiente)})",
            Icons.Default.Warning
        )
        else -> BadgeFinanzasInfo(
            Navy700,
            Gold500,
            "POR VALIDAR",
            Icons.Default.HourglassTop
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Navy800),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Gold500.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = solicitud.socioNombre.ifBlank { "Socio Doc: ${solicitud.dni}" },
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    color = badgeInfo.colorBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = badgeInfo.icono,
                            contentDescription = null,
                            tint = badgeInfo.colorText,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = badgeInfo.texto,
                            color = badgeInfo.colorText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Documento: ${solicitud.dni}  |  Correo: ${solicitud.correo}",
                color = Muted,
                fontSize = 13.sp
            )
            Text(
                text = "Fecha Solicitud: ${formatFecha(solicitud.fechaSolicitud)}",
                color = Muted,
                fontSize = 12.sp
            )

            if (solicitud.motivo.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Motivo: ${solicitud.motivo}",
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (solicitud.validadoFinanzasPor.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Validado por Finanzas: ${solicitud.validadoFinanzasPor}",
                    color = Gold500,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Botones de Acción para Finanzas en solicitudes pendientes o con deuda
            if (eClean == "pendiente_finanzas" || eClean == "con_deuda") {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRegistrarDeuda,
                        enabled = !procesando && !cargandoAuditoria,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFE57373)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE57373))
                    ) {
                        Text("Registrar Deuda", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onValidar,
                        enabled = !procesando && !cargandoAuditoria,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Gold500)
                    ) {
                        if (cargandoAuditoria) {
                            CircularProgressIndicator(
                                color = Navy900,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else if (procesando) {
                            CircularProgressIndicator(
                                color = Navy900,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Validar y Derivar", color = Navy900, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ValidarLiquidacionDialog(
    solicitud: SolicitudBajaLiquidacion,
    cargandoAuditoria: Boolean,
    saldoReal: Double,
    facturasPendientes: List<com.dsm.clubnauticoposeidon.model.FacturaMensual>,
    procesando: Boolean,
    onDismiss: () -> Unit,
    onConfirmarValidas: (Double) -> Unit,
    onRegistrarDeudaDirecta: (Double) -> Unit
) {
    var montoInput by remember { mutableStateOf(if (solicitud.montoLiquidacion > 0.0) solicitud.montoLiquidacion.toString() else "0.00") }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Gold500,
        unfocusedBorderColor = Muted,
        focusedTextColor = Ink,
        unfocusedTextColor = Ink,
        cursorColor = Gold500
    )

    androidx.compose.ui.window.Dialog(onDismissRequest = { if (!procesando && !cargandoAuditoria) onDismiss() }) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Navy900),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Gold500.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        tint = Gold500,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Auditoría Financiera y Validación",
                        color = Gold500,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }

                if (cargandoAuditoria) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Gold500)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Consultando facturas pendientes...", color = Muted, fontSize = 13.sp)
                        }
                    }
                } else if (saldoReal > 0.0) {
                    // SE ENCONTRARON DEUDAS PENDIENTES
                    Surface(
                        color = Color(0xFF3A1C1C),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE57373))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFE57373),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Deuda detectada: S/ ${String.format(Locale.US, "%.2f", saldoReal)}",
                                    color = Color(0xFFE57373),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Text(
                                text = "El socio registra comprobantes pendientes o vencidos en el sistema de facturación. No se puede derivar a Jefatura hasta regularizar.",
                                color = Ink,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )

                            if (facturasPendientes.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Facturas adeudadas:", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                facturasPendientes.take(3).forEach { fac ->
                                    Text("• ${fac.numeroFactura} (${fac.periodo}) - S/ ${String.format(Locale.US, "%.2f", fac.total)} [${fac.estado}]", color = Ink, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !procesando
                        ) {
                            Text("Cancelar", color = Color.White)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onRegistrarDeudaDirecta(saldoReal) },
                            enabled = !procesando,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE57373)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (procesando) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Registrar Deuda en Solicitud", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // ESTADO DE CUENTA LIMPIO (SIN DEUDAS)
                    Surface(
                        color = Color(0xFF1B4332),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF4EBA6F))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = Color(0xFF4EBA6F),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Estado de cuenta limpio: S/ 0.00 pendientes. El socio está a paz y salvo.",
                                color = Color(0xFF4EBA6F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    OutlinedTextField(
                        value = montoInput,
                        onValueChange = { montoInput = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Monto de Liquidación Final (S/)", color = Muted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !procesando
                        ) {
                            Text("Cancelar", color = Color.White)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val monto = montoInput.toDoubleOrNull() ?: 0.0
                                onConfirmarValidas(monto)
                            },
                            enabled = !procesando,
                            colors = ButtonDefaults.buttonColors(containerColor = Gold500),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (procesando) {
                                CircularProgressIndicator(color = Navy900, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Sí, Validar y Derivar", color = Navy900, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RegistrarDeudaFinanzasDialog(
    solicitud: SolicitudBajaLiquidacion,
    procesando: Boolean,
    onDismiss: () -> Unit,
    onConfirmar: (Double) -> Unit
) {
    var saldoInput by remember { mutableStateOf(if (solicitud.saldoPendiente > 0.0) solicitud.saldoPendiente.toString() else "") }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFFE57373),
        unfocusedBorderColor = Muted,
        focusedTextColor = Ink,
        unfocusedTextColor = Ink,
        cursorColor = Color(0xFFE57373)
    )

    androidx.compose.ui.window.Dialog(onDismissRequest = { if (!procesando) onDismiss() }) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Navy900),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFE57373).copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Registrar Deuda Pendiente",
                    color = Color(0xFFE57373),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Text(
                    text = "Socio: ${solicitud.socioNombre} (Doc: ${solicitud.dni})",
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Ingresa el saldo pendiente o montos por regularizar detectados en el sistema de finanzas:",
                    color = Muted,
                    fontSize = 12.sp
                )

                OutlinedTextField(
                    value = saldoInput,
                    onValueChange = { saldoInput = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Saldo Pendiente (S/)", color = Muted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !procesando
                    ) {
                        Text("Cancelar", color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val saldo = saldoInput.toDoubleOrNull() ?: 0.0
                            onConfirmar(saldo)
                        },
                        enabled = !procesando && (saldoInput.toDoubleOrNull() ?: 0.0) > 0.0,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE57373)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (procesando) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Registrar Deuda", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
