package com.dsm.clubnauticoposeidon.ui.screens.secretaria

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Reply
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
import com.dsm.clubnauticoposeidon.model.ReclamoConsulta
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Ink
import com.dsm.clubnauticoposeidon.ui.theme.Muted
import com.dsm.clubnauticoposeidon.ui.theme.Navy700
import com.dsm.clubnauticoposeidon.ui.theme.Navy800
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val estadosFiltroGestion = listOf(
    "pendiente" to "Pendientes",
    "en_revision" to "En Revisión",
    "atendido" to "Atendidos"
)

private data class BadgeGestionInfo(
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
fun GestionReclamosScreen(
    onBackClick: () -> Unit,
    viewModel: GestionReclamosViewModel = viewModel()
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
                            text = "Gestión de Reclamos",
                            color = Gold500,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Atención y Seguimiento de Tickets",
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

            // Buscador en tiempo real
            OutlinedTextField(
                value = state.busquedaQuery,
                onValueChange = { viewModel.onBusquedaChanged(it) },
                placeholder = { Text("Buscar por socio, DNI, PASS, CE, asunto...", color = Muted) },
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
                        label = { Text("Todos (${state.reclamos.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Gold500,
                            selectedLabelColor = Navy900,
                            containerColor = Navy800,
                            labelColor = Ink
                        )
                    )
                }

                items(estadosFiltroGestion) { (clave, label) ->
                    val cantidad = state.reclamos.count { it.estado == clave }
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
            } else if (state.reclamosFiltrados.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Forum,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No se encontraron tickets de reclamo o consulta",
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
                    items(state.reclamosFiltrados, key = { it.id }) { reclamo ->
                        TarjetaGestionReclamo(
                            reclamo = reclamo,
                            procesando = state.procesandoId == reclamo.id,
                            onMarcarEnRevision = {
                                viewModel.abrirDialogoRevision(reclamo)
                            },
                            onResponder = {
                                viewModel.abrirDialogoResponder(reclamo)
                            }
                        )
                    }
                }
            }
        }
    }

    // Diálogo Modal de Confirmación de Paso a Revisión
    val ticketRev = state.ticketParaRevision
    if (ticketRev != null) {
        ConfirmarRevisionDialog(
            reclamo = ticketRev,
            procesando = state.procesandoId == ticketRev.id,
            onDismiss = { viewModel.cerrarDialogoRevision() },
            onConfirmar = {
                viewModel.confirmarRevision(ticketRev)
            }
        )
    }

    // Diálogo Modal para Responder Reclamo / Consulta
    val recResp = state.reclamoResponder
    if (recResp != null) {
        ResponderReclamoDialog(
            reclamo = recResp,
            procesando = state.procesandoId == recResp.id,
            onDismiss = { viewModel.cerrarDialogoResponder() },
            onConfirmar = { respuesta ->
                viewModel.responderReclamo(recResp.id, respuesta)
            }
        )
    }
}

@Composable
fun TarjetaGestionReclamo(
    reclamo: ReclamoConsulta,
    procesando: Boolean,
    onMarcarEnRevision: () -> Unit,
    onResponder: () -> Unit
) {
    val eClean = reclamo.estado.trim().lowercase()

    val badgeInfo = when (eClean) {
        "atendido" -> BadgeGestionInfo(
            Color(0xFF1B4332),
            Color(0xFF4EBA6F),
            "ATENDIDO",
            Icons.Default.CheckCircle
        )
        "en_revision" -> BadgeGestionInfo(
            Color(0xFF1B3A4B),
            Color(0xFF81D4FA),
            "EN REVISIÓN",
            Icons.Default.RateReview
        )
        else -> BadgeGestionInfo(
            Navy700,
            Gold500,
            "PENDIENTE",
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (reclamo.tipo == "Reclamo") Color(0xFF3A1C1C) else Color(0xFF1B3A4B),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = reclamo.tipo.uppercase(),
                            color = if (reclamo.tipo == "Reclamo") Color(0xFFE57373) else Color(0xFF81D4FA),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = reclamo.categoria,
                        color = Muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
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

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Socio: ${reclamo.socioNombre.ifBlank { "Sin nombre" }} (Doc: ${reclamo.documento})",
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Correo: ${reclamo.correo}",
                color = Muted,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = reclamo.asunto,
                color = Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = reclamo.descripcion,
                color = Muted,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Enviado: ${formatFecha(reclamo.fechaCreacion)}",
                color = Muted,
                fontSize = 11.sp
            )

            // Bloque de Respuesta si ya fue atendido
            if (eClean == "atendido" || reclamo.respuestaSecretaria.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = Navy900,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Gold500.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Respuesta Oficial de Secretaría",
                                color = Gold500,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (reclamo.fechaRespuesta > 0) {
                                Text(
                                    text = formatFecha(reclamo.fechaRespuesta),
                                    color = Muted,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Text(
                            text = reclamo.respuestaSecretaria,
                            color = Ink,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )

                        if (reclamo.atendidoPor.isNotBlank()) {
                            Text(
                                text = "Atendido por: ${reclamo.atendidoPor}",
                                color = Muted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // Botones de Acción para Secretaría si no está atendido
            if (eClean != "atendido") {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (eClean == "pendiente") {
                        OutlinedButton(
                            onClick = onMarcarEnRevision,
                            enabled = !procesando,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF81D4FA)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF81D4FA))
                        ) {
                            Text("En Revisión", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = onResponder,
                        enabled = !procesando,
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
                            Icon(
                                imageVector = Icons.Default.Reply,
                                contentDescription = null,
                                tint = Navy900,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Responder", color = Navy900, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmarRevisionDialog(
    reclamo: ReclamoConsulta,
    procesando: Boolean,
    onDismiss: () -> Unit,
    onConfirmar: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = { if (!procesando) onDismiss() }) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Navy900),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Gold500.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.RateReview,
                        contentDescription = null,
                        tint = Gold500,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Confirmar Paso a Revisión",
                        color = Gold500,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }

                Text(
                    text = "Este ticket pasará al estado En Revisión para notificar al socio que su caso está siendo evaluado activamente por Secretaría.",
                    color = Ink,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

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
                        Text(
                            text = "Socio: ${reclamo.socioNombre.ifBlank { "Sin nombre" }}",
                            color = Ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Tipo: ${reclamo.tipo.uppercase()}  |  Categoría: ${reclamo.categoria}",
                            color = Gold500,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Asunto: ${reclamo.asunto}",
                            color = Muted,
                            fontSize = 12.sp
                        )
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
                        onClick = onConfirmar,
                        enabled = !procesando,
                        colors = ButtonDefaults.buttonColors(containerColor = Gold500),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (procesando) {
                            CircularProgressIndicator(color = Navy900, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Sí, Marcar en Revisión", color = Navy900, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResponderReclamoDialog(
    reclamo: ReclamoConsulta,
    procesando: Boolean,
    onDismiss: () -> Unit,
    onConfirmar: (String) -> Unit
) {
    var respuestaInput by remember { mutableStateOf("") }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Gold500,
        unfocusedBorderColor = Muted,
        focusedTextColor = Ink,
        unfocusedTextColor = Ink,
        cursorColor = Gold500
    )

    AlertDialog(
        onDismissRequest = { if (!procesando) onDismiss() },
        containerColor = Navy900,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Responder ${reclamo.tipo}",
                color = Gold500,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Resumen del socio y ticket
                Surface(
                    color = Navy800,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Navy700)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Socio: ${reclamo.socioNombre} (Doc: ${reclamo.documento})", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Asunto: ${reclamo.asunto}", color = Gold500, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text("Descripción: ${reclamo.descripcion}", color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = respuestaInput,
                    onValueChange = { respuestaInput = it },
                    label = { Text("Respuesta Oficial de Secretaría", color = Muted) },
                    placeholder = { Text("Redacta la respuesta que recibirá el socio...", color = Muted.copy(alpha = 0.6f)) },
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(respuestaInput) },
                enabled = !procesando && respuestaInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold500)
            ) {
                if (procesando) {
                    CircularProgressIndicator(color = Navy900, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Enviar Respuesta", color = Navy900, fontWeight = FontWeight.Bold)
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
