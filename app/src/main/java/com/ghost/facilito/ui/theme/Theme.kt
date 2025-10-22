package com.ghost.facilito.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// --- IMPORTS DE COLORES Y TIPOGRAFÍA QUE FALTABAN ---
import com.ghost.facilito.ui.theme.Pink40
import com.ghost.facilito.ui.theme.Pink80
import com.ghost.facilito.ui.theme.Purple40
import com.ghost.facilito.ui.theme.Purple80
import com.ghost.facilito.ui.theme.PurpleGrey40
import com.ghost.facilito.ui.theme.PurpleGrey80
import com.ghost.facilito.ui.theme.Typography

// 1. Define un esquema de colores para el MODO OSCURO (o modo daltónico ¡¡OJO!!)
private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    // ¡IMPORTANTE! Aquí definimos el color de error para el modo oscuro/daltónico.
    // Debemos revisar esta parte para los dáltonicos
    error = Color(0xFF0077CC)
)

// 2. Define un esquema de colores para el MODO CLARO (el normal)
private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40,
    // Aquí definimos el color de error para el modo normal.
    error = Color(0xFFD32F2F) // Rojo
)

@Composable
fun FacilitoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // 3. Elige el esquema de colores correcto basado en el parámetro `darkTheme`.
    val colorScheme = if (darkTheme) {
        DarkColorScheme // <-- Si darkTheme es true, usa los colores oscuros/azules.
    } else {
        LightColorScheme      // <-- Si es false, usa los colores claros/rojos.
    }

    // Este bloque ajusta el color de la barra de estado del sistema.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
