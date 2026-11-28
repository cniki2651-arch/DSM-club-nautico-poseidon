package com.dsm.clubnauticoposeidon.ui.screens.Socios

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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

private val estadosFiltroReclamos = listOf(
    "pendiente" to "Pendientes",
    "en_revision" to "En Revisión",
    "atendido" to "Atendidos"
)

private val tiposReclamo = listOf("Consulta", "Reclamo")
private val categoriasReclamo = listOf(
    "Atención y Secretaría",
    "Facturación y Cuotas",
    "Servicios del Club",
    "Instalaciones",
    "Otro"
)

private data class BadgeReclamoInfo(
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
fun MisReclamosScreen(
    onBackClick: () -> Unit,
    viewModel: MisReclamosViewModel = viewModel()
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
                            text = "Reclamos y Consultas",
                            color = Gold500,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Atención al Socio",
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.abrirDialogoNuevo() },
                containerColor = Gold500,
                contentColor = Navy900
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Nuevo Reclamo",
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        containerColor = Navy900
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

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

                items(estadosFiltroReclamos) { (clave, label) ->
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
                            text = "No tienes consultas ni reclamos registrados",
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
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(state.reclamosFiltrados, key = { it.id }) { reclamo ->
                        TarjetaReclamoSocio(reclamo = reclamo)
                    }
                }
            }
        }
    }

    // Diálogo Nuevo Reclamo / Consulta
    if (state.mostrarDialogoNuevo) {
        NuevoReclamoDialog(
            guardando = state.guardando,
            onDismiss = { viewModel.cerrarDialogoNuevo() },
            onGuardar = { tipo, categoria, asunto, descripcion ->
                viewModel.crearReclamoConsulta(tipo, categoria, asunto, descripcion)
            }
        )
    }
}

@Composable
fun TarjetaReclamoSocio(reclamo: ReclamoConsulta) {
    val eClean = reclamo.estado.trim().lowercase()

    val badgeInfo = when (eClean) {
        "atendido" -> BadgeReclamoInfo(
            Color(0xFF1B4332),
            Color(0xFF4EBA6F),
            "ATENDIDO",
            Icons.Default.CheckCircle
        )
        "en_revision" -> BadgeReclamoInfo(
            Color(0xFF1B3A4B),
            Color(0xFF81D4FA),
            "EN REVISIÓN",
            Icons.Default.RateReview
        )
        else -> BadgeReclamoInfo(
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

            // Respuesta de Secretaría si ya fue atendido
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
                                text = "Respuesta de Secretaría",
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
                            text = reclamo.respuestaSecretaria.ifBlank { "Sin observaciones adicionales." },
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NuevoReclamoDialog(
    guardando: Boolean,
    onDismiss: () -> Unit,
    onGuardar: (tipo: String, categoria: String, asunto: String, descripcion: String) -> Unit
) {
    var tipoSeleccionado by remember { mutableStateOf(tiposReclamo[0]) } // "Consulta" o "Reclamo"
    var categoriaSeleccionada by remember { mutableStateOf(categoriasReclamo[0]) }
    var asuntoInput by remember { mutableStateOf("") }
    var descripcionInput by remember { mutableStateOf("") }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Gold500,
        unfocusedBorderColor = Muted,
        focusedTextColor = Ink,
        unfocusedTextColor = Ink,
        cursorColor = Gold500
    )

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        containerColor = Navy900,
        shape = RoundedCornerShape(16.dp),
        title = {
            Surface(
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Nueva Consulta o Reclamo",
                        color = Gold500,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Surface(
                        color = Gold500.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Remitente: Socio Titular",
                            color = Gold500,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        text = {
            Surface(
                color = Navy800,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Gold500.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Selector de Tipo (Cards lado a lado con iconos)
                    Text("Tipo de Solicitud", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val esConsulta = tipoSeleccionado == "Consulta"
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tipoSeleccionado = "Consulta" },
                            colors = CardDefaults.cardColors(
                                containerColor = if (esConsulta) Gold500.copy(alpha = 0.15f) else Navy900
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, if (esConsulta) Gold500 else Navy700)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Help,
                                    contentDescription = null,
                                    tint = if (esConsulta) Gold500 else Muted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Consulta",
                                    color = if (esConsulta) Gold500 else Ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        val esReclamo = tipoSeleccionado == "Reclamo"
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tipoSeleccionado = "Reclamo" },
                            colors = CardDefaults.cardColors(
                                containerColor = if (esReclamo) Color(0xFFE57373).copy(alpha = 0.15f) else Navy900
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, if (esReclamo) Color(0xFFE57373) else Navy700)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ReportProblem,
                                    contentDescription = null,
                                    tint = if (esReclamo) Color(0xFFE57373) else Muted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Reclamo",
                                    color = if (esReclamo) Color(0xFFE57373) else Ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    // 2. Selector de Categoría (FlowRow de Chips)
                    Text("Categoría del Asunto", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        categoriasReclamo.forEach { cat ->
                            val seleccionado = categoriaSeleccionada == cat
                            FilterChip(
                                selected = seleccionado,
                                onClick = { categoriaSeleccionada = cat },
                                label = { Text(cat, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Gold500,
                                    selectedLabelColor = Navy900,
                                    containerColor = Navy900,
                                    labelColor = Ink
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = if (seleccionado) Gold500 else Navy700,
                                    borderWidth = 1.dp,
                                    enabled = true,
                                    selected = seleccionado
                                )
                            )
                        }
                    }

                    // 3. Asunto
                    OutlinedTextField(
                        value = asuntoInput,
                        onValueChange = { if (it.length <= 80) asuntoInput = it },
                        label = { Text("Asunto", color = Muted) },
                        placeholder = { Text("Breve resumen...", color = Muted.copy(alpha = 0.6f)) },
                        singleLine = true,
                        colors = textFieldColors,
                        supportingText = { Text("${asuntoInput.length}/80", color = Muted, fontSize = 10.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 4. Descripción Detallada
                    OutlinedTextField(
                        value = descripcionInput,
                        onValueChange = { if (it.length <= 300) descripcionInput = it },
                        label = { Text("Descripción Detallada", color = Muted) },
                        placeholder = { Text("Explícanos los detalles de tu caso...", color = Muted.copy(alpha = 0.6f)) },
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        supportingText = { Text("${descripcionInput.length}/300", color = Muted, fontSize = 10.sp) }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGuardar(tipoSeleccionado, categoriaSeleccionada, asuntoInput, descripcionInput) },
                enabled = !guardando && asuntoInput.isNotBlank() && descripcionInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold500)
            ) {
                if (guardando) {
                    CircularProgressIndicator(color = Navy900, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Enviar Solicitud", color = Navy900, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !guardando
            ) {
                Text("Cancelar", color = Color.White)
            }
        }
    )
}
