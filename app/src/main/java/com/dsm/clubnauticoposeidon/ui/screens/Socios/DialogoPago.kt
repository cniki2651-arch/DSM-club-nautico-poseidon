package com.dsm.clubnauticoposeidon.ui.screens.Socios

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.window.Dialog
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Navy700
import com.dsm.clubnauticoposeidon.ui.theme.Navy800
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import java.time.YearMonth

/**
 * Diálogo de pago de consumos. Medios: Tarjeta (Visa/Mastercard), Yape, Plin y Transferencia.
 * El número completo de la tarjeta y el CVV NO salen de este diálogo: solo se entrega
 * la marca y los últimos 4 dígitos.
 */
@Composable
fun DialogoPago(
    pedidos: List<PedidoHistorial>,
    pagando: Boolean,
    onDismiss: () -> Unit,
    onConfirmar: (metodo: String, marca: String, ultimos4: String, referencia: String) -> Unit
) {
    val metodos = listOf(
        "tarjeta" to "Tarjeta",
        "yape" to "Yape",
        "plin" to "Plin",
        "transferencia" to "Transferencia"
    )
    var metodo by remember { mutableStateOf("tarjeta") }
    var numero by remember { mutableStateOf("") }
    var vence by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }
    var referencia by remember { mutableStateOf("") }
    var verErrores by remember { mutableStateOf(false) }

    val total = pedidos.sumOf { it.total }

    val numeroOk = luhnValido(numero)
    val venceOk = vencimientoValido(vence)
    val cvvOk = cvv.length in 3..4
    val referenciaOk = referencia.length in 6..20
    val formularioOk = if (metodo == "tarjeta") numeroOk && venceOk && cvvOk else referenciaOk

    Dialog(onDismissRequest = { if (!pagando) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Navy800,
            border = BorderStroke(1.5.dp, Gold500),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Pagar consumos", color = Gold500, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (pedidos.size == 1) "1 pedido" else "${pedidos.size} pedidos",
                    color = Color.LightGray,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(8.dp))

                pedidos.take(5).forEach { p ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            p.modulo.replaceFirstChar { it.uppercase() },
                            color = Color.White,
                            fontSize = 13.sp
                        )
                        Text("S/ ${String.format("%.2f", p.total)}", color = Color.LightGray, fontSize = 13.sp)
                    }
                }
                if (pedidos.size > 5) {
                    Text("y ${pedidos.size - 5} más…", color = Color.LightGray, fontSize = 12.sp)
                }

                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total a pagar", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(
                        "S/ ${String.format("%.2f", total)}",
                        color = Gold500,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text("Medio de pago", color = Color.LightGray, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))

                metodos.chunked(2).forEach { fila ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fila.forEach { (clave, etiqueta) ->
                            val activo = clave == metodo
                            OutlinedButton(
                                onClick = { metodo = clave; verErrores = false },
                                border = BorderStroke(1.dp, if (activo) Gold500 else Color.Gray),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (activo) Gold500.copy(alpha = 0.15f) else Color.Transparent,
                                    contentColor = if (activo) Gold500 else Color.LightGray
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(etiqueta, fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                Spacer(Modifier.height(8.dp))

                if (metodo == "tarjeta") {
                    OutlinedTextField(
                        value = numero,
                        onValueChange = { numero = it.filter(Char::isDigit).take(16) },
                        label = { Text("Número de tarjeta") },
                        singleLine = true,
                        isError = verErrores && !numeroOk,
                        visualTransformation = GruposDeCuatro,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = coloresCampo(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vence,
                            onValueChange = { vence = it.filter(Char::isDigit).take(4) },
                            label = { Text("MM/AA") },
                            singleLine = true,
                            isError = verErrores && !venceOk,
                            visualTransformation = MesAnio,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = coloresCampo(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cvv,
                            onValueChange = { cvv = it.filter(Char::isDigit).take(4) },
                            label = { Text("CVV") },
                            singleLine = true,
                            isError = verErrores && !cvvOk,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = coloresCampo(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (numero.isNotEmpty()) {
                        Text(marcaDe(numero), color = Gold500, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                } else {
                    OutlinedTextField(
                        value = referencia,
                        onValueChange = { referencia = it.filter(Char::isLetterOrDigit).take(20) },
                        label = { Text("Número de operación") },
                        singleLine = true,
                        isError = verErrores && !referenciaOk,
                        supportingText = { Text("Entre 6 y 20 caracteres, solo letras y números") },
                        colors = coloresCampo(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (verErrores && !formularioOk) {
                    Text(
                        text = if (metodo == "tarjeta") "Revisa los datos de la tarjeta"
                        else "Ingresa un número de operación válido",
                        color = Color(0xFFE57373),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (!formularioOk) {
                            verErrores = true
                        } else if (metodo == "tarjeta") {
                            onConfirmar("tarjeta", marcaDe(numero), numero.takeLast(4), "")
                        } else {
                            onConfirmar(metodo, "", "", referencia)
                        }
                    },
                    enabled = !pagando,
                    colors = ButtonDefaults.buttonColors(containerColor = Gold500, disabledContainerColor = Navy700),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (pagando) {
                        CircularProgressIndicator(color = Navy900, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Procesando...", color = Navy900, fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            "Pagar S/ ${String.format("%.2f", total)}",
                            color = Navy900,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !pagando,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Cancelar", color = Color.LightGray) }
            }
        }
    }
}

@Composable
private fun coloresCampo() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Gold500,
    unfocusedBorderColor = Color.Gray,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = Gold500,
    focusedLabelColor = Gold500,
    unfocusedLabelColor = Color.LightGray,
    focusedSupportingTextColor = Color.LightGray,
    unfocusedSupportingTextColor = Color.LightGray
)

// ───────────────────────── Validaciones ─────────────────────────

/** Algoritmo de Luhn: valida el número de tarjeta (los números de prueba como 4111 1111 1111 1111 pasan). */
private fun luhnValido(numero: String): Boolean {
    if (numero.length < 13) return false
    var suma = 0
    var duplicar = false
    for (i in numero.length - 1 downTo 0) {
        var d = numero[i] - '0'
        if (duplicar) {
            d *= 2
            if (d > 9) d -= 9
        }
        suma += d
        duplicar = !duplicar
    }
    return suma % 10 == 0
}

private fun vencimientoValido(v: String): Boolean {
    if (v.length != 4) return false
    val mes = v.take(2).toInt()
    val anio = 2000 + v.drop(2).toInt()
    if (mes !in 1..12) return false
    return !YearMonth.of(anio, mes).isBefore(YearMonth.now())
}

private fun marcaDe(numero: String): String = when {
    numero.startsWith("4") -> "Visa"
    numero.startsWith("5") || numero.startsWith("2") -> "Mastercard"
    numero.startsWith("34") || numero.startsWith("37") -> "American Express"
    else -> "Tarjeta"
}

// ───────────────────────── Formato de los campos ─────────────────────────

/** Muestra el número de tarjeta en grupos de 4 sin cambiar lo que se guarda en el campo. */
private object GruposDeCuatro : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digitos = text.text
        val formateado = buildString {
            digitos.forEachIndexed { i, c ->
                if (i > 0 && i % 4 == 0) append(' ')
                append(c)
            }
        }
        val mapa = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                (offset + if (offset > 0) (offset - 1) / 4 else 0).coerceIn(0, formateado.length)

            override fun transformedToOriginal(offset: Int): Int =
                (offset - offset / 5).coerceIn(0, digitos.length)
        }
        return TransformedText(AnnotatedString(formateado), mapa)
    }
}

/** Muestra el vencimiento como MM/AA. */
private object MesAnio : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digitos = text.text
        val formateado = if (digitos.length > 2) digitos.take(2) + "/" + digitos.drop(2) else digitos
        val mapa = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                (if (offset > 2) offset + 1 else offset).coerceIn(0, formateado.length)

            override fun transformedToOriginal(offset: Int): Int =
                (if (offset > 2) offset - 1 else offset).coerceIn(0, digitos.length)
        }
        return TransformedText(AnnotatedString(formateado), mapa)
    }
}