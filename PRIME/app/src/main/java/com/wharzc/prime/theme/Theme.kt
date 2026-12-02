package com.wharzc.prime.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PrimeColorScheme = lightColorScheme(
    primary = PrimeGreen,
    onPrimary = Color.White,
    primaryContainer = PrimeGreenPale,
    onPrimaryContainer = PrimeGreenDark,
    secondary = PrimeGreenLight,
    onSecondary = Color.White,
    secondaryContainer = PrimeGreenPale,
    onSecondaryContainer = PrimeGreenDark,
    tertiary = PrimeGold,
    onTertiary = Color.White,
    background = PrimeBgScreen,
    onBackground = PrimeTextDark,
    surface = PrimeCardWhite,
    onSurface = PrimeTextDark,
    surfaceVariant = PrimeBgLight,
    onSurfaceVariant = PrimeTextMedium,
    outline = PrimeDivider,
    error = PrimeErrorRed,
    onError = Color.White
)

@Composable
fun PRIMETheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PrimeColorScheme,
        typography = Typography,
        content = content
    )
}
