package com.dsm.clubnauticoposeidon.ui.screens.secretaria

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PriceCheck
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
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

private val estadosFiltro = listOf(
    "pendiente_finanzas" to "Pend. Finanzas",
    "con_deuda" to "Con Deuda",
    "pendiente_jefatura" to "Pend. Jefatura",
    "aprobado" to "Baja Finalizada"
)

private val motivosSugeridos = listOf(
    "Venta de embarcación",
    "Traslado de ciudad",
    "Motivos personales",
    "Cambio de residencia",
    "Falta de tiempo"
)

private data class EstadoBadgeInfo(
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
fun BajasLiquidacionesScreen(
    onBackClick: () -> Unit,
    viewModel: BajasLiquidacionesViewModel = viewModel()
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
                            text = "Bajas y Liquidaciones",
                            color = Gold500,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Secretaría & Estados de Cuenta",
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
                onClick = { viewModel.abrirDialogoNuevaBaja() },
                containerColor = Gold500,
                contentColor = Navy900
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Registrar Baja",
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

                items(estadosFiltro) { (clave, label) ->
                    val cantidad = state.solicitudes.count { s ->
                        val eClean = s.estado.trim().lowercase()
                        when (clave) {
                            "aprobado", "finalizado_baja" -> eClean in setOf("aprobado", "finalizado", "finalizado_baja")
                            "pendiente_finanzas" -> eClean in setOf("pendiente_finanzas", "sin_deuda_pend_finanzas")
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
                            imageVector = Icons.Default.PersonRemove,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No se encontraron solicitudes de baja",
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
                    items(state.solicitudesFiltradas, key = { it.id }) { solicitud ->
                        TarjetaBajaLiquidacion(
                            solicitud = solicitud,
                            verificando = state.verificandoDeudaId == solicitud.id,
                            onVerificarDeudas = {
                                viewModel.verificarDeudasSocio(solicitud)
                            }
                        )
                    }
                }
            }
        }
    }

    // Diálogo de Registro de Nueva Baja con Búsqueda Predictiva In-Line
    if (state.mostrarDialogoNuevaBaja) {
        RegistrarBajaDialog(
            state = state,
            guardando = state.guardando,
            onDismiss = { viewModel.cerrarDialogo() },
            onBuscarSocio = { query -> viewModel.buscarSociosParaBaja(query) },
            onSeleccionarSocio = { socio -> viewModel.seleccionarSocioParaBaja(socio) },
            onLimpiarSocio = { viewModel.limpiarSocioSeleccionado() },
            onGuardar = { dni, nombreCompleto, correo, motivo, observaciones, socioId ->
                viewModel.registrarNuevaBaja(
                    dni = dni,
                    nombreCompleto = nombreCompleto,
                    correo = correo,
                    motivo = motivo,
                    observaciones = observaciones,
                    socioId = socioId
                )
            }
        )
    }
}

@Composable
fun TarjetaBajaLiquidacion(
    solicitud: SolicitudBajaLiquidacion,
    verificando: Boolean,
    onVerificarDeudas: () -> Unit
) {
    val estadoClean = solicitud.estado.trim().lowercase()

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

                // Badge de Estado unificado con Material Icons
                val badgeInfo = when {
                    estadoClean in setOf("aprobado", "finalizado", "finalizado_baja") -> EstadoBadgeInfo(
                        Color(0xFF1B4332),
                        Color(0xFF4EBA6F),
                        "BAJA FINALIZADA",
                        Icons.Default.CheckCircle
                    )
                    estadoClean == "con_deuda" -> EstadoBadgeInfo(
                        Color(0xFF3A1C1C),
                        Color(0xFFE57373),
                        "CON DEUDA (S/ ${String.format(Locale.US, "%.2f", solicitud.saldoPendiente)})",
                        Icons.Default.Warning
                    )
                    estadoClean == "pendiente_jefatura" -> EstadoBadgeInfo(
                        Color(0xFF1B3A4B),
                        Color(0xFF81D4FA),
                        "SIN DEUDA · PEND. JEFATURA",
                        Icons.Default.Verified
                    )
                    estadoClean == "observado" -> EstadoBadgeInfo(
                        Color(0xFF3A1C1C),
                        Color(0xFFE57373),
                        "OBSERVADO POR JEFATURA",
                        Icons.Default.Warning
                    )
                    solicitud.deudaVerificada && estadoClean in setOf("pendiente_finanzas", "sin_deuda_pend_finanzas") -> EstadoBadgeInfo(
                        Color(0xFF1B4332),
                        Color(0xFF4EBA6F),
                        "SIN DEUDA · ESPERANDO FINANZAS",
                        Icons.Default.CheckCircle
                    )
                    else -> EstadoBadgeInfo(
                        Navy700,
                        Gold500,
                        "PENDIENTE FINANZAS",
                        Icons.Default.HourglassTop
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

            if (solicitud.observaciones.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Obs: ${solicitud.observaciones}",
                    color = Muted,
                    fontSize = 12.sp
                )
            }

            // Acción de verificación de deudas (solo se muestra cuando la solicitud está en verificación inicial)
            val permiteVerificar = estadoClean == "pendiente_finanzas" && !solicitud.deudaVerificada

            if (permiteVerificar) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onVerificarDeudas,
                        enabled = !verificando,
                        colors = ButtonDefaults.buttonColors(containerColor = Gold500),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (verificando) {
                            CircularProgressIndicator(
                                color = Navy900,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verificando...", color = Navy900, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Default.PriceCheck,
                                contentDescription = null,
                                tint = Navy900,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verificar Deudas", color = Navy900, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RegistrarBajaDialog(
    state: BajasLiquidacionesUiState,
    guardando: Boolean,
    onDismiss: () -> Unit,
    onBuscarSocio: (String) -> Unit,
    onSeleccionarSocio: (UsuarioGestion) -> Unit,
    onLimpiarSocio: () -> Unit,
    onGuardar: (dni: String, nombreCompleto: String, correo: String, motivo: String, observaciones: String, socioId: String) -> Unit
) {
    val socioSel = state.socioSeleccionado

    var documentoInput by remember { mutableStateOf(socioSel?.dni ?: "") }
    var nombreCompletoInput by remember { mutableStateOf(socioSel?.nombreCompleto ?: "") }
    var correoInput by remember { mutableStateOf(socioSel?.correo ?: "") }
    var motivoInput by remember { mutableStateOf("") }
    var observacionesInput by remember { mutableStateOf("") }

    var expandedSugerencias by remember { mutableStateOf(false) }

    // Sincronizar si cambia el socio seleccionado
    LaunchedEffect(socioSel) {
        if (socioSel != null) {
            documentoInput = socioSel.dni
            nombreCompletoInput = socioSel.nombreCompleto
            correoInput = socioSel.correo
            expandedSugerencias = false
        }
    }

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
        title = {
            Text(
                text = "Registrar Solicitud de Baja",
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
                // Card Informativa cuando el socio está seleccionado
                if (socioSel != null) {
                    Surface(
                        color = Gold500.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Gold500)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Gold500,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(socioSel.nombreCompleto, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Doc: ${socioSel.dni}  |  ${socioSel.correo}", color = Muted, fontSize = 12.sp)
                                }
                            }

                            IconButton(
                                onClick = {
                                    onLimpiarSocio()
                                    documentoInput = ""
                                    nombreCompletoInput = ""
                                    correoInput = ""
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cambiar socio",
                                    tint = Gold500
                                )
                            }
                        }
                    }
                } else {
                    // Campo de búsqueda predictiva por Documento / Nombre con Sugerencias In-Line
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = documentoInput,
                            onValueChange = { input ->
                                documentoInput = input
                                onBuscarSocio(input)
                                expandedSugerencias = input.isNotBlank()
                            },
                            label = { Text("Documento del Socio (DNI / PASS / CE)", color = Muted) },
                            placeholder = { Text("Escribe DNI, CE o Nombre...", color = Muted.copy(alpha = 0.6f)) },
                            trailingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = Gold500)
                            },
                            colors = textFieldColors,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Contenedor de Sugerencias In-Line (Dentro del flujo de la tarjeta/diálogo)
                        if (expandedSugerencias && state.sociosSugeridos.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                color = Navy800,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Gold500.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 180.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    state.sociosSugeridos.forEach { socio ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onSeleccionarSocio(socio)
                                                    expandedSugerencias = false
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                tint = Gold500,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = socio.nombreCompleto,
                                                    color = Ink,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "Doc: ${socio.dni}  |  ${socio.correo}",
                                                    color = Gold500,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = Navy700, thickness = 0.5.dp)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = nombreCompletoInput,
                    onValueChange = { nombreCompletoInput = it },
                    readOnly = socioSel != null,
                    label = { Text("Nombres y Apellidos", color = Muted) },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = correoInput,
                    onValueChange = { correoInput = it },
                    readOnly = socioSel != null,
                    label = { Text("Correo Electrónico", color = Muted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                // Motivo de Retiro con Chips Sugeridos
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = motivoInput,
                        onValueChange = { motivoInput = it },
                        label = { Text("Motivo de Retiro / Baja", color = Muted) },
                        placeholder = { Text("Selecciona un motivo rápido o detalla la causa...", color = Muted.copy(alpha = 0.6f)) },
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text("Sugerencias de motivo:", color = Muted, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(4.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        motivosSugeridos.forEach { sug ->
                            InputChip(
                                selected = motivoInput == sug,
                                onClick = { motivoInput = sug },
                                label = { Text(sug, color = Ink, fontSize = 11.sp) },
                                colors = InputChipDefaults.inputChipColors(
                                    containerColor = Navy800,
                                    labelColor = Ink
                                ),
                                border = InputChipDefaults.inputChipBorder(
                                    borderColor = if (motivoInput == sug) Gold500 else Muted,
                                    borderWidth = 1.dp,
                                    enabled = true,
                                    selected = motivoInput == sug
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = observacionesInput,
                    onValueChange = { observacionesInput = it },
                    label = { Text("Observaciones Adicionales (Opcional)", color = Muted) },
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onGuardar(
                        documentoInput,
                        nombreCompletoInput,
                        correoInput,
                        motivoInput,
                        observacionesInput,
                        socioSel?.id ?: ""
                    )
                },
                enabled = !guardando,
                colors = ButtonDefaults.buttonColors(containerColor = Gold500)
            ) {
                if (guardando) {
                    CircularProgressIndicator(color = Navy900, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Registrar Solicitud", color = Navy900, fontWeight = FontWeight.Bold)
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
