package dev.shubhamkhedkar.rentwise.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Maroon = Color(0xFF7A1F3D)
private val Gold = Color(0xFFC8962E)
private val Ivory = Color(0xFFFFF8EE)

private val LightColors =
    lightColorScheme(
        primary = Maroon,
        secondary = Gold,
        background = Ivory,
        surface = Ivory,
    )

private val DarkColors =
    darkColorScheme(
        primary = Gold,
        secondary = Maroon,
    )

@Composable
fun RentwiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
