package com.wharzc.prime.theme

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

enum class PrimeChevronDirection {
    BACK,
    FORWARD
}

@Composable
fun PrimeChevron(
    direction: PrimeChevronDirection,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 24.sp
) {
    Text(
        text = if (direction == PrimeChevronDirection.BACK) "‹" else "›",
        color = tint,
        fontSize = fontSize,
        lineHeight = fontSize,
        fontWeight = FontWeight.Normal,
        textAlign = TextAlign.Center,
        modifier = if (contentDescription == null) {
            modifier
        } else {
            modifier.semantics { this.contentDescription = contentDescription }
        }
    )
}
