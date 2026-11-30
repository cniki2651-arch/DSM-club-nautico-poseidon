package com.dsm.clubnauticoposeidon.ui.screens.finanzas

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dsm.clubnauticoposeidon.model.PagoConsumo
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Ink
import com.dsm.clubnauticoposeidon.ui.theme.Muted
import com.dsm.clubnauticoposeidon.ui.theme.Navy700
import com.dsm.clubnauticoposeidon.ui.theme.Navy800
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Rojo = Color(0xFFE57373)

@Composable
fun PagosPorConfirmarScreen(
    onBackClick: () -> Unit,
    viewModel: PagosFinanzasViewModel = viewModel()
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var pagoARechazar by remember { mutableStateOf<PagoConsumo?>(null) }

    val formatoSoles = remember {
        NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("es").setRegion("PE").build())
    }

    LaunchedEffect(ui.mensaje) {
        ui.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        containerColor = Navy900,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = Ink)
                }
                Text(
                    "Pagos por Confirmar",
                    color = Ink,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .padding(start = 12.dp)
                    .width(50.dp)
                    .height(3.dp)
                    .background(Gold500, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.height(16.dp))

            when {
                ui.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Gold500)
                }
                ui.pagos.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No hay pagos pendientes de revisión", color = Muted, fontSize = 14.sp)
                }
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(ui.pagos, key = { it.id }) { pago ->
                        PagoCard(
                            pago = pago,
                            formatoSoles = formatoSoles,
                            procesando = ui.procesandoId == pago.id,
                            habilitado = ui.procesandoId == null,
                            onConfirmar = { viewModel.confirmar(pago) },
                            onRechazar = { pagoARechazar = pago }
                        )
                    }
                }
            }
        }
    }

    pagoARechazar?.let { pago ->
        MotivoRechazoDialog(
            onDismiss = { pagoARechazar = null },
            onConfirm = { motivo ->
                viewModel.rechazar(pago, motivo)
                pagoARechazar = null
            }
        )
    }
}

@Composable
private fun PagoCard(
    pago: PagoConsumo,
    formatoSoles: NumberFormat,
    procesando: Boolean,
    habilitado: Boolean,
    onConfirmar: () -> Unit,
    onRechazar: () -> Unit
) {
    val fecha = remember(pago.fechaPago) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(pago.fechaPago))
    }
    val detalleMetodo = when (pago.metodo) {
        "tarjeta" -> "Tarjeta ${pago.marca} ···· ${pago.ultimos4}"
        "yape" -> "Yape · Op. ${pago.referencia}"
        "plin" -> "Plin · Op. ${pago.referencia}"
        else -> "Transferencia · Op. ${pago.referencia}"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Navy800),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Navy700)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    pago.socioNombre,
                    color = Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    formatoSoles.format(pago.monto),
                    color = Gold500,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text("DNI ${pago.dniSocio}", color = Muted, fontSize = 12.sp)
            Text(detalleMetodo, color = Ink, fontSize = 13.sp)
            Text("${pago.consumoIds.size} consumo(s) · $fecha", color = Muted, fontSize = 12.sp)

            Spacer(Modifier.height(8.dp))
            if (procesando) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Gold500,
                    trackColor = Navy700
                )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onRechazar,
                        enabled = habilitado,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, Rojo),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Rojo)
                    ) { Text("Rechazar") }
                    Button(
                        onClick = onConfirmar,
                        enabled = habilitado,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold500,
                            contentColor = Navy900
                        )
                    ) { Text("Confirmar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun MotivoRechazoDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var motivo by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Navy800,
        title = { Text("Rechazar pago", color = Ink) },
        text = {
            OutlinedTextField(
                value = motivo,
                onValueChange = { motivo = it },
                label = { Text("Motivo (el socio lo verá)") },
                minLines = 2,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink,
                    focusedBorderColor = Gold500,
                    unfocusedBorderColor = Navy700,
                    focusedLabelColor = Gold500,
                    unfocusedLabelColor = Muted,
                    cursorColor = Gold500
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(motivo) }) { Text("Rechazar", color = Rojo) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = Muted) }
        }
    )
}