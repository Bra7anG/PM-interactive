package com.pminteractive.pmtours.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun PMTOURSTheme(
    darkTheme: Boolean = ThemeState.isDark,
    // Se desactiva el color dinamico para conservar los colores corporativos
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme(
            primary = LincePrimary,
            onPrimary = Color.White,
            secondary = LincePrimaryPressed,
            onSecondary = Color.White,
            background = LinceBackground,
            onBackground = LinceTextPrimary,
            surface = LinceSurface,
            onSurface = LinceTextPrimary,
            surfaceVariant = LinceSurface,
            onSurfaceVariant = LinceTextSecondary,
            outline = LinceSurfaceBorder,
            error = LinceError,
            onError = Color.White,
            errorContainer = LinceErrorContainer,
            onErrorContainer = LinceError
        )
        else -> lightColorScheme(
            primary = LincePrimary,
            onPrimary = Color.White,
            secondary = LincePrimaryPressed,
            onSecondary = Color.White,
            background = LinceBackground,
            onBackground = LinceTextPrimary,
            surface = LinceSurface,
            onSurface = LinceTextPrimary,
            surfaceVariant = LinceSurface,
            onSurfaceVariant = LinceTextSecondary,
            outline = LinceSurfaceBorder,
            error = LinceError,
            onError = Color.White,
            errorContainer = LinceErrorContainer,
            onErrorContainer = LinceError
        )
    }

    // Barra de estado acorde al tema (texto claro en oscuro, oscuro en claro)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = LinceBackground.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
