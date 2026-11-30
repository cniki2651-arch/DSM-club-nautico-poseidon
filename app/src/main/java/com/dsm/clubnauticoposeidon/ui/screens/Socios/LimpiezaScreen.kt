package com.dsm.clubnauticoposeidon.ui.screens.Socios

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsm.clubnauticoposeidon.data.repository.CatalogoRepository
import com.dsm.clubnauticoposeidon.data.repository.EmbarcacionLocalRepository
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.catch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

// Horario de atención para programar el servicio (hora de inicio y hora de fin, 24 h)
private const val HORA_INICIO = 8
private const val HORA_FIN = 17

private data class OpcionLimpieza(
    val nombre: String,
    val descripcion: String,
    val precios: Map<String, Double>
)

// Se usan solo si el catálogo de Firestore aún no tiene el módulo "limpieza".
// Montos de ejemplo: reemplazar por las tarifas reales en Firebase.
private val serviciosPorDefecto = listOf(
    OpcionLimpieza(
        "Limpieza Exterior",
        "Lavado de cubierta y casco",
        mapOf("lancha" to 80.0, "velero" to 150.0, "yate_mediano" to 250.0, "yate_grande" to 400.0)
    ),
    OpcionLimpieza(
        "Limpieza Profunda Interior",
        "Camarotes y tapicería",
        mapOf("lancha" to 120.0, "velero" to 220.0, "yate_mediano" to 350.0, "yate_grande" to 550.0)
    )
)

private fun soles(monto: Double) = "S/ %.2f".format(monto)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LimpiezaScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

    // Naves del socio (copia local en Room, se refresca desde Firestore)
    val embarcacionRepo = remember { EmbarcacionLocalRepository(context) }
    val naves by remember(uid) { embarcacionRepo.observar(uid) }
        .collectAsState(initial = emptyList())
    LaunchedEffect(uid) {
        if (uid.isNotBlank()) {
            try {
                embarcacionRepo.refrescar(uid)
            } catch (_: Exception) {
                // Sin internet: se usan las naves ya guardadas en el celular
            }
        }
    }

    // Servicios y precios desde el catálogo
    val platos by remember {
        CatalogoRepository().observarPlatos("limpieza").catch { emit(emptyList()) }
    }.collectAsState(initial = emptyList())

    val servicios = remember(platos) {
        if (platos.isEmpty()) serviciosPorDefecto
        else platos.map { OpcionLimpieza(it.nombre, it.descripcion, it.precios) }
    }

    // Estados (se preservan al rotar la pantalla)
    var servicioSeleccionado by rememberSaveable { mutableStateOf("") }
    var naveId by rememberSaveable { mutableStateOf("") }
    var fechaMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var hora by rememberSaveable { mutableStateOf<Int?>(null) }
    var minuto by rememberSaveable { mutableStateOf<Int?>(null) }

    var menuNaves by remember { mutableStateOf(false) }
    var mostrarFecha by remember { mutableStateOf(false) }
    var mostrarHora by remember { mutableStateOf(false) }

    // Si solo tiene una nave, queda seleccionada
    LaunchedEffect(naves) {
        if (naveId.isBlank() && naves.size == 1) naveId = naves.first().id
    }

    val naveElegida = naves.firstOrNull { it.id == naveId }
    val servicioElegido = servicios.firstOrNull { it.nombre == servicioSeleccionado }
    val total: Double? =
        if (servicioElegido != null && naveElegida != null) servicioElegido.precios[naveElegida.tipo] else null

    val fechaTexto = fechaMillis?.let {
        Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    }.orEmpty()
    val horaTexto = if (hora != null && minuto != null) "%02d:%02d".format(hora, minuto) else ""

    val isFormValid = servicioElegido != null && naveElegida != null &&
            fechaMillis != null && hora != null && total != null

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Gold500,
        unfocusedBorderColor = Color.LightGray,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = Gold500,
        focusedLabelColor = Gold500,
        unfocusedLabelColor = Color.LightGray,
        focusedLeadingIconColor = Gold500,
        unfocusedLeadingIconColor = Color.LightGray,
        focusedTrailingIconColor = Gold500,
        unfocusedTrailingIconColor = Color.LightGray
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Servicio de Limpieza",
                        color = Gold500,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver atrás",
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
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // 1. Nave
            Text(
                text = "Seleccione su embarcación",
                color = Color.LightGray,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                CampoSelector(
                    valor = naveElegida?.let { "${it.nombreNave} · ${it.matricula}" }.orEmpty(),
                    etiqueta = "Embarcación",
                    icono = Icons.Default.DirectionsBoat,
                    colors = textFieldColors,
                    habilitado = naves.isNotEmpty(),
                    trailing = Icons.Default.ArrowDropDown,
                    onClick = { menuNaves = true }
                )
                DropdownMenu(
                    expanded = menuNaves,
                    onDismissRequest = { menuNaves = false }
                ) {
                    naves.forEach { nave ->
                        DropdownMenuItem(
                            text = { Text("${nave.nombreNave} · ${nave.matricula}") },
                            onClick = {
                                naveId = nave.id
                                menuNaves = false
                            }
                        )
                    }
                }
            }
            if (naves.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "No tiene embarcaciones registradas. Regístrela en Mis Naves.",
                    color = Color(0xFFEF9A9A),
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Servicio, con el precio según el tipo de la nave elegida
            Text(
                text = "Seleccione el tipo de servicio",
                color = Color.LightGray,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            servicios.forEach { servicio ->
                val seleccionado = servicioSeleccionado == servicio.nombre
                val precioTexto = when {
                    naveElegida != null ->
                        servicio.precios[naveElegida.tipo]?.let { soles(it) } ?: "Sin tarifa para este tipo de nave"
                    servicio.precios.isNotEmpty() ->
                        "Desde ${soles(servicio.precios.values.min())}"
                    else -> ""
                }

                OutlinedButton(
                    onClick = { servicioSeleccionado = servicio.nombre },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    border = BorderStroke(
                        width = if (seleccionado) 2.dp else 1.dp,
                        color = if (seleccionado) Gold500 else Color.Gray
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (seleccionado) Color.White.copy(alpha = 0.1f) else Color.Transparent
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = servicio.nombre,
                            color = if (seleccionado) Gold500 else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = servicio.descripcion,
                            color = Color.LightGray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        if (precioTexto.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = precioTexto,
                                color = Gold500,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 3. Fecha (calendario) y hora, en la misma fila
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1.2f)) {
                    CampoSelector(
                        valor = fechaTexto,
                        etiqueta = "Fecha",
                        icono = Icons.Default.CalendarToday,
                        colors = textFieldColors,
                        onClick = { mostrarFecha = true }
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    CampoSelector(
                        valor = horaTexto,
                        etiqueta = "Hora",
                        icono = Icons.Default.Schedule,
                        colors = textFieldColors,
                        onClick = { mostrarHora = true }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Horario de atención: %02d:00 a %02d:00".format(HORA_INICIO, HORA_FIN),
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth()
            )

            // 4. Resumen con el total
            if (servicioElegido != null && naveElegida != null) {
                Spacer(modifier = Modifier.height(24.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Resumen", color = Gold500, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(servicioElegido.nombre, color = Color.White, fontSize = 14.sp)
                        Text(
                            "${naveElegida.nombreNave} (${naveElegida.tipo.replace('_', ' ')})",
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )
                        if (fechaTexto.isNotBlank() && horaTexto.isNotBlank()) {
                            Text("$fechaTexto, $horaTexto", color = Color.LightGray, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (total != null) "Total: ${soles(total)}" else "Sin tarifa definida para este tipo de nave",
                            color = if (total != null) Gold500 else Color(0xFFEF9A9A),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Botón principal
            Button(
                onClick = {
                    // TODO: guardar el pedido (servicio, nave, fecha, hora y precio).
                    // Falta copiar el mecanismo que usa Catering para guardar consumos.
                    Toast.makeText(context, "Servicio programado", Toast.LENGTH_SHORT).show()
                    onBackClick()
                },
                enabled = isFormValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold500,
                    disabledContainerColor = Color.Gray.copy(alpha = 0.5f),
                    disabledContentColor = Color.LightGray
                ),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (total != null) "Programar Servicio · ${soles(total)}" else "Programar Servicio",
                    color = if (isFormValid) Navy900 else Color.LightGray,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Calendario: no permite fechas pasadas
    if (mostrarFecha) {
        val hoyUtc = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val estadoFecha = rememberDatePickerState(
            initialSelectedDateMillis = fechaMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= hoyUtc
            }
        )
        DatePickerDialog(
            onDismissRequest = { mostrarFecha = false },
            confirmButton = {
                TextButton(onClick = {
                    fechaMillis = estadoFecha.selectedDateMillis
                    mostrarFecha = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarFecha = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = estadoFecha)
        }
    }

    // Hora: el selector permite cambiar a modo teclado para digitarla
    if (mostrarHora) {
        val estadoHora = rememberTimePickerState(
            initialHour = hora ?: 9,
            initialMinute = minuto ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { mostrarHora = false },
            confirmButton = {
                TextButton(onClick = {
                    if (estadoHora.hour in HORA_INICIO until HORA_FIN) {
                        hora = estadoHora.hour
                        minuto = estadoHora.minute
                        mostrarHora = false
                    } else {
                        Toast.makeText(
                            context,
                            "Horario de atención: %02d:00 a %02d:00".format(HORA_INICIO, HORA_FIN),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarHora = false }) { Text("Cancelar") }
            },
            text = { TimePicker(state = estadoHora) }
        )
    }
}

// Campo de solo lectura que abre un selector (menú, calendario u hora) al tocarlo
@Composable
private fun CampoSelector(
    valor: String,
    etiqueta: String,
    icono: ImageVector,
    colors: TextFieldColors,
    onClick: () -> Unit,
    habilitado: Boolean = true,
    trailing: ImageVector? = null
) {
    Box {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            leadingIcon = {
                Icon(imageVector = icono, contentDescription = null, modifier = Modifier.size(20.dp))
            },
            trailingIcon = trailing?.let {
                { Icon(imageVector = it, contentDescription = null) }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = colors
        )
        // Capa transparente que recibe el toque
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(enabled = habilitado) { onClick() }
        )
    }
}