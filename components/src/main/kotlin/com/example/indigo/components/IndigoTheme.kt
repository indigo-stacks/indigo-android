package com.example.indigo.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight

/** Material titles with more weight. App bars use the first and the last one. */
private val IndigoTypography =
    Typography().run {
        copy(
            headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Medium),
            headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Medium),
            titleLarge = titleLarge.copy(fontWeight = FontWeight.Medium),
        )
    }

@Composable
fun IndigoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors =
        if (dynamicColor) {
            if (darkTheme) dynamicDarkColorScheme(LocalContext.current)
            else dynamicLightColorScheme(LocalContext.current)
        } else if (darkTheme) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, typography = IndigoTypography, content = content)
}
