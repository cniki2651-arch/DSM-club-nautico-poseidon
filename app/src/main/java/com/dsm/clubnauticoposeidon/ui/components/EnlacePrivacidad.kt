package com.dsm.clubnauticoposeidon.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsm.clubnauticoposeidon.ui.theme.Gold500

const val URL_POLITICA_PRIVACIDAD = "https://cniki2651-arch.github.io/poseidon-privacidad/"

// Enlace a la política de privacidad: abre la página en el navegador
@Composable
fun EnlacePrivacidad(
    modifier: Modifier = Modifier,
    textoPrevio: String = ""
) {
    val uriHandler = LocalUriHandler.current

    val texto = buildAnnotatedString {
        if (textoPrevio.isNotBlank()) {
            append(textoPrevio)
            append(" ")
        }
        withStyle(SpanStyle(color = Gold500, textDecoration = TextDecoration.Underline)) {
            append("Política de privacidad")
        }
    }

    Text(
        text = texto,
        color = Color.LightGray,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .clickable { uriHandler.openUri(URL_POLITICA_PRIVACIDAD) }
            .padding(vertical = 8.dp)
    )
}