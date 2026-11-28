package com.dsm.clubnauticoposeidon.ui.screens.secretaria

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dsm.clubnauticoposeidon.model.AuditoriaSocioItem
import com.dsm.clubnauticoposeidon.model.DetalleAuditoriaSocio
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Ink
import com.dsm.clubnauticoposeidon.ui.theme.Muted
import com.dsm.clubnauticoposeidon.ui.theme.Navy700
import com.dsm.clubnauticoposeidon.ui.theme.Navy800
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val filtrosEstadoSocio = listOf(
    "activo" to "Activos",
    "en_baja" to "En Baja",
    "dado_de_baja" to "Dados de Baja"
)

private data class BadgeSocioInfo(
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
fun AuditoriaSociosScreen(
    onBackClick: () -> Unit,
    viewModel: AuditoriaSociosViewModel = viewModel()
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
                            text = "Auditoría de Socios",
                            color = Gold500,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Historial & Expedientes de Miembros",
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

            // Buscador por nombre, documento o correo
            OutlinedTextField(
                value = state.busquedaQuery,
                onValueChange = { viewModel.onBusquedaChanged(it) },
                placeholder = { Text("Buscar por DNI, PASS, CE, nombre o correo...", color = Muted) },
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
                        label = { Text("Todos (${state.socios.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Gold500,
                            selectedLabelColor = Navy900,
                            containerColor = Navy800,
                            labelColor = Ink
                        )
                    )
                }

                items(filtrosEstadoSocio) { (clave, label) ->
                    val cantidad = state.socios.count { s ->
                        val eClean = s.estadoSocio.trim().lowercase()
                        when (clave) {
                            "activo" -> (eClean == "activo" || eClean == "aprobado") && s.estadoBajaSolicitud != "aprobado" && s.estadoBajaSolicitud != "finalizado_baja"
                            "en_baja" -> s.estadoBajaSolicitud in setOf("pendiente_finanzas", "con_deuda", "pendiente_jefatura")
                            "dado_de_baja" -> eClean in setOf("baja", "inactivo") || s.estadoBajaSolicitud in setOf("aprobado", "finalizado_baja")
                            else -> true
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
            } else if (state.sociosFiltrados.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ManageSearch,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No se encontraron miembros para el criterio seleccionado",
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
                    items(state.sociosFiltrados, key = { it.socioId }) { socio ->
                        TarjetaAuditoriaSocio(
                            socio = socio,
                            cargando = state.cargandoExpediente,
                            onVerExpediente = {
                                viewModel.abrirExpedienteSocio(socio)
                            }
                        )
                    }
                }
            }
        }
    }

    // Modal de Expediente Detallado del Socio
    val expediente = state.expedienteSeleccionado
    if (expediente != null) {
        ExpedienteSocioDialog(
            expediente = expediente,
            onDismiss = { viewModel.cerrarExpediente() }
        )
    }
}

@Composable
fun TarjetaAuditoriaSocio(
    socio: AuditoriaSocioItem,
    cargando: Boolean,
    onVerExpediente: () -> Unit
) {
    val eClean = socio.estadoSocio.trim().lowercase()

    val badgeInfo = when {
        socio.estadoBajaSolicitud in setOf("aprobado", "finalizado_baja") || eClean in setOf("baja", "inactivo") -> BadgeSocioInfo(
            Color(0xFF3A1C1C),
            Color(0xFFE57373),
            "DADO DE BAJA",
            Icons.Default.PersonOff
        )
        socio.estadoBajaSolicitud in setOf("pendiente_finanzas", "con_deuda", "pendiente_jefatura") -> BadgeSocioInfo(
            Color(0xFF3B2F1B),
            Gold500,
            "EN TRÁMITE DE BAJA",
            Icons.Default.HourglassTop
        )
        else -> BadgeSocioInfo(
            Color(0xFF1B4332),
            Color(0xFF4EBA6F),
            "SOCIO ACTIVO",
            Icons.Default.Anchor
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
                    text = socio.nombreCompleto,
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
                text = "Documento: ${socio.dni}  |  Correo: ${socio.correo}",
                color = Muted,
                fontSize = 13.sp
            )

            if (socio.telefono.isNotBlank()) {
                Text(
                    text = "Teléfono: ${socio.telefono}",
                    color = Muted,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onVerExpediente,
                    enabled = !cargando,
                    colors = ButtonDefaults.buttonColors(containerColor = Gold500),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderShared,
                        contentDescription = null,
                        tint = Navy900,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver Expediente", color = Navy900, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ExpedienteSocioDialog(
    expediente: DetalleAuditoriaSocio,
    onDismiss: () -> Unit
) {
    val socio = expediente.socio

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Navy900,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.FolderShared,
                    contentDescription = null,
                    tint = Gold500,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Expediente de Miembro",
                    color = Gold500,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Datos Personales
                Surface(
                    color = Navy800,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Navy700)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(socio.nombreCompleto, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Doc: ${socio.dni}  |  ${socio.correo}", color = Muted, fontSize = 12.sp)
                        if (socio.telefono.isNotBlank()) {
                            Text("Teléfono: ${socio.telefono}", color = Muted, fontSize = 12.sp)
                        }
                    }
                }

                // 2. Resumen Operativo
                Surface(
                    color = Navy800,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Navy700)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.DirectionsBoat, contentDescription = null, tint = Gold500, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Embarcaciones Registradas (${expediente.embarcaciones.size}):",
                                color = Gold500,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        if (expediente.embarcaciones.isEmpty()) {
                            Text("Sin embarcaciones registradas", color = Muted, fontSize = 12.sp)
                        } else {
                            expediente.embarcaciones.forEach { nave ->
                                Text("• ${nave.nombreNave} (Matrícula: ${nave.matricula} - Tipo: ${nave.tipo})", color = Ink, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = Gold500, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Historial de Zarpes (${socio.totalZarpes}):",
                                color = Gold500,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        val ult = expediente.ultimoZarpe
                        if (ult != null) {
                            Text("Último zarpe: ${ult.destino} (${ult.fechaPartida}) - Estado: ${ult.estado.uppercase()}", color = Ink, fontSize = 12.sp)
                        } else {
                            Text("Sin registros de zarpe activos", color = Muted, fontSize = 12.sp)
                        }
                    }
                }

                // 3. Trazabilidad Administrativa (Retiro / Baja)
                val baja = expediente.solicitudBaja
                if (baja != null) {
                    Surface(
                        color = Navy800,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Gold500.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Trazabilidad de Retiro / Baja:", color = Gold500, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Estado: ${baja.estado.uppercase()}", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("Motivo: ${baja.motivo}", color = Muted, fontSize = 12.sp)
                            Text(
                                text = if (baja.tieneDeuda) "Saldo Pendiente: S/ ${String.format(Locale.US, "%.2f", baja.saldoPendiente)}" else "Estado de Deuda: Sin Deudas",
                                color = if (baja.tieneDeuda) Color(0xFFE57373) else Color(0xFF4EBA6F),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (baja.aprobadoJefaturaPor.isNotBlank()) {
                                Text("Aprobado por Jefatura: ${baja.aprobadoJefaturaPor}", color = Gold500, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // 4. Línea de Tiempo
                Text(
                    text = "Línea de Tiempo de Hitos:",
                    color = Gold500,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                if (expediente.lineaTiempoEventos.isEmpty()) {
                    Text("Sin hitos registrados", color = Muted, fontSize = 12.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        expediente.lineaTiempoEventos.forEach { evt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .padding(top = 4.dp)
                                        .clip(CircleShape)
                                        .background(Gold500)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(evt.titulo, color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(evt.descripcion, color = Muted, fontSize = 11.sp)
                                    Text(formatFecha(evt.fecha), color = Gold500, fontSize = 10.sp)
                                }
                            }
                            HorizontalDivider(color = Navy700, thickness = 0.5.dp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Gold500)
            ) {
                Text("Cerrar Expediente", color = Navy900, fontWeight = FontWeight.Bold)
            }
        }
    )
}
