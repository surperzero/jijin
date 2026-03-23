package com.xianmu.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val RiseColor = Color(0xFFF56C6C)
val FallColor = Color(0xFF67C23A)
val PrimaryColor = Color(0xFF409EFF)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryColor,
    secondary = Color(0xFF909399),
    error = RiseColor,
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryColor,
    secondary = Color(0xFF909399),
    error = RiseColor,
)

@Composable
fun XianmuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
