package com.yavoy.app.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import android.app.Activity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Paleta cálida y calmada: verde salvia, durazno suave y crema. Sin rojos fuertes.
private val Sage = Color(0xFF5E7F68)
private val SageSoft = Color(0xFFDCE8DC)
private val SageDeep = Color(0xFF1F3526)
private val Peach = Color(0xFFC9714A)
private val PeachSoft = Color(0xFFFBE1D3)
private val PeachDeep = Color(0xFF5A2A14)
private val Cream = Color(0xFFFBF6EE)
private val CreamCard = Color(0xFFF3ECE1)
private val Ink = Color(0xFF2E2A26)
private val InkMuted = Color(0xFF6B635B)

private val Light = lightColorScheme(
    primary = Sage, onPrimary = Color.White,
    primaryContainer = SageSoft, onPrimaryContainer = SageDeep,
    secondary = Peach, onSecondary = Color.White,
    secondaryContainer = PeachSoft, onSecondaryContainer = PeachDeep,
    tertiary = Color(0xFF8A7A5C), tertiaryContainer = Color(0xFFF1E6CF), onTertiaryContainer = Color(0xFF3D3320),
    background = Cream, onBackground = Ink,
    surface = Cream, onSurface = Ink,
    surfaceVariant = CreamCard, onSurfaceVariant = InkMuted,
    surfaceContainer = CreamCard, surfaceContainerHigh = Color(0xFFEDE5D8), surfaceContainerLow = Color(0xFFF7F1E8),
    outline = Color(0xFFCFC5B8), outlineVariant = Color(0xFFE3DACE),
    // "Error" en tono durazno: nada de rojo para estados incompletos.
    error = Color(0xFFB5643F), onError = Color.White,
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA8C7AE), onPrimary = Color(0xFF13301C),
    primaryContainer = Color(0xFF3A5442), onPrimaryContainer = Color(0xFFD6EBD9),
    secondary = Color(0xFFF2B796), onSecondary = Color(0xFF4A2410),
    secondaryContainer = Color(0xFF6B3A22), onSecondaryContainer = Color(0xFFFFE3D3),
    tertiary = Color(0xFFD9C8A4), tertiaryContainer = Color(0xFF4D4330), onTertiaryContainer = Color(0xFFF1E6CF),
    background = Color(0xFF1C1B19), onBackground = Color(0xFFEDE6DC),
    surface = Color(0xFF1C1B19), onSurface = Color(0xFFEDE6DC),
    surfaceVariant = Color(0xFF2A2825), onSurfaceVariant = Color(0xFFB9B0A5),
    surfaceContainer = Color(0xFF2A2825), surfaceContainerHigh = Color(0xFF33302C), surfaceContainerLow = Color(0xFF232220),
    outline = Color(0xFF5A554E), outlineVariant = Color(0xFF3E3A35),
    error = Color(0xFFF2B796), onError = Color(0xFF4A2410),
)

// Tipografía grande y legible (escala con el tamaño de letra del sistema porque usa sp).
private val base = Typography()
private val AppType = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    bodyLarge = base.bodyLarge.copy(fontSize = 18.sp, lineHeight = 27.sp),
    bodyMedium = base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 23.sp),
    labelLarge = base.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

/** true si el sistema tiene las animaciones desactivadas (reducir movimiento). */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun YaVoyTheme(theme: String, content: @Composable () -> Unit) {
    val dark = when (theme) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val ctx = LocalContext.current
    val reduceMotion = remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    // Íconos de la barra de estado oscuros en tema claro y claros en tema oscuro.
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppType, shapes = AppShapes) {
        CompositionLocalProvider(LocalReduceMotion provides reduceMotion, content = content)
    }
}
