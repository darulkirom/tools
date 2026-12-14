package com.tools.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.tools.domain.model.ThemeMode

/** Menentukan apakah tema gelap aktif berdasarkan pilihan pengguna dan pengaturan sistem. */
@Composable
fun ThemeMode.resolveDarkTheme(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Tema aplikasi berbasis Material 3 Expressive: [MaterialExpressiveTheme] dengan motion scheme
 * expressive (animasi pegas), shapes, dan typography milik aplikasi.
 * minSdk aplikasi adalah 31 sehingga dynamic color selalu tersedia.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ToolsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = themeMode.resolveDarkTheme()
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && darkTheme -> dynamicDarkColorScheme(context)
        dynamicColor -> dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = ToolsShapes,
        typography = ToolsTypography,
        content = content,
    )
}
