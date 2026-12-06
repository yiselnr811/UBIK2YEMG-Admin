package com.ubik2yemg.admin.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable

private val Colors = lightColorScheme(primary = Green, secondary = Blue, tertiary = DarkGreen)

@Composable
fun UbikAdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = AppTypography, content = content)
}
