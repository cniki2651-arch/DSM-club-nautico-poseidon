package com.dsm.clubnauticoposeidon.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsm.clubnauticoposeidon.ui.theme.Gold500

const val URL_POLITICA_PRIVACIDAD = "https://cniki2651-arch.github.io/poseidon-privacidad/"

// Enlace a la política de privacidad (se abre en el navegador)
@Composable
fun EnlacePrivacidad(
    modifier: Modifier = Modifier,
    textoPrevio: String = ""
) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (textoPrevio.isNotBlank()) {
            Text(
                text = textoPrevio,
                color = Color.LightGray,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
        Text(
            text = "Política de privacidad",
            color = Gold500,
            fontSize = 13.sp,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .clickable { uriHandler.openUri(URL_POLITICA_PRIVACIDAD) }
                .padding(8.dp)
        )
    }
}