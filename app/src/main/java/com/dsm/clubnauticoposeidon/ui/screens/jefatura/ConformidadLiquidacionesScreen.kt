package com.dsm.clubnauticoposeidon.ui.screens.jefatura

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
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

private val estadosFiltroJefatura = listOf(
    "pendiente_jefatura" to "Pendientes",
    "aprobado" to "Aprobadas",
    "observado" to "Observadas"
)

private data class BadgeJefaturaInfo(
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
fun ConformidadLiquidacionesScreen(
    onBackClick: () -> Unit,
    viewModel: ConformidadLiquidacionesViewModel = viewModel()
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
                            text = "Conformidad de Liquidaciones",
                            color = Gold500,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Jefatura & Bajas Definitivas",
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

            // Buscador por socio, correo o DNI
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

            // Chips de Filtro por Estado en Jefatura
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(estadosFiltroJefatura) { (clave, label) ->
                    val cantidad = state.solicitudes.count { it.estado == clave }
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
                            imageVector = Icons.Default.FactCheck,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No se encontraron liquidaciones para revisión",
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
                        TarjetaConformidadLiquidacion(
                            solicitud = solicitud,
                            procesando = state.procesandoId == solicitud.id,
                            onDarConformidad = {
                                viewModel.abrirDialogoConfirmar(solicitud)
                            },
                            onObservar = {
                                viewModel.abrirDialogoObservar(solicitud)
                            }
                        )
                    }
                }
            }
        }
    }

    // Diálogo Modal de Confirmación de Conformidad
    val solConf = state.solicitudAConfirmar
    if (solConf != null) {
        ConfirmarConformidadDialog(
            solicitud = solConf,
            procesando = state.procesandoId == solConf.id,
            onDismiss = { viewModel.cerrarDialogoConfirmar() },
            onConfirmar = {
                viewModel.darConformidad(solConf)
            }
        )
    }

    // Diálogo de Observación de Liquidación
    val solObs = state.solicitudObservar
    if (solObs != null) {
        ObservarLiquidacionDialog(
            solicitud = solObs,
            procesando = state.procesandoId == solObs.id,
            onDismiss = { viewModel.cerrarDialogoObservar() },
            onConfirmar = { obs ->
                viewModel.observarLiquidacion(solObs, obs)
            }
        )
    }
}

@Composable
fun TarjetaConformidadLiquidacion(
    solicitud: SolicitudBajaLiquidacion,
    procesando: Boolean,
    onDarConformidad: () -> Unit,
    onObservar: () -> Unit
) {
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

                // Badge del Estado de Jefatura
                val badgeInfo = when (solicitud.estado) {
                    "aprobado" -> BadgeJefaturaInfo(
                        Color(0xFF1B4332),
                        Color(0xFF4EBA6F),
                        "CONFORMIDAD OTORGADA",
                        Icons.Default.CheckCircle
                    )
                    "observado" -> BadgeJefaturaInfo(
                        Color(0xFF3A1C1C),
                        Color(0xFFE57373),
                        "OBSERVADO POR JEFATURA",
                        Icons.Default.Warning
                    )
                    else -> BadgeJefaturaInfo(
                        Color(0xFF1B3A4B),
                        Color(0xFF81D4FA),
                        "SIN DEUDA · PEND. JEFATURA",
                        Icons.Default.Verified
                    )
                }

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
                    text = "Motivo de Baja: ${solicitud.motivo}",
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Resumen de Cero Deuda y Monto Liquidación
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = Navy900,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Navy700)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Estado de Deuda:",
                            color = Muted,
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (solicitud.tieneDeuda) "Con Deuda Pendiente" else "Sin Deudas (S/ 0.00)",
                            color = if (solicitud.tieneDeuda) Color(0xFFE57373) else Color(0xFF4EBA6F),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Liquidación Final:",
                            color = Muted,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "S/ ${String.format(Locale.US, "%.2f", solicitud.montoLiquidacion)}",
                            color = Gold500,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (solicitud.observacionJefatura.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Observación de Jefatura: ${solicitud.observacionJefatura}",
                    color = Color(0xFFE57373),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Botones de Acción para Jefatura cuando está en "pendiente_jefatura"
            if (solicitud.estado == "pendiente_jefatura") {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onObservar,
                        enabled = !procesando,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFE57373)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE57373))
                    ) {
                        Text("Observar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onDarConformidad,
                        enabled = !procesando && !solicitud.tieneDeuda && solicitud.saldoPendiente <= 0.0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Gold500)
                    ) {
                        if (procesando) {
                            CircularProgressIndicator(
                                color = Navy900,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Dar Conformidad", color = Navy900, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmarConformidadDialog(
    solicitud: SolicitudBajaLiquidacion,
    procesando: Boolean,
    onDismiss: () -> Unit,
    onConfirmar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!procesando) onDismiss() },
        containerColor = Navy900,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = Gold500,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Confirmar Conformidad de Liquidación",
                    color = Gold500,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Esta acción es definitiva. Al dar la conformidad final, el socio pasará oficialmente a estado de baja e inactivo en el club.",
                    color = Ink,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                // Resumen compacto del socio
                Surface(
                    color = Navy800,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Gold500.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = solicitud.socioNombre.ifBlank { "Socio DNI: ${solicitud.dni}" },
                            color = Ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Documento: ${solicitud.dni}  |  ${solicitud.correo}",
                            color = Muted,
                            fontSize = 12.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Estado de Deuda:",
                                color = Muted,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Sin Deudas (S/ 0.00)",
                                color = Color(0xFF4EBA6F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Liquidación Final:",
                                color = Muted,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "S/ ${String.format(Locale.US, "%.2f", solicitud.montoLiquidacion)}",
                                color = Gold500,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                enabled = !procesando,
                colors = ButtonDefaults.buttonColors(containerColor = Gold500)
            ) {
                if (procesando) {
                    CircularProgressIndicator(color = Navy900, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Sí, Dar Conformidad", color = Navy900, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !procesando
            ) {
                Text("Cancelar", color = Color.White)
            }
        }
    )
}

@Composable
fun ObservarLiquidacionDialog(
    solicitud: SolicitudBajaLiquidacion,
    procesando: Boolean,
    onDismiss: () -> Unit,
    onConfirmar: (String) -> Unit
) {
    var observacionInput by remember { mutableStateOf("") }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFFE57373),
        unfocusedBorderColor = Muted,
        focusedTextColor = Ink,
        unfocusedTextColor = Ink,
        cursorColor = Color(0xFFE57373)
    )

    AlertDialog(
        onDismissRequest = { if (!procesando) onDismiss() },
        containerColor = Navy900,
        title = {
            Text(
                text = "Observar Solicitud de Baja",
                color = Color(0xFFE57373),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Socio: ${solicitud.socioNombre} (DNI: ${solicitud.dni})",
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Ingresa el motivo de observación para que el área correspondiente regularice la cuenta del socio:",
                    color = Muted,
                    fontSize = 12.sp
                )

                OutlinedTextField(
                    value = observacionInput,
                    onValueChange = { observacionInput = it },
                    label = { Text("Motivo de Observación", color = Muted) },
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(observacionInput) },
                enabled = !procesando && observacionInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE57373))
            ) {
                if (procesando) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Confirmar Observación", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !procesando
            ) {
                Text("Cancelar", color = Color.White)
            }
        }
    )
}
