package com.example.avenidodentalclinic.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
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

private val DarkColorScheme = darkColorScheme(
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFD0E4FF),
    secondary = DarkPrimary,
    onSecondary = Color(0xFF002138),
    secondaryContainer = Color(0xFF1B3A52),
    onSecondaryContainer = Color(0xFFD0E4FF),
    tertiary = Color(0xFF4DB6AC),
    background = DarkBackground,
    onBackground = Color(0xFFE6E9EF),
    surface = DarkSurface,
    onSurface = Color(0xFFE6E9EF),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB0B8C5),
    outline = Color(0xFF333B48),
    outlineVariant = Color(0xFF262C36),
    error = Color(0xFFEF5350),
    onError = Color.White,
    errorContainer = Color(0xFF4A1919),
    onErrorContainer = Color(0xFFFFCDD2)
)

private val LightColorScheme = lightColorScheme(
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = LightSkyBlue,
    onPrimaryContainer = DeepSkyBlue,
    secondary = Secondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1F5FE),
    onSecondaryContainer = Color(0xFF01579B),
    tertiary = Color(0xFF00897B),
    background = Background,
    onBackground = TextBlack,
    surface = Surface,
    onSurface = TextBlack,
    surfaceVariant = Color(0xFFEDF2F9),
    onSurfaceVariant = TextGray,
    outline = Color(0xFFDCE3ED),
    outlineVariant = BorderGray,
    error = Color(0xFFD32F2F),
    onError = Color.White,
    errorContainer = StatusUnpaidBg,
    onErrorContainer = Color(0xFFB71C1C)
)

@Composable
fun AvenidoDentalClinicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
