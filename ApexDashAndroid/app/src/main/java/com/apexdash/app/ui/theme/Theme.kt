package com.apexdash.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.apexdash.app.R

val ApexRed = Color(0xFFE10600)
val ApexRedBright = Color(0xFFFF4A3D)
val ApexCyan = Color(0xFF00E3FD)
val ApexBlack = Color(0xFF050505)
val ApexPanel = Color(0xFF121214)
val ApexPanelHigh = Color(0xFF1C1C20)
val ApexText = Color(0xFFF8F5F4)
val ApexMuted = Color(0xFFAAA4A2)

val ApexFontFamily = FontFamily(
    Font(R.font.top_show, weight = FontWeight.Normal),
    Font(R.font.top_show, weight = FontWeight.Medium),
    Font(R.font.top_show, weight = FontWeight.Bold),
    Font(R.font.top_show, weight = FontWeight.Black),
)

private val colors = darkColorScheme(
    primary = ApexRedBright,
    onPrimary = Color.White,
    secondary = ApexCyan,
    onSecondary = Color.Black,
    background = ApexBlack,
    onBackground = ApexText,
    surface = ApexPanel,
    onSurface = ApexText,
    surfaceVariant = ApexPanelHigh,
    onSurfaceVariant = ApexMuted,
    error = Color(0xFFFF6B63),
)

@Composable
fun ApexTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        val window = (view.context as Activity).window
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.rgb(5, 5, 5)
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
    }
    MaterialTheme(
        colorScheme = colors,
        typography = androidx.compose.material3.Typography(
            displayLarge = TextStyle(
                fontFamily = ApexFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 48.sp,
                lineHeight = 48.sp,
                letterSpacing = (-1.2).sp
            ),
            headlineLarge = TextStyle(
                fontFamily = ApexFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 30.sp,
                lineHeight = 32.sp,
                letterSpacing = (-0.5).sp
            ),
            headlineMedium = TextStyle(
                fontFamily = ApexFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 23.sp,
                lineHeight = 26.sp
            ),
            titleLarge = TextStyle(
                fontFamily = ApexFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            bodyLarge = TextStyle(
                fontFamily = ApexFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            ),
            bodyMedium = TextStyle(
                fontFamily = ApexFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp
            ),
            labelLarge = TextStyle(
                fontFamily = ApexFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp
            ),
        ),
        content = content
    )
}
