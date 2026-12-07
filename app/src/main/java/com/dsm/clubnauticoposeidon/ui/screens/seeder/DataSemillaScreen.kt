package com.dsm.clubnauticoposeidon.ui.screens.seeder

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Ink
import com.dsm.clubnauticoposeidon.ui.theme.Muted
import com.dsm.clubnauticoposeidon.ui.theme.Navy700
import com.dsm.clubnauticoposeidon.ui.theme.Navy800
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ColeccionSeedInfo(
    val nombre: String,
    val descripcion: String,
    val cantidadAprox: Int
)

private val coleccionesObjetivo = listOf(
    ColeccionSeedInfo("usuarios", "Socios activos y personal administrativo (secretaría, finanzas, jefatura)", 6),
    ColeccionSeedInfo("solicitudes_membresia", "Postulantes pendientes de aprobación en secretaría", 2),
    ColeccionSeedInfo("embarcaciones", "Naves registradas y vinculadas a socios", 3),
    ColeccionSeedInfo("radas", "Amarres y espacios en muelle principal", 5),
    ColeccionSeedInfo("facturas_mensuales", "Cuotas y consumos (incluye 1 pendiente para auditoría)", 2),
    ColeccionSeedInfo("reclamos_consultas", "Tickets de atención al socio (pendientes, en revisión y atendidos)", 3),
    ColeccionSeedInfo("bajas_liquidaciones", "Solicitudes de retiro (para Finanzas y Jefatura)", 2),
    ColeccionSeedInfo("reportes_danos", "Incidencias reportadas en instalaciones", 2)
)

private fun formatHora(timestamp: Long): String {
    if (timestamp <= 0) return "Nunca"
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataSemillaScreen(
    onBackClick: () -> Unit,
    viewModel: DataSemillaViewModel = viewModel()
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
                            text = "Gestión de Data Semilla",
                            color = Gold500,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Poblar Colecciones Firestore (Idempotente)",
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabecera Informativa
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Navy800),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Gold500.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = Gold500,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Inicialización Rápida del Sistema",
                            color = Ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Text(
                        text = "Este módulo inserta o actualiza registros determinísticos (SetOptions.merge) en Firestore sin duplicar datos, permitiendo probar inmediatamente todos los flujos de la aplicación.",
                        color = Muted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    if (state.ultimaCargaExito > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Última ejecución exitosa: ${formatHora(state.ultimaCargaExito)}",
                            color = Color(0xFF4EBA6F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Botón principal de ejecución
            Button(
                onClick = { viewModel.abrirDialogoConfirmar() },
                enabled = !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold500)
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(color = Navy900, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Poblando Firestore...", color = Navy900, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                } else {
                    Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, tint = Navy900)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cargar Data Semilla en Firestore", color = Navy900, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            // Resumen de última carga si existe
            val resumen = state.resumenCarga
            if (resumen != null) {
                Surface(
                    color = Color(0xFF1B4332),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF4EBA6F))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4EBA6F), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Resumen de documentos procesados:", color = Color(0xFF4EBA6F), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        resumen.forEach { (col, count) ->
                            Text("• Colección [$col]: $count documentos", color = Ink, fontSize = 12.sp)
                        }
                    }
                }
            }

            Text(
                text = "Colecciones a poblar:",
                color = Gold500,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            // Lista de colecciones
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(coleccionesObjetivo) { col ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Navy800),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Navy700)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = col.nombre,
                                    color = Gold500,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = col.descripcion,
                                    color = Muted,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                            Surface(
                                color = Navy900,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Gold500.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "~${col.cantidadAprox} docs",
                                    color = Ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Diálogo de confirmación
    if (state.mostrarDialogoConfirmar) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { viewModel.cerrarDialogoConfirmar() }) {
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
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = Gold500, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Confirmar Carga de Data Semilla", color = Gold500, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }

                    Text(
                        text = "Se sobrescribirán o fusionarán los registros de prueba determinísticos en Firestore. Esto habilitará de inmediato todos los perfiles, solicitudes y deudas para demostración. ¿Deseas continuar?",
                        color = Ink,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { viewModel.cerrarDialogoConfirmar() }) {
                            Text("Cancelar", color = Color.White)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.ejecutarSeeder() },
                            colors = ButtonDefaults.buttonColors(containerColor = Gold500),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Sí, Cargar Data", color = Navy900, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
