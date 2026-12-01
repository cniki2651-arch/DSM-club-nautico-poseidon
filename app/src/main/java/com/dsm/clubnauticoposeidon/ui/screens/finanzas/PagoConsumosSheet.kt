package com.dsm.clubnauticoposeidon.ui.screens.Socios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Navy800
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.time.YearMonth

private val Rojo = Color(0xFFE57373)

/**
 * Hoja para pagar consumos. Los datos sensibles (número completo y CVV) viven solo aquí, en
 * memoria, mientras la hoja está abierta: a quien llama solo le llegan marca, últimos 4 y referencia.
 * El pago es simulado (no hay cobro al banco): Finanzas lo confirma después.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagoConsumosSheet(
    total: Double,
    cantidad: Int,
    enviando: Boolean,
    onDismiss: () -> Unit,
    onPagar: (metodo: String, marca: String, ultimos4: String, referencia: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var metodo by remember { mutableStateOf("tarjeta") }
    var numero by remember { mutableStateOf("") }
    var vencimiento by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }
    var operacion by remember { mutableStateOf("") }
    var intento by remember { mutableStateOf(false) }

    val errNumero = errorNumeroTarjeta(numero)
    val errVencimiento = errorVencimiento(vencimiento)
    val errCvv = if (cvv.length == 3) null else "Ingresa los 3 dígitos"
    val errOperacion = errorOperacion(metodo, operacion)

    val formularioValido = if (metodo == "tarjeta") {
        errNumero == null && errVencimiento == null && errCvv == null
    } else {
        errOperacion == null
    }

    ModalBottomSheet(
        onDismissRequest = { if (!enviando) onDismiss() },
        sheetState = sheetState,
        containerColor = Navy800
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Pagar consumos",
                color = Gold500,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (cantidad == 1) "1 consumo seleccionado" else "$cantidad consumos seleccionados",
                color = Color.LightGray,
                fontSize = 13.sp
            )
            Text(
                text = "S/ ${String.format("%.2f", total)}",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(text = "Medio de pago", color = Color.LightGray, fontSize = 13.sp)
            val medios = listOf(
                "tarjeta" to "Tarjeta",
                "yape" to "Yape",
                "plin" to "Plin",
                "transferencia" to "Transferencia"
            )
            medios.chunked(2).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fila.forEach { (clave, etiqueta) ->
                        FilterChip(
                            selected = metodo == clave,
                            onClick = {
                                if (!enviando && metodo != clave) {
                                    metodo = clave
                                    operacion = ""
                                    intento = false
                                }
                            },
                            label = { Text(etiqueta) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.Transparent,
                                labelColor = Color.LightGray,
                                selectedContainerColor = Gold500.copy(alpha = 0.2f),
                                selectedLabelColor = Gold500
                            )
                        )
                    }
                }
            }

            if (metodo == "tarjeta") {
                val marca = marcaTarjeta(numero)
                OutlinedTextField(
                    value = numero,
                    onValueChange = { numero = soloDigitos(it, 16) },
                    label = { Text("Número de tarjeta") },
                    singleLine = true,
                    enabled = !enviando,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = TarjetaTransformation,
                    isError = intento && errNumero != null,
                    supportingText = {
                        when {
                            intento && errNumero != null -> Text(errNumero, color = Rojo)
                            marca != null -> Text(marca, color = Gold500)
                        }
                    },
                    colors = camposColores()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = vencimiento,
                        onValueChange = { vencimiento = soloDigitos(it, 4) },
                        label = { Text("Vence (MM/AA)") },
                        singleLine = true,
                        enabled = !enviando,
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = VencimientoTransformation,
                        isError = intento && errVencimiento != null,
                        supportingText = {
                            if (intento && errVencimiento != null) Text(errVencimiento, color = Rojo)
                        },
                        colors = camposColores()
                    )
                    OutlinedTextField(
                        value = cvv,
                        onValueChange = { cvv = soloDigitos(it, 3) },
                        label = { Text("CVV") },
                        singleLine = true,
                        enabled = !enviando,
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        isError = intento && errCvv != null,
                        supportingText = {
                            if (intento && errCvv != null) Text(errCvv, color = Rojo)
                        },
                        colors = camposColores()
                    )
                }
                Text(
                    text = "Solo se guardan la marca y los últimos 4 dígitos. El número completo y el CVV no se almacenan.",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
            } else {
                val esTransferencia = metodo == "transferencia"
                OutlinedTextField(
                    value = operacion,
                    onValueChange = {
                        operacion = if (esTransferencia) soloAlfanumerico(it, 20) else soloDigitos(it, 12)
                    },
                    label = { Text("Número de operación") },
                    singleLine = true,
                    enabled = !enviando,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (esTransferencia) KeyboardType.Text else KeyboardType.Number
                    ),
                    isError = intento && errOperacion != null,
                    supportingText = {
                        if (intento && errOperacion != null) Text(errOperacion, color = Rojo)
                    },
                    colors = camposColores()
                )
                Text(
                    text = "Realiza el pago desde tu app e ingresa aquí el número de operación que te muestra.",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
            }

            Text(
                text = "Finanzas revisará tu pago y lo confirmará. Mientras tanto, estos consumos no se cobrarán en la factura.",
                color = Color.LightGray,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    intento = true
                    if (formularioValido) {
                        if (metodo == "tarjeta") {
                            onPagar("tarjeta", marcaTarjeta(numero).orEmpty(), numero.takeLast(4), "")
                        } else {
                            onPagar(metodo, "", "", operacion)
                        }
                    }
                },
                enabled = !enviando,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold500, contentColor = Navy900)
            ) {
                if (enviando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Navy900,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Pagar S/ ${String.format("%.2f", total)}",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun camposColores() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    disabledTextColor = Color.LightGray,
    focusedBorderColor = Gold500,
    unfocusedBorderColor = Color.Gray,
    focusedLabelColor = Gold500,
    unfocusedLabelColor = Color.LightGray,
    cursorColor = Gold500,
    errorBorderColor = Rojo,
    errorLabelColor = Rojo
)

// ───────────────────────── Validación ─────────────────────────

private fun soloDigitos(texto: String, max: Int): String = texto.filter { it.isDigit() }.take(max)

private fun soloAlfanumerico(texto: String, max: Int): String =
    texto.filter { it.isLetterOrDigit() }.take(max)

/** Visa empieza en 4; Mastercard en 51–55 o 2221–2720. */
private fun marcaTarjeta(numero: String): String? {
    if (numero.startsWith("4")) return "Visa"
    val dos = numero.take(2).toIntOrNull()
    val cuatro = numero.take(4).toIntOrNull()
    if (numero.length >= 2 && dos != null && dos in 51..55) return "Mastercard"
    if (numero.length >= 4 && cuatro != null && cuatro in 2221..2720) return "Mastercard"
    return null
}

/** Algoritmo de Luhn: 4111 1111 1111 1111 es válido. */
private fun luhnValido(numero: String): Boolean {
    if (numero.isEmpty()) return false
    var suma = 0
    numero.reversed().forEachIndexed { i, c ->
        var d = c - '0'
        if (i % 2 == 1) {
            d *= 2
            if (d > 9) d -= 9
        }
        suma += d
    }
    return suma % 10 == 0
}

private fun errorNumeroTarjeta(numero: String): String? = when {
    numero.length != 16 -> "Ingresa los 16 dígitos"
    marcaTarjeta(numero) == null -> "Solo se aceptan Visa o Mastercard"
    !luhnValido(numero) -> "Número de tarjeta inválido"
    else -> null
}

private fun errorVencimiento(valor: String): String? {
    if (valor.length != 4) return "Usa el formato MM/AA"
    val mes = valor.take(2).toInt()
    val anio = 2000 + valor.drop(2).toInt()
    if (mes !in 1..12) return "Mes inválido"
    if (YearMonth.of(anio, mes).isBefore(YearMonth.now())) return "La tarjeta está vencida"
    return null
}

private fun errorOperacion(metodo: String, valor: String): String? = when (metodo) {
    "transferencia" ->
        if (valor.length in 6..20) null else "Ingresa entre 6 y 20 caracteres"
    else ->
        if (valor.length in 6..12) null else "Ingresa entre 6 y 12 dígitos"
}

// ───────────────────────── Formato visual ─────────────────────────

/** Muestra el número como 4111 1111 1111 1111 sin cambiar lo que se guarda en el estado. */
private object TarjetaTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digitos = text.text
        val salida = buildString {
            digitos.forEachIndexed { i, c ->
                if (i > 0 && i % 4 == 0) append(' ')
                append(c)
            }
        }
        val mapa = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val t = when {
                    offset <= 3 -> offset
                    offset <= 7 -> offset + 1
                    offset <= 11 -> offset + 2
                    else -> offset + 3
                }
                return t.coerceAtMost(salida.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val o = when {
                    offset <= 4 -> offset
                    offset <= 9 -> offset - 1
                    offset <= 14 -> offset - 2
                    else -> offset - 3
                }
                return o.coerceIn(0, digitos.length)
            }
        }
        return TransformedText(AnnotatedString(salida), mapa)
    }
}

/** Muestra el vencimiento como MM/AA. */
private object VencimientoTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digitos = text.text
        val salida = if (digitos.length <= 2) digitos else digitos.take(2) + "/" + digitos.drop(2)
        val mapa = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                (if (offset <= 2) offset else offset + 1).coerceAtMost(salida.length)

            override fun transformedToOriginal(offset: Int): Int =
                (if (offset <= 2) offset else offset - 1).coerceIn(0, digitos.length)
        }
        return TransformedText(AnnotatedString(salida), mapa)
    }
}