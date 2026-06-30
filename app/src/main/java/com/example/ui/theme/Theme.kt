package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = ArtistPlum,
    secondary = ArtistLavenderAccent,
    tertiary = ArtistPink,
    background = ArtistInk,
    surface = ArtistSlate,
    onPrimary = Color.whiteOrNull ?: Color.White,
    onSecondary = ArtistBg,
    onTertiary = ArtistBg,
    onBackground = ArtistBg,
    onSurface = ArtistBg,
    outline = ArtistBorder
)

private val LightColorScheme = lightColorScheme(
    primary = ArtistPlum,
    secondary = ArtistLavenderAccent,
    tertiary = ArtistPink,
    background = ArtistBg,
    surface = CozyVanillaCream,
    onPrimary = Color.White,
    onSecondary = ArtistInk,
    onTertiary = ArtistInk,
    onBackground = ArtistInk,
    onSurface = ArtistInk,
    outline = ArtistBorder
)

// Helper to handle Color compatibility simply
private val Color.Companion.whiteOrNull: Color?
    get() = Color.White

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
